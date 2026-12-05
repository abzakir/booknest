package booknest.bl.service;

import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.MembershipCategory;

import java.time.LocalDate;

/**
 * The lending rules: due dates, who may borrow, which loans may be renewed.
 * GRASP: Pure Fabrication, High Cohesion - only lending rules live here.
 * GRASP: Protected Variations - the rules can change without touching the controllers.
 * Each check has a "refusal" twin that says which rule was broken (UC-4 special requirement).
 */
public class LoanPolicy {

    private final LibrarySettings settings;
    private final double fixedFineLimit;

    public LoanPolicy(LibrarySettings settings) {
        this.settings = settings;
        this.fixedFineLimit = -1;
    }

    /** For unit tests: a policy with a fixed fine limit and no database. */
    public LoanPolicy(double fineLimit) {
        this.settings = null;
        this.fixedFineLimit = fineLimit;
    }

    private double fineLimit() {
        return settings != null ? settings.fineLimit() : fixedFineLimit;
    }

    /** Class diagram: + dueDateFor(category, issuedOn) : Date. SD-04 2.4 / SD-06 2.3 */
    public LocalDate dueDateFor(MembershipCategory category, LocalDate issuedOn) {
        return issuedOn.plusDays(category.getLoanPeriodDays());
    }

    /** Class diagram: + canBorrow(member, copies) : Boolean. SD-04 2.3 */
    public boolean canBorrow(Member member, int copies) {
        return borrowRefusal(member, copies) == null;
    }

    /** Which borrowing rule the member breaks, or null if they may borrow. */
    public String borrowRefusal(Member member, int issuedSoFar) {
        if (!member.isActive()) {
            return member.inactiveReason();
        }
        if (member.hasOverdue()) {
            return member.getFullName() + " has an overdue book. It must be returned before anything else is issued.";
        }
        double owed = member.outstandingTotal();
        if (owed > fineLimit()) {
            return String.format("Unpaid charges of Rs %.2f are above the limit of Rs %.2f. "
                    + "The member must clear them through Pay Fine first.", owed, fineLimit());
        }
        if (member.remainingLimit() <= 0) {
            int limit = member.getCategory().getBorrowingLimit();
            return "Borrowing limit is full: " + member.activeLoanCount() + " of " + limit + " books on loan"
                    + (issuedSoFar > 0 ? " (" + issuedSoFar + " issued just now)." : ".");
        }
        return null;
    }

    /** Class diagram: + canRenew(loan) : Boolean. SD-06 1.4 / 2.1 */
    public boolean canRenew(Loan loan) {
        return renewRefusal(loan, LocalDate.now()) == null;
    }

    /** Which renewal rule the loan breaks, or null (UC-6 extensions 1a and 1c). */
    public String renewRefusal(Loan loan, LocalDate today) {
        if (!loan.isActive()) {
            return "This loan has already been returned.";
        }
        if (loan.isOverdue(today)) {
            return "The book is " + loan.daysLate(today) + " day(s) late, so it cannot be renewed. Please return it.";
        }
        Member m = loan.getMember();
        if (m != null && m.getStatus() != null && !m.isActive()) {
            return m.inactiveReason();
        }
        int max = m != null && m.getCategory() != null ? m.getCategory().getMaxRenewals() : 2;
        if (loan.getRenewalCount() >= max) {
            return "All renewals are used (" + loan.getRenewalCount() + " of " + max + ").";
        }
        return null;
    }
}
