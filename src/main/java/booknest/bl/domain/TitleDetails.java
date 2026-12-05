package booknest.bl.domain;

/**
 * The "details" parameter of supplyNewDetails(details) in UC-9 (SSD).
 * Immutable value object holding what the Librarian typed for a title or copy change.
 */
public final class TitleDetails {

    private final String isbn;
    private final String name;
    private final String author;
    private final String subject;
    private final String courseCode;
    private final int publicationYear;
    private final double replacementCost;
    private final boolean referenceOnly;
    private final String shelfLocation;
    private final int copies;

    public TitleDetails(String isbn, String name, String author, String subject, String courseCode,
                        int publicationYear, double replacementCost, boolean referenceOnly,
                        String shelfLocation, int copies) {
        this.isbn = isbn == null ? "" : isbn.replace("-", "").replace(" ", "").trim().toUpperCase();
        this.name = clean(name);
        this.author = clean(author);
        this.subject = clean(subject);
        this.courseCode = clean(courseCode).toUpperCase();
        this.publicationYear = publicationYear;
        this.replacementCost = replacementCost;
        this.referenceOnly = referenceOnly;
        this.shelfLocation = clean(shelfLocation).toUpperCase();
        this.copies = copies;
    }

    /** Details for a copy-only change (add copies / move a copy). */
    public static TitleDetails forCopies(String shelfLocation, int copies) {
        return new TitleDetails("", "", "", "", "", 0, 0, false, shelfLocation, copies);
    }

    /** Builds details from an existing title (used to pre-fill the edit form). */
    public static TitleDetails of(Title t, String shelfLocation, int copies) {
        return new TitleDetails(t.getIsbn(), t.getName(), t.getAuthor(), t.getSubject(), t.getCourseCode(),
                t.getPublicationYear(), t.getReplacementCost(), t.isReferenceOnly(), shelfLocation, copies);
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    public String getIsbn() {
        return isbn;
    }

    public String getName() {
        return name;
    }

    public String getAuthor() {
        return author;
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

    public boolean isReferenceOnly() {
        return referenceOnly;
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    public int getCopies() {
        return copies;
    }
}
