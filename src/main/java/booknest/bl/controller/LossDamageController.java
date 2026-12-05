package booknest.bl.controller;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Loan;
import booknest.bl.domain.LossDamageReport;
import booknest.bl.domain.LossKind;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.AccountLedger;
import booknest.bl.service.FinePolicy;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.LoanRegister;
import booknest.bl.service.Session;
import booknest.bl.service.TitleCatalogue;
import booknest.bl.service.TransactionScope;
import booknest.bl.service.Validator;

import java.time.LocalDate;
import java.util.List;

/**
 * UC-8 Report Lost or Damaged Book (actor: Member, + Librarian who verifies). Follows SD-08.
 * GRASP: Controller.
 */
public class LossDamageController {

    /** Response of reportCopy: loanDetails, fineAccrued (SSD UC-8). */
    public record LoanInfo(Loan loan, int daysLate, double fineAccrued) {
    }

    /** Response of stateCondition: itemisedCharge, reversalCondition (SSD UC-8). */
    public record ChargeQuote(double bookPrice, double processingFee, double overdueFine, double total,
                              String reversalCondition) {
    }

    /** Response of acceptCharge: chargeAdded, copyWithdrawn (SSD UC-8). */
    public record Outcome(boolean chargeAdded, boolean copyWithdrawn, int reportId, double totalCharged) {
    }

    private final LoanRegister loans;
    private final FinePolicy fines;
    private final AccountLedger ledger;
    private final TitleCatalogue catalogue;    // SD-08 lifeline :TitleCatalogue

    private Loan loan;
    private BookCopy copy;
    private LossDamageReport report;
    private double replacement;
    private double accruedFine;

    public LossDamageController() {
        this(LibraryContext.get().loans(), LibraryContext.get().finePolicy(), LibraryContext.get().ledger(),
                LibraryContext.get().catalogue());
    }

    public LossDamageController(LoanRegister loans, FinePolicy fines, AccountLedger ledger, TitleCatalogue catalogue) {
        this.loans = loans;
        this.fines = fines;
        this.ledger = ledger;
        this.catalogue = catalogue;
    }

    /** SSD event 1: reportCopy(accessionNo). SD-08 1.x */
    public LoanInfo reportCopy(String accessionNo) throws ValidationException, BusinessRuleException {
        String acc = Validator.accessionNo(accessionNo);
        BookCopy cp = catalogue.findCopy(acc);                                  // SD-08 1.2
        Loan l = loans.activeLoanFor(cp);                                       // SD-08 1.3
        if (Session.isMember() && !l.getMember().equals(Session.getMember())) {
            throw new BusinessRuleException("Copy " + acc + " is not on loan to you.");
        }
        LocalDate today = LocalDate.now();
        int accrued = l.daysLate(today);                                        // SD-08 1.4
        accruedFine = fines.overdueFineFor(l, today);
        loan = l;
        copy = cp;
        report = null;
        return new LoanInfo(l, accrued, accruedFine);
    }

    /** SSD event 2: stateCondition(kind, damageDetails). SD-08 2.x */
    public ChargeQuote stateCondition(LossKind kind, String damageDetails) throws ValidationException, BusinessRuleException {
        if (loan == null) {
            throw new BusinessRuleException("Report the copy first.");
        }
        if (kind == null) {
            throw new ValidationException("Say whether the book is lost or damaged.");
        }
        if (kind == LossKind.DAMAGED && (damageDetails == null || damageDetails.trim().length() < 5)) {
            throw new ValidationException("Describe the damage (at least 5 characters).");
        }
        report = catalogue.newReport(loan.getMember(), copy, kind, damageDetails);   // SD-08 2.1 create
        replacement = fines.replacementChargeFor(copy, kind);                        // SD-08 2.2
        return new ChargeQuote(fines.bookPriceFor(copy), fines.processingFee(), accruedFine,
                Math.round((replacement + accruedFine) * 100) / 100.0,
                "If the book is found and returned undamaged within 30 days, the replacement charge is "
                        + "removed by the Administrator; the overdue fine stays.");
    }

    /** SSD event 3: acceptCharge(). SD-08 3.x - one transaction. */
    public Outcome acceptCharge() throws BusinessRuleException {
        if (report == null) {
            throw new BusinessRuleException("State whether the copy is lost or damaged first.");
        }
        LocalDate today = LocalDate.now();
        try (TransactionScope tx = TransactionScope.begin()) {
            ledger.raise(replacement, report.getKind(), loan);                  // SD-08 3.1
            if (accruedFine > 0) {
                ledger.raise(accruedFine, loan);                                // the fine till today (UC-8 step 4)
            }
            copy.withdraw(report.getKind());                                    // SD-08 3.2
            catalogue.saveCopy(copy);
            loan.close(today);                                                  // SD-08 3.3
            loans.save(loan);
            catalogue.recordReport(report);
            tx.commit();
        }
        Outcome outcome = new Outcome(true, true, report.getReportId(),
                Math.round((replacement + accruedFine) * 100) / 100.0);
        loan = null;
        report = null;
        return outcome;
    }

    /** Reports waiting for the Librarian. */
    public List<LossDamageReport> openReports() {
        return catalogue.unverifiedReports();
    }

    /** SSD event 4: verifyReport(reportId) - the Librarian closes the case. Returns caseClosed. */
    public boolean verifyReport(int reportId) throws BusinessRuleException {
        if (!Session.isLibrarian()) {
            throw new BusinessRuleException("Only a Librarian can verify a loss or damage report.");
        }
        LossDamageReport r = catalogue.findReport(reportId);
        r.verify();                                                              // SD-08 4.1
        catalogue.saveReport(r);
        return r.isVerified();
    }
}
