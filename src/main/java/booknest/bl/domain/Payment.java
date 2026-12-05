package booknest.bl.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * One settlement of one or more charges. Card details are never stored,
 * only the authorisation reference (UC-7 special requirement).
 */
public class Payment {

    private int paymentId;
    private final double amount;
    private final LocalDateTime paidOn;
    private final String authorisationRef;
    private final PaymentMethod method;
    private PaymentStatus status;

    private final Member member;                                   // makes   (1 member, 0..* payments)
    private final List<Charge> settledCharges = new ArrayList<>();  // settles (1 payment, 1..* charges)

    /** SD-07 3.2.1 create(amount, ref). Called only from AccountLedger (Creator). */
    public Payment(Member member, double amount, String authorisationRef, PaymentMethod method, PaymentStatus status) {
        this(0, member, amount, LocalDateTime.now(), authorisationRef, method, status);
    }

    /** Used by the DAO to rebuild a stored payment. */
    public Payment(int paymentId, Member member, double amount, LocalDateTime paidOn, String authorisationRef,
                   PaymentMethod method, PaymentStatus status) {
        if (amount <= 0) {
            throw new IllegalArgumentException("A payment must be greater than zero");
        }
        this.paymentId = paymentId;
        this.member = member;
        this.amount = Math.round(amount * 100) / 100.0;
        this.paidOn = paidOn;
        this.authorisationRef = authorisationRef;
        this.method = Objects.requireNonNull(method);
        this.status = Objects.requireNonNull(status);
    }

    /** Class diagram: + total() : Double. Sum of the charges this payment settled. */
    public double total() {
        double total = 0;
        for (Charge c : settledCharges) {
            total += c.getAmount();
        }
        return Math.round(total * 100) / 100.0;
    }

    public void addSettledCharge(Charge charge) {
        settledCharges.add(charge);
    }

    public boolean isApproved() {
        return status == PaymentStatus.APPROVED;
    }

    public int getPaymentId() {
        return paymentId;
    }

    public void assignId(int paymentId) {
        if (this.paymentId != 0) {
            throw new IllegalStateException("Payment already has id " + this.paymentId);
        }
        this.paymentId = paymentId;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDateTime getPaidOn() {
        return paidOn;
    }

    public String getAuthorisationRef() {
        return authorisationRef;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Member getMember() {
        return member;
    }

    public List<Charge> getSettledCharges() {
        return Collections.unmodifiableList(settledCharges);
    }

    @Override
    public String toString() {
        return "Payment " + paymentId + " (" + authorisationRef + ")";
    }
}
