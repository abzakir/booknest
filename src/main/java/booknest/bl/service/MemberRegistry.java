package booknest.bl.service;

import booknest.bl.domain.ApplicantDetails;
import booknest.bl.domain.Librarian;
import booknest.bl.domain.Member;
import booknest.bl.domain.MembershipCategory;
import booknest.bl.exception.BusinessRuleException;
import booknest.db.dao.CategoryDAO;
import booknest.db.dao.ChargeDAO;
import booknest.db.dao.LoanDAO;
import booknest.db.dao.MemberDAO;
import booknest.db.dao.ReservationDAO;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps the library's members.
 * GRASP: Pure Fabrication - not a domain concept, it exists to give members a home.
 * GRASP: Creator - MemberRegistry records Members, so register() creates the Member (SD-01 3.1.1).
 * GRASP: Low Coupling / Protected Variations - talks to the database only through DAO interfaces.
 */
public class MemberRegistry {

    private final Map<String, Member> members = new HashMap<>();

    private final MemberDAO memberDAO;
    private final CategoryDAO categoryDAO;
    private final LoanDAO loanDAO;
    private final ChargeDAO chargeDAO;
    private final ReservationDAO reservationDAO;

    public MemberRegistry(MemberDAO memberDAO, CategoryDAO categoryDAO, LoanDAO loanDAO,
                          ChargeDAO chargeDAO, ReservationDAO reservationDAO) {
        this.memberDAO = memberDAO;
        this.categoryDAO = categoryDAO;
        this.loanDAO = loanDAO;
        this.chargeDAO = chargeDAO;
        this.reservationDAO = reservationDAO;
    }

    /** SD-01 1.2 categories := getCategories() */
    public List<MembershipCategory> getCategories() {
        return categoryDAO.findAll();
    }

    /** SD-01 2.1 cat := findCategory(categoryId) */
    public MembershipCategory findCategory(int categoryId) throws BusinessRuleException {
        MembershipCategory cat = categoryDAO.findById(categoryId);
        if (cat == null) {
            throw new BusinessRuleException("Membership category " + categoryId + " does not exist.");
        }
        return cat;
    }

    /**
     * Class diagram: + findByMembershipNo(no) : Member.
     * Loads the member with its loans, unpaid charges and reservations, so the Member
     * can answer remainingLimit(), hasOverdue() and outstandingTotal() as the Expert.
     */
    public Member findByMembershipNo(String no) throws BusinessRuleException {
        Member m = memberDAO.findByMembershipNo(no);
        if (m == null) {
            throw new BusinessRuleException("No member has the membership number " + no + ".");
        }
        m.setLoans(loanDAO.findActiveByMember(m));
        m.setCharges(chargeDAO.findOutstandingByMember(m));
        m.setReservations(reservationDAO.findActiveByMember(m));
        members.put(no, m);
        return m;
    }

    /** UC-1 extension 1a: is this person already a member? */
    public Member findByInstitutionalId(String institutionalId) {
        return memberDAO.findByInstitutionalId(institutionalId);
    }

    /**
     * Class diagram: + register(details, category) : Member. SD-01 3.1.
     * GRASP: Creator - SD-01 3.1.1 create(details, cat).
     */
    public Member register(ApplicantDetails details, MembershipCategory category) {
        Librarian librarian = Session.getStaff() instanceof Librarian lib ? lib : null;
        Member m = new Member(memberDAO.nextMembershipNo(), details, category, librarian, LocalDate.now());
        memberDAO.insert(m, PasswordHasher.hash(details.getInitialPassword()));
        members.put(m.getMembershipNo(), m);
        return m;
    }

    /** Class diagram: + save(member). SD-10 4.4 */
    public void save(Member member) {
        memberDAO.update(member);
        members.put(member.getMembershipNo(), member);
    }

    /** UC-10 technology variation: find a member by number, university ID or name. */
    public List<Member> search(String text) {
        return memberDAO.search(text);
    }

    /** Category name -> members (UC-12 "Category distribution" report). */
    public Map<String, Integer> countByCategory() {
        return memberDAO.countByCategory();
    }

    public int count() {
        return memberDAO.countAll();
    }
}
