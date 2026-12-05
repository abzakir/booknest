package booknest.bl.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * One physical copy on a shelf. It is a copy that is issued, returned, held and withdrawn.
 *
 * GRASP: Information Expert - the copy knows its own status, so it answers isAvailable()
 * and performs its own state changes (markOnLoan, markReturned, withdraw).
 */
public class BookCopy {

    public static final String CONDITION_GOOD = "GOOD";
    public static final String CONDITION_FAIR = "FAIR";
    public static final String CONDITION_DAMAGED = "DAMAGED";

    private final String accessionNo;
    private String shelfLocation;
    private CopyStatus status;
    private String condition;
    private final LocalDate acquiredOn;

    private final Title title;      // has (1 title, 1..* copies)
    private Loan currentLoan;       // the open Loan "of" this copy, when it is out

    public BookCopy(String accessionNo, Title title, String shelfLocation, CopyStatus status,
                    String condition, LocalDate acquiredOn) {
        if (accessionNo == null || accessionNo.isBlank()) {
            throw new IllegalArgumentException("Accession number is required");
        }
        this.accessionNo = accessionNo;
        this.title = Objects.requireNonNull(title);
        setShelfLocation(shelfLocation);
        this.status = Objects.requireNonNull(status);
        this.condition = condition == null ? CONDITION_GOOD : condition;
        this.acquiredOn = acquiredOn;
    }

    /** Class diagram: + isAvailable() : Boolean */
    public boolean isAvailable() {
        return status == CopyStatus.AVAILABLE;
    }

    /** Class diagram: + markOnLoan(). SD-04 2.6. A held copy can be issued to its reserver. */
    public void markOnLoan() {
        if (status != CopyStatus.AVAILABLE && status != CopyStatus.ON_HOLD) {
            throw new IllegalStateException("Copy " + accessionNo + " is " + status + " and cannot be issued");
        }
        status = CopyStatus.ON_LOAN;
    }

    /** Class diagram: + markReturned(condition). SD-05 1.8. A damaged copy leaves the shelf list. */
    public void markReturned(String condition) {
        if (status != CopyStatus.ON_LOAN) {
            throw new IllegalStateException("Copy " + accessionNo + " is not on loan");
        }
        this.condition = condition == null ? CONDITION_GOOD : condition;
        this.status = CONDITION_DAMAGED.equals(this.condition) ? CopyStatus.DAMAGED : CopyStatus.AVAILABLE;
        this.currentLoan = null;
    }

    /** Class diagram: + withdraw(). SD-09 3.3: the Librarian removes the copy from circulation. */
    public void withdraw() {
        if (status == CopyStatus.ON_LOAN) {
            throw new IllegalStateException("Copy " + accessionNo + " is on loan and cannot be withdrawn now");
        }
        status = CopyStatus.WITHDRAWN;
    }

    /**
     * SD-08 3.2 withdraw(): a lost or damaged copy is withdrawn even while on loan,
     * because the loan is closed straight after (SD-08 3.3). Overload of withdraw().
     */
    public void withdraw(LossKind kind) {
        status = kind == LossKind.LOST ? CopyStatus.LOST : CopyStatus.DAMAGED;
        condition = kind == LossKind.LOST ? "LOST" : CONDITION_DAMAGED;
    }

    /** UC-5 extension 1c: keep the returned copy for the next member in the queue. */
    public void markOnHold() {
        if (status != CopyStatus.AVAILABLE) {
            throw new IllegalStateException("Only an available copy can be held");
        }
        status = CopyStatus.ON_HOLD;
    }

    /** UC-3 extension 1c: the hold lapsed and nobody else is waiting. */
    public void releaseHold() {
        if (status == CopyStatus.ON_HOLD) {
            status = CopyStatus.AVAILABLE;
        }
    }

    /** UC-9 "move a copy". */
    public void moveTo(String newShelfLocation) {
        setShelfLocation(newShelfLocation);
    }

    public String getAccessionNo() {
        return accessionNo;
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    private void setShelfLocation(String shelfLocation) {
        if (shelfLocation == null || shelfLocation.isBlank()) {
            throw new IllegalArgumentException("Shelf location is required");
        }
        this.shelfLocation = shelfLocation.trim();
    }

    public CopyStatus getStatus() {
        return status;
    }

    public String getCondition() {
        return condition;
    }

    public LocalDate getAcquiredOn() {
        return acquiredOn;
    }

    public Title getTitle() {
        return title;
    }

    public Loan getCurrentLoan() {
        return currentLoan;
    }

    public void setCurrentLoan(Loan currentLoan) {
        this.currentLoan = currentLoan;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof BookCopy other && accessionNo.equals(other.accessionNo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(accessionNo);
    }

    @Override
    public String toString() {
        return accessionNo + " (" + title.getName() + ")";
    }
}
