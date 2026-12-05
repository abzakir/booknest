package booknest.bl.domain;

/** The five reports of UC-12 (main success scenario step 1). */
public enum ReportType {
    CIRCULATION("Circulation"),
    OVERDUE_LIST("Overdue list"),
    MOST_BORROWED("Most borrowed books"),
    FINE_COLLECTION("Fine collection"),
    SPENDING("Acquisition spending"),
    /** Proposal objective 7: category-wise distribution. */
    CATEGORY_DISTRIBUTION("Category distribution"),
    /** Proposal: demand analysis - extra copies for books in demand, dead stock. */
    ACQUISITION_ADVICE("Acquisition recommendations");

    private final String label;

    ReportType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** UC-12 extension 1c: only the overdue list may name individual members. */
    public boolean namesMembers() {
        return this == OVERDUE_LIST;
    }

    @Override
    public String toString() {
        return label;
    }
}
