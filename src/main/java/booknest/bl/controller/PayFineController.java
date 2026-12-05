package booknest.bl.controller;

import booknest.bl.domain.Charge;
import booknest.bl.domain.Member;
import booknest.bl.domain.Payment;
import booknest.bl.domain.PaymentDetails;
import booknest.bl.domain.PaymentMethod;
import booknest.bl.domain.Receipt;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.external.GatewayTimeoutException;
import booknest.bl.external.PaymentGateway;
import booknest.bl.service.AccountLedger;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.Session;
import booknest.bl.service.TransactionScope;
import booknest.bl.service.Validator;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * UC-7 Pay Fine (actor: Member; the Librarian records cash at the counter, extension 1a). Follows SD-07.
 * GRASP: Controller. Low Coupling / Protected Variations - only the PaymentGateway interface is known.
 * The payment and the charge updates are one transaction: the same payment is never recorded twice.
 */
public class PayFineController {

    /** Response of requestOutstandingCharges: charges, reasons, totalOutstanding (SSD UC-7). */
    public record Statement(Member member, List<Charge> charges, double totalOutstanding) {
    }

    /** Response of providePayment: paymentReceipt, newBalance (SSD UC-7). */
    public record PaymentResult(Payment payment, boolean pending, double newBalance, String receipt,
                                String borrowingStatus) {
    }

    private final AccountLedger ledger;
    private final PaymentGateway gateway;

    private Member member;
    private List<Charge> outstanding = List.of();
    private List<Charge> selected = List.of();
    private double amount;

    public PayFineController() {
        this(LibraryContext.get().ledger(), LibraryContext.get().gateway());
    }

    public PayFineController(AccountLedger ledger, PaymentGateway gateway) {
        this.ledger = ledger;
        this.gateway = gateway;
    }

    /** UC-7 extension 1a: at the counter the Librarian picks the member first. */
    public Member selectMember(String membershipNo) throws ValidationException, BusinessRuleException {
        member = LibraryContext.get().members().findByMembershipNo(Validator.membershipNo(membershipNo));
        return member;
    }

    /** SSD event 1: requestOutstandingCharges(). SD-07 1.x */
    public Statement requestOutstandingCharges() throws BusinessRuleException {
        if (Session.isMember()) {
            member = LibraryContext.get().currentMember();
        }
        if (member == null) {
            throw new BusinessRuleException("Enter the membership number first.");
        }
        List<Charge> charges = ledger.outstandingFor(member);                  // SD-07 1.2
        double total = 0;
        List<Charge> due = new ArrayList<>();
        for (Charge ch : charges) {                                            // loop [for each charge]
            if (ch.isOutstanding()) {                                          // SD-07 1.2.1
                due.add(ch);
                total += ch.getAmount();
            }
        }
        outstanding = due;
        selected = List.of();
        return new Statement(member, due, Math.round(total * 100) / 100.0);
    }

    /** SSD event 2: selectCharges(chargeIds, amount) - the member confirms the amount. */
    public double selectCharges(List<Integer> chargeIds, double amount) throws ValidationException, BusinessRuleException {
        if (chargeIds == null || chargeIds.isEmpty()) {
            throw new ValidationException("Tick at least one charge to pay.");
        }
        Validator.amount("Amount", amount);
        List<Charge> picked = new ArrayList<>();
        double total = 0;
        for (Integer id : chargeIds) {
            Charge ch = find(id);
            picked.add(ch);
            total += ch.getAmount();
        }
        total = Math.round(total * 100) / 100.0;
        if (Math.abs(total - amount) > 0.001) {
            throw new ValidationException(String.format("The amount must equal the selected charges: Rs %.2f.", total));
        }
        selected = picked;
        this.amount = total;
        return total;
    }

    /** SSD event 3: providePayment(paymentDetails). SD-07 3.x */
    public PaymentResult providePayment(PaymentDetails details) throws ValidationException, BusinessRuleException {
        if (selected.isEmpty()) {
            throw new BusinessRuleException("Select the charges to pay first.");
        }
        Validator.paymentDetails(details);
        String ref;
        if (details.getMethod() == PaymentMethod.CASH) {                       // UC-7 ext 1a: steps 5-6 skipped
            if (!Session.isLibrarian()) {
                throw new BusinessRuleException("Cash is paid at the library counter. Ask the Librarian to record it.");
            }
            ref = "CASH-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        } else {
            try {
                ref = gateway.requestAuthorisation(amount, details);           // SD-07 3.1 (ext 1b: refused -> exception)
            } catch (GatewayTimeoutException e) {                              // UC-7 ext 1c: no reply
                Payment pending = ledger.recordPending(member, amount, e.getRequestRef(), details.getMethod());
                return new PaymentResult(pending, true, balance(), null,
                        "The gateway did not reply. The payment is PENDING and your balance was not reduced. "
                                + "Check again later or pay at the counter.");
            }
        }
        Payment p;
        try (TransactionScope tx = TransactionScope.begin()) {
            p = ledger.settle(selected, amount, ref, details.getMethod());     // SD-07 3.2 (3.2.1 create, 3.2.2 settle)
            tx.commit();
        }
        double newBalance = balance();
        String borrowing = LibraryContext.get().loanPolicy().borrowRefusal(member, 0);
        Receipt receipt = new Receipt("Payment receipt", member.getMembershipNo() + " " + member.getFullName(),
                Session.getStaff() == null ? null : Session.getStaff().getName());
        for (Charge ch : p.getSettledCharges()) {
            receipt.addLine(new Receipt.Line("CHG-" + ch.getChargeId(), ch.getReason(), "Paid", ch.getRaisedOn(),
                    ch.getAmount()));
        }
        receipt.addFooter("Method    : " + details.getMethod().getLabel()
                + (details.getMethod() == PaymentMethod.CASH ? "" : " " + details.masked()));
        receipt.addFooter("Reference : " + ref);
        receipt.addFooter(String.format("Balance   : Rs %.2f", newBalance));
        selected = List.of();
        return new PaymentResult(p, false, newBalance, receipt.format(),
                borrowing == null ? "Borrowing is allowed again." : borrowing);
    }

    /** Total of the ticked charges, shown as the suggested amount (the UI never adds money up itself). */
    public double totalOf(List<Integer> chargeIds) {
        double total = 0;
        for (Charge ch : outstanding) {
            if (chargeIds.contains(ch.getChargeId())) {
                total += ch.getAmount();
            }
        }
        return Math.round(total * 100) / 100.0;
    }

    private double balance() {
        double total = 0;
        for (Charge ch : ledger.outstandingFor(member)) {
            total += ch.getAmount();
        }
        return Math.round(total * 100) / 100.0;
    }

    private Charge find(int chargeId) throws BusinessRuleException {
        for (Charge ch : outstanding) {
            if (ch.getChargeId() == chargeId) {
                return ch;
            }
        }
        throw new BusinessRuleException("Charge " + chargeId + " is not an outstanding charge of this member.");
    }

    public Member getMember() {
        return member;
    }
}
