package booknest.bl.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * One copy issued to one member, with a due date.
 *
 * GRASP: Information Expert - a Loan knows its own dates, so it answers
 * isOverdue(today) and daysLate(today), and it renews and closes itself.
 */
public class Loan {

    private int loanId;
    private final LocalDate issuedOn;
    private LocalDate dueDate;
    private LocalDate returnedOn;
    private int renewalCount;

    private final Member member;        // holds (1 member, 0..* loans)
    private final BookCopy copy;        // of    (0..* loans, 1 copy)
    private final Staff issuedBy;       // issues (1 librarian, 0..* loans)

    /** SD-04 2.5.1 create(m, cp, due). Called only from LoanRegister.issue (Creator). */
    public Loan(Member member, BookCopy copy, LocalDate issuedOn, LocalDate dueDate, Staff issuedBy) {
        this(0, member, copy, issuedOn, dueDate, null, 0, issuedBy);
    }

    /** Used by the DAO to rebuild a stored loan. */
    public Loan(int loanId, Member member, BookCopy copy, LocalDate issuedOn, LocalDate dueDate,
                LocalDate returnedOn, int renewalCount, Staff issuedBy) {
        if (dueDate.isBefore(issuedOn)) {
            throw new IllegalArgumentException("Due date cannot be before the issue date");
        }
        if (renewalCount < 0) {
            throw new IllegalArgumentException("Renewal count cannot be negative");
        }
        this.loanId = loanId;
        this.member = member;
        this.copy = Objects.requireNonNull(copy);
        this.issuedOn = issuedOn;
        this.dueDate = dueDate;
        this.returnedOn = returnedOn;
        this.renewalCount = renewalCount;
        this.issuedBy = issuedBy;
    }

    /** true while the copy is still out (returned_on is null). */
    public boolean isActive() {
        return returnedOn == null;
    }

    /** Class diagram: + isOverdue(today) : Boolean */
    public boolean isOverdue(LocalDate today) {
        LocalDate end = returnedOn != null ? returnedOn : today;
        return end.isAfter(dueDate);
    }

    /** Class diagram: + daysLate(today) : Integer */
    public int daysLate(LocalDate today) {
        LocalDate end = returnedOn != null ? returnedOn : today;
        long days = ChronoUnit.DAYS.between(dueDate, end);
        return (int) Math.max(0, days);
    }

    /** Class diagram: + renew(newDueDate). SD-06 2.4 */
    public void renew(LocalDate newDueDate) {
        if (!isActive()) {
            throw new IllegalStateException("A returned loan cannot be renewed");
        }
        if (newDueDate == null || !newDueDate.isAfter(dueDate)) {
            throw new IllegalArgumentException("The new due date must be after " + dueDate);
        }
        dueDate = newDueDate;
        renewalCount++;
    }

    /** Class diagram: + close(today). SD-05 1.7 / SD-08 3.3 */
    public void close(LocalDate today) {
        if (!isActive()) {
            throw new IllegalStateException("Loan " + loanId + " is already closed");
        }
        returnedOn = today;
    }

    public int getLoanId() {
        return loanId;
    }

    /** Set once by the DAO after INSERT returns the generated key. */
    public void assignId(int loanId) {
        if (this.loanId != 0) {
            throw new IllegalStateException("Loan already has id " + this.loanId);
        }
        this.loanId = loanId;
    }

    public LocalDate getIssuedOn() {
        return issuedOn;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnedOn() {
        return returnedOn;
    }

    public int getRenewalCount() {
        return renewalCount;
    }

    public Member getMember() {
        return member;
    }

    public BookCopy getCopy() {
        return copy;
    }

    public Title getTitle() {
        return copy.getTitle();
    }

    public Staff getIssuedBy() {
        return issuedBy;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Loan other)) {
            return false;
        }
        return loanId != 0 ? loanId == other.loanId : this == other;
    }

    @Override
    public int hashCode() {
        return loanId != 0 ? Objects.hash(loanId) : System.identityHashCode(this);
    }

    @Override
    public String toString() {
        return "Loan " + loanId + " of " + copy.getAccessionNo();
    }
}
