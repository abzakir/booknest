package booknest.db.dao;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.Title;

import java.util.List;

/** Table BOOK_COPY. A copy that is out carries its open loan (due date and borrower). */
public interface BookCopyDAO {

    /** @return the copy with its title, or null */
    BookCopy findByAccessionNo(String accessionNo);

    /** Loads the copies of the title and attaches them to it. */
    List<BookCopy> findByTitle(Title title);

    void insert(BookCopy copy);

    void update(BookCopy copy);

    void delete(String accessionNo);

    /** Next free number in the ACC-nnnnn series. */
    String nextAccessionNo();

    int countByStatus(CopyStatus status);

    int countAll();
}
