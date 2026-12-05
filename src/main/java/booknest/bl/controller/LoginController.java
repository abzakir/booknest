package booknest.bl.controller;

import booknest.bl.domain.Member;
import booknest.bl.domain.Staff;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.Session;

/**
 * Minimal login / logout (needed to run the app, not a graded use case).
 */
public class LoginController {

    public static final String ROLE_MEMBER = "MEMBER";

    /** Checks the credentials and returns the role: LIBRARIAN, ADMIN or MEMBER. */
    public String login(String userId, String password) throws ValidationException, BusinessRuleException {
        LibraryContext.checkDatabase();                       // "Cannot connect to database" if MySQL is off
        Object user = LibraryContext.get().auth().login(userId, password);
        if (user instanceof Staff staff) {
            return staff.getRole();                           // polymorphic: Librarian / LibraryAdministrator
        }
        return ROLE_MEMBER;
    }

    public void logout() {
        Session.end();
    }

    public String displayName() {
        return Session.displayName();
    }

    /** "Librarian - Counter A", "Library Administrator (FULL)" or "Member - Undergraduate". */
    public String duty() {
        Staff s = Session.getStaff();
        if (s != null) {
            return s.describeDuty();
        }
        Member m = Session.getMember();
        return m == null ? "" : "Member - " + m.getCategory();
    }

    public boolean isMember() {
        return Session.isMember();
    }

    public boolean isLibrarian() {
        return Session.isLibrarian();
    }

    public String userId() {
        if (Session.getStaff() != null) return Session.getStaff().getStaffId();
        if (Session.getMember() != null) return Session.getMember().getMembershipNo();
        return "";
    }
}
