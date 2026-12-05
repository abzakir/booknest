package booknest.bl.domain;

import java.time.LocalDate;

/** A fine for returning a copy late (UC-5 extension 1a). */
public class OverdueFine extends Charge {

    private final int daysLate;
    private final double dailyRate;

    /** SD-05 1.6.1 create(Overdue, fine, m). Called only from AccountLedger.raise (Creator). */
    public OverdueFine(Member member, Loan loan, double fine, int daysLate, double dailyRate, LocalDate raisedOn) {
        this(0, member, loan, fine, raisedOn, false, 0, daysLate, dailyRate);
    }

    /** Used by the DAO to rebuild a stored fine. */
    public OverdueFine(int chargeId, Member member, Loan loan, double amount, LocalDate raisedOn,
                       boolean settled, int paymentId, int daysLate, double dailyRate) {
        super(chargeId, member, loan, amount, raisedOn, settled, paymentId);
        this.daysLate = daysLate;
        this.dailyRate = dailyRate;
    }

    public int getDaysLate() {
        return daysLate;
    }

    public double getDailyRate() {
        return dailyRate;
    }

    @Override
    public String getReason() {
        String book = getLoan() != null ? " - " + getLoan().getTitle().getName() : "";
        return "Overdue fine: " + daysLate + " day(s) late at Rs " + String.format("%.2f", dailyRate) + "/day" + book;
    }

    @Override
    public ChargeType getChargeType() {
        return ChargeType.OVERDUE;
    }
}
