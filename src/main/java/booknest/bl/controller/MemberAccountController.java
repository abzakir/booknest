package booknest.bl.controller;

import booknest.bl.domain.AccountChange;
import booknest.bl.domain.Charge;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.MemberStatus;
import booknest.bl.domain.MembershipCategory;
import booknest.bl.domain.Reservation;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.external.Notifier;
import booknest.bl.service.AccountLedger;
import booknest.bl.service.AuditTrail;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.LoanRegister;
import booknest.bl.service.MemberRegistry;
import booknest.bl.service.ReservationQueue;
import booknest.bl.service.Session;
import booknest.bl.service.TransactionScope;
import booknest.bl.service.Validator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * UC-10 Manage Member Accounts (actor: Library Administrator). Follows SD-10.
 * GRASP: Controller. Every change needs a reason and is written to the audit log.
 */
public class MemberAccountController {

    /** Response of identifyMember: memberRecord, changeHistory (SSD UC-10). */
    public record MemberRecord(Member member, List<Charge> charges, List<AuditTrail.Entry> changeHistory) {
    }

    /** Response of supplyNewValue: consequences, affectedLoansAndReservations (SSD UC-10). */
    public record Consequences(List<String> consequences, List<Loan> loans, List<Reservation> reservations) {
    }

    /** Response of confirmChange: updatedRecord (+ whether the member could be told). */
    public record ChangeResult(Member member, String summary, boolean notified) {
    }

    private final MemberRegistry members;
    private final Notifier notifier;
    private final AuditTrail audit;
    private final LoanRegister loans;          // SD-10 3.1 activeLoansFor
    private final ReservationQueue queue;      // SD-10 3.2 reservationsFor
    private final AccountLedger ledger;        // "settle a disputed charge" (UC-10 step 3)

    private Member member;
    private AccountChange changeType;
    private Object value;
    private String reason;

    public MemberAccountController() {
        this(LibraryContext.get().members(), LibraryContext.get().notifier(), LibraryContext.get().audit(),
                LibraryContext.get().loans(), LibraryContext.get().queue(), LibraryContext.get().ledger());
    }

    public MemberAccountController(MemberRegistry members, Notifier notifier, AuditTrail audit, LoanRegister loans,
                                   ReservationQueue queue, AccountLedger ledger) {
        this.members = members;
        this.notifier = notifier;
        this.audit = audit;
        this.loans = loans;
        this.queue = queue;
        this.ledger = ledger;
    }

    /** SSD event 1: identifyMember(membershipNo). SD-10 1.x */
    public MemberRecord identifyMember(String membershipNo) throws ValidationException, BusinessRuleException {
        member = members.findByMembershipNo(Validator.membershipNo(membershipNo));   // SD-10 1.2
        changeType = null;
        value = null;
        return new MemberRecord(member, member.getCharges(), audit.historyOf(member.getMembershipNo()));
    }

    /** UC-10 technology variation: find the member by name or university ID. */
    public List<Member> findMembers(String text) throws ValidationException {
        String t = Validator.required("Search text", text);
        if (t.length() < 2) {
            throw new ValidationException("Type at least 2 characters.");
        }
        return members.search(t);
    }

    /** SSD event 2: stateChange(changeType). Checks the change makes sense for this member. */
    public void stateChange(AccountChange type) throws ValidationException, BusinessRuleException {
        if (member == null) {
            throw new BusinessRuleException("Identify the member first.");
        }
        if (type == null) {
            throw new ValidationException("Choose the change to make.");
        }
        MemberStatus s = member.getStatus();
        switch (type) {
            case SUSPEND -> {
                if (s == MemberStatus.SUSPENDED) throw new BusinessRuleException("The account is already suspended.");
            }
            case REINSTATE -> {
                if (s != MemberStatus.SUSPENDED && s != MemberStatus.EXPIRED) {
                    throw new BusinessRuleException("Only a suspended or expired account can be reinstated (status is " + s + ").");
                }
            }
            case CONFIRM_DEPOSIT -> {
                if (member.isDepositPaid()) throw new BusinessRuleException("The deposit has already been received.");
            }
            case WAIVE_CHARGE -> {
                if (member.getCharges().isEmpty()) throw new BusinessRuleException("This member has no unpaid charge to waive.");
            }
            default -> {
                // extend membership and change category apply to every account
            }
        }
        changeType = type;
        value = null;
    }

