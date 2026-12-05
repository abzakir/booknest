package booknest.bl.controller;

import booknest.bl.domain.ApplicantDetails;
import booknest.bl.domain.Member;
import booknest.bl.domain.MembershipCategory;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.AuditTrail;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.MemberRegistry;
import booknest.bl.service.Session;
import booknest.bl.service.TransactionScope;
import booknest.bl.service.Validator;

import java.time.LocalDate;
import java.util.List;

/**
 * UC-1 Register Member (actor: Librarian). Follows SD-01.
 * GRASP: Controller - receives the three system events of the SSD and only delegates.
 */
public class RegisterMemberController {

    /** Response of enterApplicantDetails: borrowingLimit, loanPeriod, expiryDate (SSD UC-1). */
    public record Terms(String categoryName, int borrowingLimit, int loanPeriodDays, LocalDate expiryDate,
                        double depositRequired) {
    }

    private final MemberRegistry members;
    private final AuditTrail audit;

    private ApplicantDetails details;
    private MembershipCategory category;

    public RegisterMemberController() {
        this(LibraryContext.get().members(), LibraryContext.get().audit());
    }

    public RegisterMemberController(MemberRegistry members, AuditTrail audit) {
        this.members = members;
        this.audit = audit;
    }

    /** SSD event 1: startMemberRegistration(). SD-01 1.1 */
    public List<MembershipCategory> startMemberRegistration() {
        details = null;
        category = null;
        return members.getCategories();                                         // SD-01 1.2
    }

    /** SSD event 2: enterApplicantDetails(details, categoryId). SD-01 2.x */
    public Terms enterApplicantDetails(ApplicantDetails details, int categoryId)
            throws ValidationException, BusinessRuleException {
        Validator.noneMissing(details.missingFields());                         // UC-1 ext 1b
        Validator.institutionalId(details.getInstitutionalId());
        Validator.email(details.getEmail());
        Validator.password(details.getInitialPassword());
        if (details.getFullName().length() < 3) {
            throw new ValidationException("Full name must have at least 3 letters.");
        }

        Member existing = members.findByInstitutionalId(details.getInstitutionalId());
        if (existing != null) {                                                 // UC-1 ext 1a
            throw new BusinessRuleException("This person is already a member: " + existing.getMembershipNo() + " "
                    + existing.getFullName() + " (" + existing.getCategory() + ", " + existing.getStatus()
                    + ", expires " + existing.getExpiryDate() + "). Registration stopped.");
        }

        MembershipCategory cat = members.findCategory(categoryId);              // SD-01 2.1
        int limit = cat.getBorrowingLimit();                                    // SD-01 2.2
        int period = cat.getLoanPeriodDays();                                   // SD-01 2.3
        this.details = details;
        this.category = cat;
        return new Terms(cat.getName(), limit, period,
                LocalDate.now().plusYears(Member.MEMBERSHIP_YEARS), cat.getDepositAmount());
    }

    /** SSD event 3: recordSecurityDeposit(amount). Returns the member record with its new number. SD-01 3.x */
    public Member recordSecurityDeposit(double amount) throws ValidationException, BusinessRuleException {
        if (details == null || category == null) {
            throw new BusinessRuleException("Enter and check the applicant details first.");
        }
        Validator.nonNegativeAmount("Deposit", amount);
        if (amount > category.getDepositAmount()) {
            throw new ValidationException(String.format("The deposit for %s is Rs %.2f; do not take more.",
                    category.getName(), category.getDepositAmount()));
        }
        Member m;
        try (TransactionScope tx = TransactionScope.begin()) {
            m = members.register(details.withDeposit(amount), category);        // SD-01 3.1 (3.1.1 create)
            audit.record(Session.getStaff(), "MEMBER_REGISTERED", m);           // SD-01 3.2
            tx.commit();
        }
        details = null;
        category = null;
        return m;
    }
}
