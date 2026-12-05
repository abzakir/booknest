package booknest.bl.domain;

/**
 * The "criteria" parameter of searchCatalogue(criteria) and refineSearch(criteria) (SSD UC-2).
 * Immutable; refine() returns a narrower copy.
 */
public final class SearchCriteria {

    /** Which column the keyword is matched against. */
    public enum Field {
        ANY("Any field"), TITLE("Title"), AUTHOR("Author"), SUBJECT("Subject"), ISBN("ISBN"), COURSE_CODE("Course code");

        private final String label;

        Field(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** How the result list is ordered (UC-2 step 3 "sorts it"). */
    public enum Sort {
        TITLE("Title A-Z"), AUTHOR("Author A-Z"), NEWEST("Newest first"), AVAILABILITY("Most copies free");

        private final String label;

        Sort(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final String keyword;
    private final Field field;
    private final String subject;
    private final boolean availableOnly;
    private final Sort sort;

    public SearchCriteria(String keyword) {
        this(keyword, Field.ANY, null, false, Sort.TITLE);
    }

    public SearchCriteria(String keyword, Field field, String subject, boolean availableOnly, Sort sort) {
        this.keyword = keyword == null ? "" : keyword.trim();
        this.field = field == null ? Field.ANY : field;
        this.subject = subject == null || subject.isBlank() ? null : subject.trim();
        this.availableOnly = availableOnly;
        this.sort = sort == null ? Sort.TITLE : sort;
    }

    /** refineSearch: same keyword, extra filters. */
    public SearchCriteria refine(String newSubject, boolean onlyAvailable, Sort newSort) {
        return new SearchCriteria(keyword, field, newSubject, onlyAvailable, newSort);
    }

    /** Text saved in SEARCH_RECORD.search_terms. */
    public String describe() {
        StringBuilder sb = new StringBuilder(keyword.isEmpty() ? "(all)" : keyword);
        if (field != Field.ANY) sb.append(" [").append(field).append(']');
        if (subject != null) sb.append(" subject=").append(subject);
        if (availableOnly) sb.append(" available-only");
        String text = sb.toString();
        return text.length() > 200 ? text.substring(0, 200) : text;
    }

    public String getKeyword() {
        return keyword;
    }

    public Field getField() {
        return field;
    }

    public String getSubject() {
        return subject;
    }

    public boolean isAvailableOnly() {
        return availableOnly;
    }

    public Sort getSort() {
        return sort;
    }

    @Override
    public String toString() {
        return describe();
    }
}