    /**
     * SSD event 3: supplyNewValue(value, reason). SD-10 3.x
     * value: a LocalDate (extend), a category id (change category), a charge id (waive), or null.
     */
    public Consequences supplyNewValue(Object newValue, String why) throws ValidationException, BusinessRuleException {
        if (changeType == null) {
            throw new BusinessRuleException("State the change first.");
        }
        String r = Validator.reason(why);                                       // UC-10: no change without a reason
        List<Loan> open = loans.activeLoansFor(member);                         // SD-10 3.1
        List<Reservation> queued = queue.reservationsFor(member);               // SD-10 3.2
        List<String> consequences = new ArrayList<>();
        Object checked = null;
        switch (changeType) {
            case SUSPEND -> {
                consequences.add("The member cannot borrow, renew or reserve at any counter.");
                if (!open.isEmpty()) consequences.add(open.size() + " book(s) on loan keep their due dates and must be returned.");
                if (!queued.isEmpty()) consequences.add(queued.size() + " reservation(s) stay in the queue but cannot be collected while suspended.");
            }
            case REINSTATE -> consequences.add("The member can borrow, renew and reserve again.");
            case CONFIRM_DEPOSIT -> consequences.add("The deposit is recorded and the account becomes ACTIVE.");
            case EXTEND_MEMBERSHIP -> {
                if (!(newValue instanceof LocalDate date)) throw new ValidationException("Pick the new expiry date.");
                Validator.futureDate("New expiry date", date);
                if (!date.isAfter(member.getExpiryDate())) {
                    throw new ValidationException("The new expiry date must be after " + member.getExpiryDate() + ".");
                }
                checked = date;
                consequences.add("Membership will run until " + date + ".");
            }
            case CHANGE_CATEGORY -> {
                if (!(newValue instanceof Integer id)) throw new ValidationException("Pick the new category.");
                MembershipCategory cat = members.findCategory(id);
                if (cat.equals(member.getCategory())) throw new ValidationException("The member is already in " + cat + ".");
                checked = cat;
                consequences.add("Borrowing limit becomes " + cat.getBorrowingLimit() + ", loan period "
                        + cat.getLoanPeriodDays() + " days.");
                if (open.size() > cat.getBorrowingLimit()) {                    // UC-10 ext 1b
                    consequences.add("The member already has " + open.size() + " books, more than the new limit. "
                            + "They keep them until their due dates, but no new issue is allowed until under the limit.");
                }
            }
            case WAIVE_CHARGE -> {
                if (!(newValue instanceof Integer id)) throw new ValidationException("Pick the charge to waive.");
                Charge target = null;
                for (Charge c : member.getCharges()) {
                    if (c.getChargeId() == id) target = c;
                }
                if (target == null) throw new BusinessRuleException("Charge " + id + " is not an unpaid charge of this member.");
                checked = target;
                consequences.add(String.format("Charge %d of Rs %.2f is written off; the balance drops by that amount.",
                        target.getChargeId(), target.getAmount()));
            }
            default -> throw new BusinessRuleException("Unknown change.");
        }
        value = checked;
        reason = r;
        return new Consequences(consequences, open, queued);
    }

    /** SSD event 4: confirmChange(). SD-10 4.x - one transaction, then the notification. */
    public ChangeResult confirmChange() throws BusinessRuleException {
        if (changeType == null || reason == null) {
            throw new BusinessRuleException("Supply the new value and the reason first.");
        }
        String summary;
        try (TransactionScope tx = TransactionScope.begin()) {
            switch (changeType) {                                               // alt on changeType
                case SUSPEND -> {
                    member.setStatus(MemberStatus.SUSPENDED, reason);           // SD-10 4.1
                    summary = "account suspended";
                }
                case REINSTATE -> {
                    member.setStatus(MemberStatus.ACTIVE, reason);              // SD-10 4.1
                    summary = "account reinstated";
                }
                case CONFIRM_DEPOSIT -> {
                    member.confirmDeposit();                                    // SD-10 4.1 (status becomes ACTIVE)
                    summary = "security deposit received - borrowing allowed";
                }
                case EXTEND_MEMBERSHIP -> {
                    member.extendExpiry((LocalDate) value);                     // SD-10 4.2
                    summary = "membership extended to " + value;
                }
                case CHANGE_CATEGORY -> {
                    member.changeCategory((MembershipCategory) value);          // SD-10 4.3
                    summary = "category changed to " + value;
                }
                default -> {
                    Charge c = (Charge) value;
                    ledger.waive(c);
                    summary = String.format("charge %d (Rs %.2f) waived", c.getChargeId(), c.getAmount());
                }
            }
            members.save(member);                                               // SD-10 4.4
            audit.record(Session.getStaff(), changeType.name(),
                    member + " | " + summary + " | reason: " + reason);         // SD-10 4.6
            tx.commit();
        }
        boolean notified;
        try {
            notified = notifier.notifyMember(member, summary + " (" + reason + ")");   // SD-10 4.5
        } catch (RuntimeException e) {
            notified = false;                                                   // UC-10 ext 1c: the change still stays
        }
        Member updated = members.findByMembershipNo(member.getMembershipNo());
        member = updated;
        changeType = null;
        reason = null;
        return new ChangeResult(updated, summary, notified);
    }

    public List<MembershipCategory> categories() {
        return members.getCategories();
    }
}
