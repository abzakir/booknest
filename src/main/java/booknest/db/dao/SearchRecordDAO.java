package booknest.db.dao;

import booknest.bl.domain.SearchRecord;

import java.util.Map;

/** Table SEARCH_RECORD (the demand log). */
public interface SearchRecordDAO {

    void insert(SearchRecord record);

    /** Search terms that found nothing, with how often they were searched (UC-2 ext 1a, UC-11 step 1). */
    Map<String, Integer> findUnmetSearches(int limit);
}
