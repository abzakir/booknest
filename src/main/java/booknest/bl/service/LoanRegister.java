package booknest.bl.service;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.ReportPeriod;
import booknest.bl.domain.Title;
import booknest.bl.exception.BusinessRuleException;
import booknest.db.dao.LoanDAO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Keeps every loan.
 * GRASP: Pure Fabrication. GRASP: Creator - LoanRegister records Loans, so issue() creates them (SD-04 2.5.1).
 */
public class LoanRegister {

    private final List<Loan> loans = new ArrayList<>();
    private final LoanDAO loanDAO;

    public LoanRegister(LoanDAO loanDAO) {
        this.loanDAO = loanDAO;
    }

    /** SD-04 2.5 l := issue(m, cp, due). GRASP: Creator. */
    public Loan issue(Member m, BookCopy cp, LocalDate due) {
        Loan l = new Loan(m, cp, LocalDate.now(), due, Session.getStaff());   // SD-04 2.5.1 create(m, cp, due)
        loanDAO.insert(l);
        m.addLoan(l);
        cp.setCurrentLoan(l);
        loans.add(l);
        return l;
    }

    /** Class diagram: + activeLoansFor(member) : List&lt;Loan&gt;. SD-06 1.2 / SD-10 3.1 */
    public List<Loan> activeLoansFor(Member member) {
        List<Loan> active = loanDAO.findActiveByMember(member);
        member.setLoans(active);
        return active;
    }

    /** Class diagram: + activeLoanFor(copy) : Loan. SD-05 1.3 / SD-08 1.3 */
    public Loan activeLoanFor(BookCopy copy) throws BusinessRuleException {
        Loan l = loanDAO.findActiveByCopy(copy);
        if (l == null) {
            throw new BusinessRuleException("Copy " + copy.getAccessionNo() + " is not on loan to anyone (status "
                    + copy.getStatus() + ").");
        }
        return l;
    }

    /** SD-09 2.2 open := activeLoansForTitle(t) */
    public List<Loan> activeLoansForTitle(Title title) {
        return loanDAO.findActiveByTitle(title);
    }

    /** Class diagram: + save(loan). SD-06 2.5 */
    public void save(Loan loan) {
        loanDAO.update(loan);
    }

    /** SD-12 3.1.1 loans := loansIn(period) */
    public List<Loan> loansIn(ReportPeriod period) {
        return loanDAO.findIssuedBetween(period.getFrom(), period.getTo());
    }

    public List<Loan> overdueLoans(LocalDate today) {
        return loanDAO.findOverdue(today);
    }

    /** true when the copy has ever been lent (then it may only be withdrawn, never deleted). */
    public boolean hasHistory(BookCopy copy) {
        return loanDAO.countByCopy(copy.getAccessionNo()) > 0;
    }

    public int countActive() {
        return loanDAO.countActive();
    }

    public LocalDate earliestLoanDate() {
        return loanDAO.findEarliestIssueDate();
    }

    public Map<Integer, Integer> loanCountsSince(LocalDate since) {
        return loanDAO.countLoansByTitleSince(since);
    }

    /** Recommendation engine: every title the member has borrowed (history, not only open loans). */
    public List<Integer> titlesBorrowedBy(Member member) {
        return loanDAO.findTitleIdsBorrowedBy(member.getMembershipNo());
    }

    /** Recommendation engine: loans per title by members of one membership category since the date. */
    public Map<Integer, Integer> loanCountsForCategory(int categoryId, LocalDate since) {
        return loanDAO.countLoansByTitleForCategory(categoryId, since);
    }
}
