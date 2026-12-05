package booknest.db.dao;

import booknest.bl.domain.SearchCriteria;
import booknest.bl.domain.Title;

import java.util.List;

/** Table TITLE. Returned titles do not carry copies; BookCopyDAO loads those. */
public interface TitleDAO {

    Title findById(int titleId);

    Title findByIsbn(String isbn);

    List<Title> search(SearchCriteria criteria);

    /** UC-2 extension 1a: closest matches (sounds-like / partial words). */
    List<Title> findSimilar(String keyword);

    List<Title> findAll();

    /** INSERT; assigns the generated title_id to the title. */
    void insert(Title title);

    void update(Title title);

    List<String> findSubjects();

    int countAll();
}
