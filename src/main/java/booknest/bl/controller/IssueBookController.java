package booknest.bl.controller;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.Receipt;
import booknest.bl.domain.Reservation;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.LoanPolicy;
import booknest.bl.service.LoanRegister;
import booknest.bl.service.MemberRegistry;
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
 * UC-4 Issue Book (actor: Librarian). Follows SD-04.
 * GRASP: Controller - each SSD event is one public method that only delegates.
 * Each copy is issued inside one database transaction (loan INSERT + copy UPDATE).
 */
public class IssueBookController {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final MemberRegistry members;
    private final LoanRegister loans;
    private final LoanPolicy policy;
    private final TitleCatalogue catalogue;    // SD-04 lifeline :TitleCatalogue (findCopy)
    private final ReservationQueue queue;      // a copy held for this member is collected here

    private Member member;
    private String blockReason;
    private final List<Loan> issued = new ArrayList<>();
    private Receipt receipt;

    public IssueBookController() {
        this(LibraryContext.get().members(), LibraryContext.get().loans(), LibraryContext.get().loanPolicy(),
                LibraryContext.get().catalogue(), LibraryContext.get().queue());
    }

    public IssueBookController(MemberRegistry members, LoanRegister loans, LoanPolicy policy,
                               TitleCatalogue catalogue, ReservationQueue queue) {
        this.members = members;
        this.loans = loans;
        this.policy = policy;
        this.catalogue = catalogue;
        this.queue = queue;
    }

    /**
     * SSD event 1: enterMembershipId(membershipNo). SD-04 1.1
     * Returns memberDetails (with loans, remaining limit, unpaid fine and held copies).
     */
    public Member enterMembershipId(String membershipNo) throws ValidationException, BusinessRuleException {
        String no = Validator.membershipNo(membershipNo);
        Member m = members.findByMembershipNo(no);                  // SD-04 1.2
        boolean active = m.isActive();                              // SD-04 1.3
        int remaining = m.remainingLimit();                         // SD-04 1.4
        boolean overdue = m.hasOverdue();                           // SD-04 1.5
        member = m;
        issued.clear();
        receipt = null;
        // UC-4 ext 1a: no issue at all while a rule blocks the member; the UI shows why.
        blockReason = (!active || overdue || remaining == 0 || !policy.canBorrow(m, 0))
                ? policy.borrowRefusal(m, 0) : null;
        return m;
    }

    /** Why this member cannot borrow at all right now (null when they can). */
    public String getBlockReason() {
        return blockReason;
    }

    /** SSD event 2 (loop): enterCopyId(accessionNo). Returns the loan (title, dueDate). SD-04 2.x */
    public Loan enterCopyId(String accessionNo) throws ValidationException, BusinessRuleException {
        if (member == null) {
            throw new BusinessRuleException("Enter the membership number first.");
        }
        String acc = Validator.accessionNo(accessionNo);
        BookCopy cp = catalogue.findCopy(acc);                                        // SD-04 2.1

        Reservation held = cp.getStatus() == CopyStatus.ON_HOLD ? queue.heldFor(cp) : null;
        boolean heldForMember = held != null && held.getMember().equals(member);
        if (!cp.isAvailable() && !heldForMember) {                                    // SD-04 2.2
            throw new BusinessRuleException(whyNotAvailable(cp, held));               // UC-4 ext 1b
        }
        if (cp.getTitle().isReferenceOnly()) {
            throw new BusinessRuleException("\"" + cp.getTitle().getName() + "\" is reference-only and cannot leave the library.");
        }
        if (!policy.canBorrow(member, issued.size())) {                               // SD-04 2.3
            throw new BusinessRuleException(policy.borrowRefusal(member, issued.size())); // UC-4 ext 1a / 1c
        }
        LocalDate due = policy.dueDateFor(member.getCategory(), LocalDate.now());     // SD-04 2.4

        Loan l;
        try (TransactionScope tx = TransactionScope.begin()) {
            l = loans.issue(member, cp, due);                                         // SD-04 2.5 (2.5.1 create)
            cp.markOnLoan();                                                          // SD-04 2.6
            catalogue.saveCopy(cp);
            if (heldForMember) {
                queue.collect(held);
            }
            tx.commit();
        }
        issued.add(l);
        return l;
    }

    private String whyNotAvailable(BookCopy cp, Reservation held) {
        if (cp.getStatus() == CopyStatus.ON_LOAN && cp.getCurrentLoan() != null) {
            Loan out = cp.getCurrentLoan();
            return "Copy " + cp.getAccessionNo() + " is already issued to " + out.getMember().getFullName() + " ("
                    + out.getMember().getMembershipNo() + ") and is due back on " + DAY.format(out.getDueDate())
                    + ". Keep this copy aside.";
        }
        if (cp.getStatus() == CopyStatus.ON_HOLD) {
            return "Copy " + cp.getAccessionNo() + " is being held for " + (held == null ? "another member"
                    : held.getMember().getFullName() + " (" + held.getMember().getMembershipNo() + ")")
                    + " who reserved it.";
        }
        return "Copy " + cp.getAccessionNo() + " is " + cp.getStatus().name().toLowerCase().replace('_', ' ')
                + " and cannot be issued.";
    }

    /** SSD event 3: endIssue(). Returns copiesIssued and earliestDueDate (in the receipt). */
    public Receipt endIssue() throws BusinessRuleException {
        if (member == null) {
            throw new BusinessRuleException("No issue is in progress.");
        }
        receipt = new Receipt("Loan receipt", member.getMembershipNo() + " " + member.getFullName(),
                Session.getStaff() == null ? null : Session.getStaff().getName());
        for (Loan l : issued) {
            receipt.addLine(new Receipt.Line(l.getCopy().getAccessionNo(), l.getTitle().getName(), "Due", l.getDueDate(), 0));
        }
        if (receipt.earliestDate() != null) {
            receipt.addFooter("Earliest due date: " + DAY.format(receipt.earliestDate()));
        }
        receipt.addFooter("Late returns are fined per day. Renew online before the due date.");
        return receipt;
    }

    /** SSD event 4: requestLoanReceipt(). Returns the printable loanReceipt. */
    public String requestLoanReceipt() throws BusinessRuleException {
        if (receipt == null) {
            endIssue();
        }
        return receipt.format();
    }

    public List<Loan> getIssued() {
        return Collections.unmodifiableList(issued);
    }

    public Member getMember() {
        return member;
    }
}
