package booknest.bl.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Money a member owes.
 * OOP: Abstraction - abstract class, getReason() and getChargeType() are abstract.
 * OOP: Inheritance - OverdueFine and ReplacementCharge extend it.
 * OOP: Polymorphism - a List<Charge> shows a different reason (and amount rule) per subclass.
 * GRASP: Information Expert - a charge knows whether it is still outstanding and settles itself.
 */
public abstract class Charge {

    private int chargeId;
    private final double amount;
    private final LocalDate raisedOn;
    private boolean settled;
    private int paymentId;              // the Payment that settled it (0 = none / waived)

    private final Member member;        // incurs   (1 member, 0..* charges)
    private final Loan loan;            // produces (0..1 loan, 0..* charges)

    protected Charge(int chargeId, Member member, Loan loan, double amount, LocalDate raisedOn,
                     boolean settled, int paymentId) {
        if (amount < 0) {
            throw new IllegalArgumentException("A charge cannot be negative");
        }
        this.chargeId = chargeId;
        this.member = Objects.requireNonNull(member);
        this.loan = loan;
        this.amount = Math.round(amount * 100) / 100.0;
        this.raisedOn = raisedOn;
        this.settled = settled;
        this.paymentId = paymentId;
    }

    /** Class diagram: + isOutstanding() : Boolean */
    public boolean isOutstanding() {
        return !settled;
    }

    /** Class diagram: + settle(). SD-07 3.2.2 */
    public void settle() {
        if (settled) {
            throw new IllegalStateException("Charge " + chargeId + " is already settled");
        }
        settled = true;
    }

    /** Overload: settle and remember which payment paid it. */
    public void settle(Payment payment) {
        settle();
        this.paymentId = payment.getPaymentId();
    }

    /** UC-10 "settle a disputed charge": the Administrator writes the charge off. */
    public void waive() {
        settle();
        this.paymentId = 0;
    }

    /** Class diagram: + getReason() : String {abstract} */
    public abstract String getReason();

    /** Stored in CHARGE.charge_type (single-table mapping of the hierarchy). */
    public abstract ChargeType getChargeType();

    public boolean isWaived() {
        return settled && paymentId == 0;
    }

    public int getChargeId() {
        return chargeId;
    }

    public void assignId(int chargeId) {
        if (this.chargeId != 0) {
            throw new IllegalStateException("Charge already has id " + this.chargeId);
        }
        this.chargeId = chargeId;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDate getRaisedOn() {
        return raisedOn;
    }

    public boolean isSettled() {
        return settled;
    }

    public int getPaymentId() {
        return paymentId;
    }

    public Member getMember() {
        return member;
    }

    public Loan getLoan() {
        return loan;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Charge other)) {
            return false;
        }
        return chargeId != 0 ? chargeId == other.chargeId : this == other;
    }

    @Override
    public int hashCode() {
        return chargeId != 0 ? Objects.hash(chargeId) : System.identityHashCode(this);
    }

    @Override
    public String toString() {
        return getChargeType() + " charge " + chargeId;
    }
}
