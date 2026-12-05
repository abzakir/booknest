package booknest.bl.domain;

import java.time.LocalDate;

/** The book price plus processing charge for a lost or damaged copy (UC-8). */
public class ReplacementCharge extends Charge {

    private final String copyCondition;
    private final String assessedBy;

    /** SD-08 3.1 raise(amount, kind). Called only from AccountLedger.raise (Creator). */
    public ReplacementCharge(Member member, Loan loan, double amount, String copyCondition,
                             String assessedBy, LocalDate raisedOn) {
        this(0, member, loan, amount, raisedOn, false, 0, copyCondition, assessedBy);
    }

    /** Used by the DAO to rebuild a stored charge. */
    public ReplacementCharge(int chargeId, Member member, Loan loan, double amount, LocalDate raisedOn,
                             boolean settled, int paymentId, String copyCondition, String assessedBy) {
        super(chargeId, member, loan, amount, raisedOn, settled, paymentId);
        this.copyCondition = copyCondition;
        this.assessedBy = assessedBy;
    }

    public String getCopyCondition() {
        return copyCondition;
    }

    public String getAssessedBy() {
        return assessedBy;
    }

    @Override
    public String getReason() {
        String copy = getLoan() != null ? " copy " + getLoan().getCopy().getAccessionNo()
                + " (" + getLoan().getTitle().getName() + ")" : "";
        return "Replacement charge for " + copyCondition.toLowerCase() + copy + ": book price + processing";
    }

    @Override
    public ChargeType getChargeType() {
        return ChargeType.REPLACEMENT;
    }
}
