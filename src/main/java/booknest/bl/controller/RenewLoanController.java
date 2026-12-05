package booknest.bl.controller;

import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.FinePolicy;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.LoanPolicy;
import booknest.bl.service.LoanRegister;
import booknest.bl.service.ReservationQueue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * UC-6 Renew Loan (actor: Member). Follows SD-06.
 * GRASP: Controller.
 */
public class RenewLoanController {

    /** One row of requestCurrentLoans: loans, dueDates, renewalCounts, renewableToday (SSD UC-6). */
    public record LoanRow(Loan loan, boolean late, boolean renewableToday, int renewalsLeft, String reason) {
    }

    /** One result of selectLoansToRenew: newDueDate per renewed loan, or the reason it was refused. */
    public record RenewalResult(Loan loan, boolean renewed, LocalDate newDueDate, String reason) {
    }

    private final LoanRegister loans;
    private final LoanPolicy policy;
    private final ReservationQueue queue;    // SD-06 lifeline :ReservationQueue
    private final FinePolicy fines;          // UC-6 ext 1a "shows the fine"

    private Member member;
    private List<Loan> current = List.of();

    public RenewLoanController() {
        this(LibraryContext.get().loans(), LibraryContext.get().loanPolicy(), LibraryContext.get().queue(),
                LibraryContext.get().finePolicy());
    }

    public RenewLoanController(LoanRegister loans, LoanPolicy policy, ReservationQueue queue, FinePolicy fines) {
        this.loans = loans;
        this.policy = policy;
        this.queue = queue;
        this.fines = fines;
    }

    /** SSD event 1: requestCurrentLoans(). SD-06 1.x */
    public List<LoanRow> requestCurrentLoans() throws BusinessRuleException {
        member = LibraryContext.get().currentMember();
        current = loans.activeLoansFor(member);                                   // SD-06 1.2
        LocalDate today = LocalDate.now();
        List<LoanRow> rows = new ArrayList<>();
        for (Loan l : current) {                                                  // loop [for each active loan]
            boolean late = l.isOverdue(today);                                    // SD-06 1.3
            boolean renewable = policy.canRenew(l);                               // SD-06 1.4
            String reason = renewable ? null : refusal(l, today);
            if (renewable && queue.queueLengthFor(l.getTitle()) > 0) {
                renewable = false;
                reason = "Another member has reserved this book.";
            }
            int left = Math.max(0, member.getCategory().getMaxRenewals() - l.getRenewalCount());
            rows.add(new LoanRow(l, late, renewable, left, reason));
        }
        return rows;
    }

    /** SSD event 2: selectLoansToRenew(loanIds). SD-06 2.x */
    public List<RenewalResult> selectLoansToRenew(List<Integer> loanIds) throws ValidationException, BusinessRuleException {
        if (member == null) {
            throw new BusinessRuleException("Ask for your current loans first.");
        }
        if (loanIds == null || loanIds.isEmpty()) {
            throw new ValidationException("Tick at least one loan to renew.");
        }
        LocalDate today = LocalDate.now();
        List<RenewalResult> results = new ArrayList<>();
        for (Integer id : loanIds) {                                              // loop [for each selected loan]
            Loan l = find(id);
            boolean renewable = policy.canRenew(l);                               // SD-06 2.1
            int queued = queue.queueLengthFor(l.getTitle());                      // SD-06 2.2
            if (renewable && queued == 0) {                                       // alt [renewable and queued = 0]
                LocalDate base = l.getDueDate().isAfter(today) ? l.getDueDate() : today;
                LocalDate newDue = policy.dueDateFor(member.getCategory(), base); // SD-06 2.3
                l.renew(newDue);                                                  // SD-06 2.4
                loans.save(l);                                                    // SD-06 2.5
                results.add(new RenewalResult(l, true, newDue, null));
            } else {                                                              // [else] refused
                String reason = !renewable ? refusal(l, today)
                        : "Another member has reserved this book, so return it by " + l.getDueDate() + ".";  // ext 1b
                results.add(new RenewalResult(l, false, null, reason));
            }
        }
        return results;
    }

    private String refusal(Loan l, LocalDate today) {
        String reason = policy.renewRefusal(l, today);
        if (l.isOverdue(today)) {                                                 // UC-6 ext 1a: show the fine
            reason += String.format(" Fine so far: Rs %.2f.", fines.overdueFineFor(l, today));
        }
        return reason;
    }

    private Loan find(int loanId) throws BusinessRuleException {
        for (Loan l : current) {
            if (l.getLoanId() == loanId) {
                return l;
            }
        }
        throw new BusinessRuleException("Loan " + loanId + " is not one of your current loans.");
    }
}
