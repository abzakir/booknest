package booknest.bl.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A registered borrower. Student and Faculty are both Members.
 *
 * GRASP: Information Expert - a Member holds its category, its loans and its charges,
 * so it is the class that answers isActive(), remainingLimit() and hasOverdue().
 */
public class Member {

    /** Membership runs for one year from registration or renewal. */
    public static final int MEMBERSHIP_YEARS = 1;

    private final String membershipNo;
    private String fullName;
    private final String institutionalId;
    private String email;
    private MemberStatus status;
    private LocalDate expiryDate;
    private final LocalDate registeredOn;
    private boolean depositPaid;
    private String lastChangeReason;

    // Associations from the class diagram
    private MembershipCategory category;                               // belongs to  1
    private final Librarian registeredBy;                              // registers   1
    private final List<Loan> loans = new ArrayList<>();                // holds       0..*
    private final List<Charge> charges = new ArrayList<>();            // incurs      0..*
    private final List<Reservation> reservations = new ArrayList<>();  // places      0..*

    /**
     * Used by MemberRegistry.register (SD-01 3.1.1 create(details, cat)).
     * The deposit decides the starting status (UC-1 extension 1c).
     */
    public Member(String membershipNo, ApplicantDetails details, MembershipCategory category,
                  Librarian registeredBy, LocalDate today) {
        this(membershipNo, details.getFullName(), details.getInstitutionalId(), details.getEmail(),
                details.getDepositAmount() >= category.getDepositAmount()
                        ? MemberStatus.ACTIVE : MemberStatus.DEPOSIT_PENDING,
                today, today.plusYears(MEMBERSHIP_YEARS),
                details.getDepositAmount() >= category.getDepositAmount(),
                category, registeredBy);
    }

    /** Used by the DAO to rebuild a stored member. */
    public Member(String membershipNo, String fullName, String institutionalId, String email,
                  MemberStatus status, LocalDate registeredOn, LocalDate expiryDate, boolean depositPaid,
                  MembershipCategory category, Librarian registeredBy) {
        if (membershipNo == null || membershipNo.isBlank()) {
            throw new IllegalArgumentException("Membership number is required");
        }
        this.membershipNo = membershipNo;
        setFullName(fullName);
        this.institutionalId = institutionalId;
        setEmail(email);
        this.status = Objects.requireNonNull(status);
        this.registeredOn = registeredOn;
        this.expiryDate = expiryDate;
        this.depositPaid = depositPaid;
        this.category = category;
        this.registeredBy = registeredBy;
    }

    // ------------------------------------------------------------------ Information Expert

    /** Class diagram: + isActive() : Boolean. Active status and membership not expired. */
    public boolean isActive() {
        return status == MemberStatus.ACTIVE && (expiryDate == null || !expiryDate.isBefore(LocalDate.now()));
    }

    /** Class diagram: + remainingLimit() : Integer. Category limit minus books on loan now. */
    public int remainingLimit() {
        if (category == null) {
            return 0;
        }
        return Math.max(0, category.getBorrowingLimit() - activeLoanCount());
    }

    /** Class diagram: + hasOverdue() : Boolean. */
    public boolean hasOverdue() {
        LocalDate today = LocalDate.now();
        for (Loan loan : loans) {
            if (loan.isOverdue(today)) {
                return true;
            }
        }
        return false;
    }

    /** Number of copies this member holds right now. */
    public int activeLoanCount() {
        int count = 0;
        for (Loan loan : loans) {
            if (loan.isActive()) {
                count++;
            }
        }
        return count;
    }

    /** Total of all unpaid charges (the "unpaid fine" shown in UC-4 step 3). */
    public double outstandingTotal() {
        double total = 0;
        for (Charge charge : charges) {
            if (charge.isOutstanding()) {
                total += charge.getAmount();
            }
        }
        return Math.round(total * 100) / 100.0;
    }

    /** UC-3 extension 1a: the member already has a copy of this title. */
    public boolean hasLoanOf(Title title) {
        for (Loan loan : loans) {
            if (loan.isActive() && loan.getTitle().equals(title)) {
                return true;
            }
        }
        return false;
    }

