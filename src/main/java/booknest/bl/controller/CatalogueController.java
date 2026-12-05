package booknest.bl.controller;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.CatalogueChange;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Title;
import booknest.bl.domain.TitleDetails;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.AuditTrail;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.LoanRegister;
import booknest.bl.service.ReservationQueue;
import booknest.bl.service.Session;
import booknest.bl.service.TitleCatalogue;
import booknest.bl.service.TransactionScope;
import booknest.bl.service.Validator;

import java.util.ArrayList;
import java.util.List;

/**
 * UC-9 Manage Book Catalogue (actor: Librarian). Follows SD-09. Full CRUD on titles and copies.
 * GRASP: Controller.
 */
public class CatalogueController {

    /** Response of stateChange: currentRecord (SSD UC-9). */
    public record CurrentRecord(CatalogueChange changeType, Title title, BookCopy copy) {
    }

    /** Response of supplyNewDetails: validationResult, openLoans, queues, holdingCount (SSD UC-9). */
    public record ChangeCheck(String validationResult, List<Loan> openLoans, int queued, int holdingCount,
                              List<String> warnings) {
    }

    /** Response of confirmChange: updatedRecord, assignedIdentifiers (SSD UC-9). */
    public record UpdatedRecord(Title title, List<String> assignedIdentifiers, String summary) {
    }

    private final TitleCatalogue catalogue;
    private final AuditTrail audit;
    private final LoanRegister loans;          // SD-09 2.2 activeLoansForTitle
    private final ReservationQueue queue;      // SD-09 2.3 queueLengthFor

    private CatalogueChange changeType;
    private Title title;
    private BookCopy copy;
    private TitleDetails details;

    public CatalogueController() {
        this(LibraryContext.get().catalogue(), LibraryContext.get().audit(), LibraryContext.get().loans(),
                LibraryContext.get().queue());
    }

    public CatalogueController(TitleCatalogue catalogue, AuditTrail audit, LoanRegister loans, ReservationQueue queue) {
        this.catalogue = catalogue;
        this.audit = audit;
        this.loans = loans;
        this.queue = queue;
    }

    /** SSD event 1: stateChange(changeType, target). target = title id or accession number. SD-09 1.x */
    public CurrentRecord stateChange(CatalogueChange changeType, String target)
            throws ValidationException, BusinessRuleException {
        if (changeType == null) {
            throw new ValidationException("Choose what you want to change.");
        }
        this.changeType = changeType;
        this.title = null;
        this.copy = null;
        this.details = null;
        if (changeType == CatalogueChange.ADD_TITLE) {
            return new CurrentRecord(changeType, null, null);                   // nothing exists yet
        }
        if (changeType.targetsCopy()) {
            copy = catalogue.findCopy(Validator.accessionNo(target));
            title = catalogue.findTitle(copy.getTitle().getTitleId());          // SD-09 1.2
            copy = sameCopy(title, copy);
        } else {
            title = catalogue.findTitle(parseTitleId(target));                  // SD-09 1.2
        }
        return new CurrentRecord(changeType, title, copy);
    }

    /** SSD event 2: supplyNewDetails(details). Validates and shows what depends on the change. SD-09 2.x */
    public ChangeCheck supplyNewDetails(TitleDetails newDetails) throws ValidationException, BusinessRuleException {
        if (changeType == null) {
            throw new BusinessRuleException("State the change first.");
        }
        validate(newDetails);
        List<String> warnings = new ArrayList<>();
        int held = 0;
        List<Loan> open = List.of();
        int queued = 0;
        if (title != null) {
            held = title.copiesHeld();                                          // SD-09 2.1
            open = loans.activeLoansForTitle(title);                            // SD-09 2.2
            queued = queue.queueLengthFor(title);                               // SD-09 2.3
        }
        if (changeType == CatalogueChange.WITHDRAW_COPY || changeType == CatalogueChange.DELETE_COPY) {
            if (copy.getStatus() == CopyStatus.ON_LOAN) {                       // UC-9 ext 1b
                Loan out = copy.getCurrentLoan();
                throw new BusinessRuleException("Copy " + copy.getAccessionNo() + " is issued to "
                        + (out == null ? "a member" : out.getMember().getFullName() + " ("
                        + out.getMember().getMembershipNo() + "), due " + out.getDueDate())
                        + ". It can be removed only after it comes back.");
            }
            if (changeType == CatalogueChange.DELETE_COPY && loans.hasHistory(copy)) {
                throw new BusinessRuleException("Copy " + copy.getAccessionNo() + " has a loan history, so it cannot be "
                        + "deleted (the history must be kept). Withdraw it instead.");
            }
            if (copy.getStatus().isInCirculation() && held <= 1 && queued > 0) {   // UC-9 ext 1c
                warnings.add("This is the last copy and " + queued + " member(s) are waiting for it. "
                        + "Confirm only if you really want to remove it.");
            }
            if (copy.getStatus() == CopyStatus.ON_HOLD) {
                warnings.add("This copy is being held for a member who reserved it.");
            }
        }
        this.details = newDetails;
        return new ChangeCheck("Details are valid.", open, queued, held, warnings);
    }

