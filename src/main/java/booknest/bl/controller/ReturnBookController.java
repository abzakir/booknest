package booknest.bl.controller;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Receipt;
import booknest.bl.domain.Reservation;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.AccountLedger;
import booknest.bl.service.FinePolicy;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.LoanRegister;
import booknest.bl.service.ReservationQueue;
import booknest.bl.service.Session;
import booknest.bl.service.TitleCatalogue;
import booknest.bl.service.TransactionScope;
import booknest.bl.service.Validator;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * UC-5 Return Book (actor: Librarian). Follows SD-05.
 * GRASP: Controller. Each return runs in one transaction (fine INSERT, loan UPDATE, copy UPDATE, hold).
 */
public class ReturnBookController {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy");

    /** Response of enterCopyId: title, borrower, returnedOnTime, destination (SSD UC-5). */
    public record ReturnedCopy(String accessionNo, String title, String borrower, boolean returnedOnTime,
                               int daysLate, double fine, String destination) {
    }

    /** Response of endReturn: copiesReturned, totalFine (SSD UC-5). */
    public record Summary(int copiesReturned, double totalFine) {
    }

    private final LoanRegister loans;
    private final FinePolicy fines;
    private final AccountLedger ledger;
    private final TitleCatalogue catalogue;    // SD-05 lifeline :TitleCatalogue
    private final ReservationQueue queue;      // SD-05 lifeline :ReservationQueue

    private final List<ReturnedCopy> returned = new ArrayList<>();

    public ReturnBookController() {
        this(LibraryContext.get().loans(), LibraryContext.get().finePolicy(), LibraryContext.get().ledger(),
                LibraryContext.get().catalogue(), LibraryContext.get().queue());
    }

    public ReturnBookController(LoanRegister loans, FinePolicy fines, AccountLedger ledger,
                                TitleCatalogue catalogue, ReservationQueue queue) {
        this.loans = loans;
        this.fines = fines;
        this.ledger = ledger;
        this.catalogue = catalogue;
        this.queue = queue;
    }

    /** SSD event 1 (loop): enterCopyId(accessionNo) - a copy in good condition. */
    public ReturnedCopy enterCopyId(String accessionNo) throws ValidationException, BusinessRuleException {
        return enterCopyId(accessionNo, BookCopy.CONDITION_GOOD);
    }

    /** Overload: the Librarian also notes the condition (UC-5 extension 1b). SD-05 1.x */
    public ReturnedCopy enterCopyId(String accessionNo, String condition) throws ValidationException, BusinessRuleException {
        String acc = Validator.accessionNo(accessionNo);
        BookCopy cp = catalogue.findCopy(acc);                                   // SD-05 1.2
        Loan l = loans.activeLoanFor(cp);                                        // SD-05 1.3
        LocalDate today = LocalDate.now();
        boolean late = l.isOverdue(today);                                       // SD-05 1.4
        int daysLate = l.daysLate(today);
        double fine = 0;
        String destination;

        try (TransactionScope tx = TransactionScope.begin()) {
            if (late) {                                                          // opt [late]  (UC-5 ext 1a)
                fine = fines.overdueFineFor(l, today);                           // SD-05 1.5
                if (fine > 0) {
                    ledger.raise(fine, l);                                       // SD-05 1.6 (1.6.1 create)
                }
            }
            l.close(today);                                                      // SD-05 1.7
            loans.save(l);
            cp.markReturned(condition);                                          // SD-05 1.8
            if (cp.isAvailable()) {
                Reservation next = queue.nextFor(cp.getTitle());                 // SD-05 1.9
                if (next != null) {                                              // UC-5 ext 1c
                    cp.markOnHold();
                    queue.hold(next, cp);                                        // observers are told
                    destination = "Hold for " + next.getMember().getFullName() + " ("
                            + next.getMember().getMembershipNo() + ") until " + DAY.format(next.getHoldExpiryDate());
                } else {
                    destination = "Back to shelf " + cp.getShelfLocation();
                }
            } else {                                                             // UC-5 ext 1b
                destination = "Damaged - keep aside and file a Lost/Damaged report";
            }
            catalogue.saveCopy(cp);
            tx.commit();
        }
        ReturnedCopy rc = new ReturnedCopy(acc, cp.getTitle().getName(),
                l.getMember().getFullName() + " (" + l.getMember().getMembershipNo() + ")",
                !late, daysLate, fine, destination);
        returned.add(rc);
        return rc;
    }

    /** SSD event 2: endReturn(). */
    public Summary endReturn() {
        double total = 0;
        for (ReturnedCopy rc : returned) {
            total += rc.fine();
        }
        return new Summary(returned.size(), Math.round(total * 100) / 100.0);
    }

    /** SSD event 3: requestReturnReceipt(). */
    public String requestReturnReceipt() throws BusinessRuleException {
        if (returned.isEmpty()) {
            throw new BusinessRuleException("No copy has been returned yet.");
        }
        Receipt receipt = new Receipt("Return receipt", null,
                Session.getStaff() == null ? null : Session.getStaff().getName());
        for (ReturnedCopy rc : returned) {
            String status = rc.returnedOnTime() ? "On time" : rc.daysLate() + " day(s) late";
            receipt.addLine(new Receipt.Line(rc.accessionNo(), rc.title(), rc.borrower() + " - " + status,
                    LocalDate.now(), rc.fine()));
        }
        Summary s = endReturn();
        receipt.addFooter(String.format("Copies returned: %d   Fines raised: Rs %.2f", s.copiesReturned(), s.totalFine()));
        if (s.totalFine() > 0) {
            receipt.addFooter("Fines can be paid now through Pay Fine.");
        }
        return receipt.format();
    }

    public List<ReturnedCopy> getReturned() {
        return Collections.unmodifiableList(returned);
    }

    public void reset() {
        returned.clear();
    }
}