    /** The member already queues for this title. */
    public boolean hasReservationFor(Title title) {
        for (Reservation r : reservations) {
            if (r.isActive() && r.getTitle().equals(title)) {
                return true;
            }
        }
        return false;
    }

    /** UC-3 extension 1b: reservations the category still allows. */
    public int reservationsLeft() {
        if (category == null) {
            return 0;
        }
        int open = 0;
        for (Reservation r : reservations) {
            if (r.isActive()) {
                open++;
            }
        }
        return Math.max(0, category.getMaxReservations() - open);
    }

    /** Explains in words why isActive() is false (used when the system refuses something). */
    public String inactiveReason() {
        if (status == MemberStatus.SUSPENDED) {
            return "Account " + membershipNo + " is suspended"
                    + (lastChangeReason == null ? "" : " (" + lastChangeReason + ")");
        }
        if (status == MemberStatus.DEPOSIT_PENDING) {
            return "Security deposit of " + membershipNo + " is still pending - the member cannot borrow until it is paid";
        }
        if (status == MemberStatus.EXPIRED || (expiryDate != null && expiryDate.isBefore(LocalDate.now()))) {
            return "Membership " + membershipNo + " expired on " + expiryDate;
        }
        return null;
    }

    // ------------------------------------------------------------------ SD-10 changes

    /** SD-10 4.1 setStatus(value, reason). A reason is always required (UC-10 special requirement). */
    public void setStatus(MemberStatus value, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reason is required to change the status");
        }
        this.status = Objects.requireNonNull(value);
        this.lastChangeReason = reason.trim();
    }

    /** SD-10 4.2 extendExpiry(value). */
    public void extendExpiry(LocalDate value) {
        if (value == null || (expiryDate != null && !value.isAfter(expiryDate))) {
            throw new IllegalArgumentException("The new expiry date must be after " + expiryDate);
        }
        this.expiryDate = value;
        if (status == MemberStatus.EXPIRED) {
            status = MemberStatus.ACTIVE;
        }
    }

    /** SD-10 4.3 changeCategory(value). Current loans keep running (UC-10 extension 1b). */
    public void changeCategory(MembershipCategory value) {
        this.category = Objects.requireNonNull(value);
    }

    /** UC-1 extension 1c is cleared once the deposit is received. */
    public void confirmDeposit() {
        this.depositPaid = true;
        if (status == MemberStatus.DEPOSIT_PENDING) {
            status = MemberStatus.ACTIVE;
        }
    }

    // ------------------------------------------------------------------ association upkeep

    public void addLoan(Loan loan) {
        if (!loans.contains(loan)) {
            loans.add(loan);
        }
    }

    public void setLoans(List<Loan> current) {
        loans.clear();
        loans.addAll(current);
    }

    public void addCharge(Charge charge) {
        if (!charges.contains(charge)) {
            charges.add(charge);
        }
    }

    public void setCharges(List<Charge> current) {
        charges.clear();
        charges.addAll(current);
    }

    public void setReservations(List<Reservation> current) {
        reservations.clear();
        reservations.addAll(current);
    }

    // ------------------------------------------------------------------ getters / setters

    public String getMembershipNo() {
        return membershipNo;
    }

    public String getFullName() {
        return fullName;
    }

    public final void setFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Member name is required");
        }
        this.fullName = fullName.trim();
    }

    public String getInstitutionalId() {
        return institutionalId;
    }

    public String getEmail() {
        return email;
    }

    public final void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("A valid email is required");
        }
        this.email = email.trim();
    }

    public MemberStatus getStatus() {
        return status;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public LocalDate getRegisteredOn() {
        return registeredOn;
    }

    public boolean isDepositPaid() {
        return depositPaid;
    }

    public String getLastChangeReason() {
        return lastChangeReason;
    }

    public MembershipCategory getCategory() {
        return category;
    }

    public Librarian getRegisteredBy() {
        return registeredBy;
    }

    public List<Loan> getLoans() {
        return Collections.unmodifiableList(loans);
    }

    public List<Charge> getCharges() {
        return Collections.unmodifiableList(charges);
    }

    public List<Reservation> getReservations() {
        return Collections.unmodifiableList(reservations);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Member other && membershipNo.equals(other.membershipNo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(membershipNo);
    }

    @Override
    public String toString() {
        return membershipNo + " " + fullName;
    }
}