    /** SSD event 3: confirmChange(). SD-09 3.x (alt on changeType) - one transaction. */
    public UpdatedRecord confirmChange() throws BusinessRuleException {
        if (details == null) {
            throw new BusinessRuleException("Supply and check the new details first.");
        }
        List<String> assigned = new ArrayList<>();
        String summary;
        try (TransactionScope tx = TransactionScope.begin()) {
            switch (changeType) {
                case ADD_TITLE -> {                                             // alt [changeType = AddTitle]
                    title = catalogue.addTitle(details);                        // SD-09 3.1 create(details)
                    catalogue.save(title);                                      // SD-09 3.4
                    for (int i = 0; i < details.getCopies(); i++) {
                        assigned.add(catalogue.addCopy(title, details.getShelfLocation()).getAccessionNo()); // 3.2
                    }
                    summary = "Title #" + title.getTitleId() + " added with " + assigned.size() + " copies.";
                }
                case EDIT_TITLE -> {
                    title.update(details);
                    catalogue.save(title);                                      // SD-09 3.4
                    summary = "Details of title #" + title.getTitleId() + " corrected.";
                }
                case ADD_COPY -> {                                              // alt [changeType = AddCopy]
                    for (int i = 0; i < details.getCopies(); i++) {
                        assigned.add(catalogue.addCopy(title, details.getShelfLocation()).getAccessionNo()); // 3.2
                    }
                    summary = assigned.size() + " copies added to \"" + title.getName() + "\".";
                }
                case MOVE_COPY -> {
                    copy.moveTo(details.getShelfLocation());
                    catalogue.saveCopy(copy);
                    summary = "Copy " + copy.getAccessionNo() + " moved to " + copy.getShelfLocation() + ".";
                }
                case WITHDRAW_COPY -> {                                         // alt [changeType = WithdrawCopy]
                    copy.withdraw();                                            // SD-09 3.3
                    catalogue.saveCopy(copy);
                    summary = "Copy " + copy.getAccessionNo() + " withdrawn from circulation (kept in the records).";
                }
                default -> {                                                    // DELETE_COPY
                    catalogue.deleteCopy(copy);
                    summary = "Copy " + copy.getAccessionNo() + " deleted.";
                }
            }
            audit.record(Session.getStaff(), changeType.name(),
                    "Title #" + title.getTitleId() + " " + title.getName()
                            + (copy == null ? "" : " / " + copy.getAccessionNo()));   // SD-09 3.5
            tx.commit();
        }
        Title updated = catalogue.findTitle(title.getTitleId());
        changeType = null;
        details = null;
        return new UpdatedRecord(updated, assigned, summary);
    }

    public List<Title> allTitles() {
        return catalogue.allTitles();
    }

    public List<String> subjects() {
        return catalogue.subjects();
    }

    private void validate(TitleDetails d) throws ValidationException, BusinessRuleException {
        switch (changeType) {
            case ADD_TITLE, EDIT_TITLE -> {
                String isbn = Validator.isbn(d.getIsbn());
                Validator.required("Title", d.getName());
                Validator.required("Author", d.getAuthor());
                Validator.required("Subject", d.getSubject());
                Validator.courseCode(d.getCourseCode());
                Validator.year(d.getPublicationYear());
                Validator.nonNegativeAmount("Replacement cost", d.getReplacementCost());
                Title existing = catalogue.findByIsbn(isbn);
                if (existing != null && (title == null || existing.getTitleId() != title.getTitleId())) {   // ext 1a
                    throw new BusinessRuleException("This book is already in the catalogue as title #"
                            + existing.getTitleId() + " \"" + existing.getName() + "\" with " + existing.copiesHeld()
                            + " copies. Use \"Add copies\" on that record instead.");
                }
                if (changeType == CatalogueChange.ADD_TITLE) {
                    Validator.shelf(d.getShelfLocation());
                    Validator.quantity("Number of copies", d.getCopies());
                }
            }
            case ADD_COPY -> {
                Validator.shelf(d.getShelfLocation());
                Validator.quantity("Number of copies", d.getCopies());
                if (d.getCopies() > 20) {
                    throw new ValidationException("Add at most 20 copies at a time.");
                }
            }
            case MOVE_COPY -> {
                String shelf = Validator.shelf(d.getShelfLocation());
                if (shelf.equals(copy.getShelfLocation())) {
                    throw new ValidationException("The copy is already on shelf " + shelf + ".");
                }
            }
            default -> {
                // withdraw / delete need no new details
            }
        }
    }

    private static int parseTitleId(String target) throws ValidationException {
        try {
            int id = Integer.parseInt(Validator.required("Title id", target));
            if (id < 1) {
                throw new NumberFormatException();
            }
            return id;
        } catch (NumberFormatException e) {
            throw new ValidationException("Title id must be a whole number (pick the title in the list).");
        }
    }

    private static BookCopy sameCopy(Title t, BookCopy c) {
        for (BookCopy cp : t.getCopies()) {
            if (cp.equals(c)) {
                return cp;
            }
        }
        return c;
    }
}
