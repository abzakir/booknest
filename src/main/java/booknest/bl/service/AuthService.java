package booknest.bl.service;

import booknest.bl.domain.Member;
import booknest.bl.domain.Staff;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.db.dao.MemberDAO;
import booknest.db.dao.StaffDAO;

/**
 * Minimal, secure login (not a graded use case). Passwords are checked against BCrypt hashes;
 * the message never says whether the ID or the password was wrong.
 */
public class AuthService {

    private static final String BAD_LOGIN = "The user ID or password is not correct.";

    private final StaffDAO staffDAO;
    private final MemberDAO memberDAO;
    private final MemberRegistry members;

    public AuthService(StaffDAO staffDAO, MemberDAO memberDAO, MemberRegistry members) {
        this.staffDAO = staffDAO;
        this.memberDAO = memberDAO;
        this.members = members;
    }

    /** @return the logged-in Staff (Librarian / LibraryAdministrator) or Member */
    public Object login(String userId, String password) throws ValidationException, BusinessRuleException {
        String id = Validator.required("User ID", userId).toUpperCase();
        Validator.required("Password", password);
        if (Validator.STAFF_ID.matcher(id).matches()) {
            String hash = staffDAO.findPasswordHash(id);
            if (!PasswordHasher.matches(password, hash)) {
                throw new BusinessRuleException(BAD_LOGIN);
            }
            Staff staff = staffDAO.findById(id);
            Session.startStaff(staff);
            return staff;
        }
        if (Validator.MEMBERSHIP_NO.matcher(id).matches()) {
            String hash = memberDAO.findPasswordHash(id);
            if (!PasswordHasher.matches(password, hash)) {
                throw new BusinessRuleException(BAD_LOGIN);
            }
            Member member = members.findByMembershipNo(id);
            Session.startMember(member);
            return member;
        }
        throw new ValidationException("Use a staff ID such as LIB-01 / ADM-01, or a membership number such as BN-10001.");
    }

    public void logout() {
        Session.end();
    }
}
