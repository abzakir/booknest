package booknest.bl.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The bibliographic record of a work the library holds. A Title has many BookCopy objects.
 *
 * GRASP: Information Expert - a Title knows its copies, so it counts them
 * (copiesHeld, copiesFree) and finds the earliest return date.
 * GRASP: Creator - a Title has its copies, so Title.addCopy creates BookCopy (SD-09 3.2).
 */
public class Title {

    private int titleId;
    private String isbn;
    private String name;
    private String author;
    private String subject;
    private String courseCode;
    private int publicationYear;
    private double replacementCost;
    private boolean referenceOnly;

    private final List<BookCopy> copies = new ArrayList<>();   // has 1..* copies

    /** SD-09 3.1 create(details): a new title before it is saved (id 0 until the DAO assigns one). */
    public Title(TitleDetails details) {
        this(0, details.getIsbn(), details.getName(), details.getAuthor(), details.getSubject(),
                details.getCourseCode(), details.getPublicationYear(), details.getReplacementCost(),
                details.isReferenceOnly());
    }

    /** Used by the DAO to rebuild a stored title. */
    public Title(int titleId, String isbn, String name, String author, String subject, String courseCode,
                 int publicationYear, double replacementCost, boolean referenceOnly) {
        this.titleId = titleId;
        this.isbn = isbn;
        setName(name);
        setAuthor(author);
        this.subject = subject;
        this.courseCode = courseCode;
        this.publicationYear = publicationYear;
        setReplacementCost(replacementCost);
        this.referenceOnly = referenceOnly;
    }

    // ------------------------------------------------------------------ Information Expert

    /** Class diagram: + copiesHeld() : Integer. Copies that are still on the shelf list. */
    public int copiesHeld() {
        int held = 0;
        for (BookCopy copy : copies) {
            if (copy.getStatus().isInCirculation()) {
                held++;
            }
        }
        return held;
    }

    /** Class diagram: + copiesFree() : Integer. Copies a member could take right now. */
    public int copiesFree() {
        int free = 0;
        for (BookCopy copy : copies) {
            if (copy.isAvailable()) {
                free++;
            }
        }
        return free;
    }

    /** Class diagram: + earliestReturnDate() : Date. null when no copy is out. */
    public LocalDate earliestReturnDate() {
        LocalDate earliest = null;
        for (BookCopy copy : copies) {
            Loan loan = copy.getCurrentLoan();
            if (loan != null && (earliest == null || loan.getDueDate().isBefore(earliest))) {
                earliest = loan.getDueDate();
            }
        }
        return earliest;
    }

    /** Copies currently out on loan (shown as dependents before a catalogue change). */
    public int copiesOnLoan() {
        int out = 0;
        for (BookCopy copy : copies) {
            if (copy.getStatus() == CopyStatus.ON_LOAN) {
                out++;
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ Creator

    /** SD-09 3.2 / SD-11 4.3 create(t, shelfLocation): Title creates its own BookCopy. */
    public BookCopy addCopy(String accessionNo, String shelfLocation, LocalDate acquiredOn) {
        BookCopy copy = new BookCopy(accessionNo, this, shelfLocation, CopyStatus.AVAILABLE, "GOOD", acquiredOn);
        copies.add(copy);
        return copy;
    }

    /** Used by the DAO when it loads the copies of this title. */
    public void attachCopy(BookCopy copy) {
        if (!copies.contains(copy)) {
            copies.add(copy);
        }
    }

    public void clearCopies() {
        copies.clear();
    }

    /** UC-9 "correct details": applies edited details to this record. */
    public void update(TitleDetails details) {
        this.isbn = details.getIsbn();
        setName(details.getName());
        setAuthor(details.getAuthor());
        this.subject = details.getSubject();
        this.courseCode = details.getCourseCode();
        this.publicationYear = details.getPublicationYear();
        setReplacementCost(details.getReplacementCost());
        this.referenceOnly = details.isReferenceOnly();
    }

    // ------------------------------------------------------------------ getters / setters

    public int getTitleId() {
        return titleId;
    }

    /** Set once by the DAO after INSERT returns the generated key. */
    public void assignId(int titleId) {
        if (this.titleId != 0) {
            throw new IllegalStateException("Title already has id " + this.titleId);
        }
        this.titleId = titleId;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Title name is required");
        }
        this.name = name.trim();
    }

    public String getAuthor() {
        return author;
    }

    public final void setAuthor(String author) {
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("Author is required");
        }
        this.author = author.trim();
    }

    public String getSubject() {
        return subject;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public double getReplacementCost() {
        return replacementCost;
    }

    public final void setReplacementCost(double replacementCost) {
        if (replacementCost < 0) {
            throw new IllegalArgumentException("Replacement cost cannot be negative");
        }
        this.replacementCost = replacementCost;
    }

    public boolean isReferenceOnly() {
        return referenceOnly;
    }

    public List<BookCopy> getCopies() {
        return Collections.unmodifiableList(copies);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Title other)) {
            return false;
        }
        return titleId != 0 ? titleId == other.titleId : this == other;
    }

    @Override
    public int hashCode() {
        return titleId != 0 ? Objects.hash(titleId) : System.identityHashCode(this);
    }

    @Override
    public String toString() {
        return name;
    }
}
