package booknest.db.dao;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.Title;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Table LOAN. */
public interface LoanDAO {

    /** INSERT; assigns the generated loan_id. */
    void insert(Loan loan);

    /** UPDATE due_date, returned_on, renewal_count. */
    void update(Loan loan);

    List<Loan> findActiveByMember(Member member);

    /** @return the open loan of the copy (with its borrower), or null */
    Loan findActiveByCopy(BookCopy copy);

    List<Loan> findActiveByTitle(Title title);

    List<Loan> findIssuedBetween(LocalDate from, LocalDate to);

    List<Loan> findOverdue(LocalDate today);

    int countByCopy(String accessionNo);

    int countActive();

    LocalDate findEarliestIssueDate();

    /** title_id -> number of loans issued since the date (demand for UC-11). */
    Map<Integer, Integer> countLoansByTitleSince(LocalDate since);

    /** Recommendation engine: every title the member has ever borrowed (returned or still out). */
    List<Integer> findTitleIdsBorrowedBy(String membershipNo);

    /** Recommendation engine: title_id -> loans since the date by members of one membership category. */
    Map<Integer, Integer> countLoansByTitleForCategory(int categoryId, LocalDate since);
}
