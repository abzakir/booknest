package booknest.bl.service;

import booknest.bl.domain.Charge;
import booknest.bl.domain.LossKind;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.OverdueFine;
import booknest.bl.domain.Payment;
import booknest.bl.domain.PaymentMethod;
import booknest.bl.domain.PaymentStatus;
import booknest.bl.domain.ReplacementCharge;
import booknest.bl.domain.ReportPeriod;
import booknest.db.dao.ChargeDAO;
import booknest.db.dao.PaymentDAO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The members' accounts: charges raised and payments made.
 * GRASP: Pure Fabrication. GRASP: Creator - the ledger records Charges and Payments,
 * so it creates them (SD-05 1.6.1, SD-08 3.1, SD-07 3.2.1).
 */
public class AccountLedger {

    private final List<Charge> charges = new ArrayList<>();
    private final ChargeDAO chargeDAO;
    private final PaymentDAO paymentDAO;
    private final LibrarySettings settings;

    public AccountLedger(ChargeDAO chargeDAO, PaymentDAO paymentDAO, LibrarySettings settings) {
        this.chargeDAO = chargeDAO;
        this.paymentDAO = paymentDAO;
        this.settings = settings;
    }

    /** Class diagram: + outstandingFor(member) : List&lt;Charge&gt;. SD-07 1.2 */
    public List<Charge> outstandingFor(Member member) {
        List<Charge> list = chargeDAO.findOutstandingByMember(member);
        member.setCharges(list);
        return list;
    }

    public List<Charge> allChargesFor(Member member) {
        return chargeDAO.findByMember(member);
    }

    /** Class diagram: + raise(charge). Stores the charge and adds it to the member's account. */
    public void raise(Charge charge) {
        chargeDAO.insert(charge);
        charge.getMember().addCharge(charge);
        charges.add(charge);
    }

    /** SD-05 1.6 raise(fine, l). GRASP: Creator - SD-05 1.6.1 create(Overdue, fine, m). */
    public OverdueFine raise(double fine, Loan l) {
        double rate = settings.dailyFine();
        int chargeableDays = rate > 0 ? (int) Math.round(fine / rate) : l.daysLate(LocalDate.now());
        OverdueFine ch = new OverdueFine(l.getMember(), l, fine, chargeableDays, rate, LocalDate.now());
        raise(ch);
        return ch;
    }

    /**
     * SD-08 3.1 raise(amount, kind). The loan is passed as well so the charge knows its member
     * and copy. GRASP: Creator of ReplacementCharge.
     */
    public ReplacementCharge raise(double amount, LossKind kind, Loan l) {
        String assessedBy = Session.getStaff() == null ? null : Session.getStaff().getStaffId();
        ReplacementCharge ch = new ReplacementCharge(l.getMember(), l, amount, kind.name(), assessedBy, LocalDate.now());
        raise(ch);
        return ch;
    }

    /**
     * SD-07 3.2 p := settle(selectedCharges, amount, ref).
     * GRASP: Creator - SD-07 3.2.1 create(amount, ref), then SD-07 3.2.2 settle() on each charge.
     */
    public Payment settle(List<Charge> selected, double amount, String ref, PaymentMethod method) {
        Member member = selected.get(0).getMember();
        Payment p = new Payment(member, amount, ref, method, PaymentStatus.APPROVED);   // 3.2.1 create
        return settle(selected, p);
    }

    /** Class diagram: + settle(charges, payment) : Payment. Must run inside a transaction. */
    public Payment settle(List<Charge> selected, Payment payment) {
        paymentDAO.insert(payment);
        for (Charge ch : selected) {
            ch.settle(payment);                                                       // 3.2.2 settle()
            chargeDAO.update(ch);
            payment.addSettledCharge(ch);
        }
        return payment;
    }

    /** UC-7 extension 1c: the gateway did not reply; record a PENDING payment, balance unchanged. */
    public Payment recordPending(Member member, double amount, String ref, PaymentMethod method) {
        Payment p = new Payment(member, amount, ref, method, PaymentStatus.PENDING);
        paymentDAO.insert(p);
        return p;
    }

    /** UC-10 "settle a disputed charge": only the Administrator can write a charge off. */
    public void waive(Charge charge) {
        charge.waive();
        chargeDAO.update(charge);
    }

    /** SD-12 3.1.2 charges := chargesIn(period) */
    public List<Charge> chargesIn(ReportPeriod period) {
        return chargeDAO.findRaisedBetween(period.getFrom(), period.getTo());
    }

    public List<Payment> paymentsIn(ReportPeriod period) {
        return paymentDAO.findBetween(period.getFrom(), period.getTo());
    }

    public double totalOutstanding() {
        return chargeDAO.sumOutstanding();
    }
}
