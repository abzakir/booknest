package booknest.bl.domain;

import java.util.Objects;

/**
 * Carries the borrowing limit, loan period and deposit of a group of members.
 * maxRenewals and maxReservations come from the MEMBERSHIP_CATEGORY table
 * (the renewal and reservation limits that UC-3 and UC-6 refer to).
 */
public class MembershipCategory {

    private final int categoryId;
    private final String name;
    private final int borrowingLimit;
    private final int loanPeriodDays;
    private final double depositAmount;
    private final int maxRenewals;
    private final int maxReservations;

    public MembershipCategory(int categoryId, String name, int borrowingLimit, int loanPeriodDays,
                              double depositAmount, int maxRenewals, int maxReservations) {
        if (borrowingLimit <= 0 || loanPeriodDays <= 0 || maxRenewals <= 0 || maxReservations <= 0) {
            throw new IllegalArgumentException("Category limits must be greater than zero");
        }
        if (depositAmount < 0) {
            throw new IllegalArgumentException("Deposit cannot be negative");
        }
        this.categoryId = categoryId;
        this.name = name;
        this.borrowingLimit = borrowingLimit;
        this.loanPeriodDays = loanPeriodDays;
        this.depositAmount = depositAmount;
        this.maxRenewals = maxRenewals;
        this.maxReservations = maxReservations;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    /** Class diagram: + getBorrowingLimit() : Integer */
    public int getBorrowingLimit() {
        return borrowingLimit;
    }

    /** Class diagram: + getLoanPeriodDays() : Integer */
    public int getLoanPeriodDays() {
        return loanPeriodDays;
    }

    public double getDepositAmount() {
        return depositAmount;
    }

    public int getMaxRenewals() {
        return maxRenewals;
    }

    public int getMaxReservations() {
        return maxReservations;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MembershipCategory other && categoryId == other.categoryId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(categoryId);
    }

    @Override
    public String toString() {
        return name;
    }
}
