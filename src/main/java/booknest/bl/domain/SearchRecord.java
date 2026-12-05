package booknest.bl.domain;

import java.time.LocalDateTime;

/** A logged search (the demand log), used to decide what to buy. */
public class SearchRecord {

    private int recordId;
    private final String searchTerms;
    private final int resultCount;
    private final LocalDateTime searchedOn;

    private final Member member;     // generates (1 member, 0..* searches); null for walk-in searches

    /** SD-02 1.3.1 create(member, criteria, resultCount). Called only from TitleCatalogue.logSearch (Creator). */
    public SearchRecord(Member member, SearchCriteria criteria, int resultCount) {
        this(0, member, criteria.describe(), resultCount, LocalDateTime.now());
    }

    public SearchRecord(int recordId, Member member, String searchTerms, int resultCount, LocalDateTime searchedOn) {
        this.recordId = recordId;
        this.member = member;
        this.searchTerms = searchTerms;
        this.resultCount = resultCount;
        this.searchedOn = searchedOn;
    }

    public int getRecordId() {
        return recordId;
    }

    public void assignId(int recordId) {
        this.recordId = recordId;
    }

    public String getSearchTerms() {
        return searchTerms;
    }

    public int getResultCount() {
        return resultCount;
    }

    public LocalDateTime getSearchedOn() {
        return searchedOn;
    }

    public Member getMember() {
        return member;
    }
}
