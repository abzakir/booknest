package booknest.bl.service;

import booknest.bl.domain.LibraryAdministrator;
import booknest.bl.domain.Librarian;
import booknest.bl.domain.Member;
import booknest.bl.domain.Staff;

/**
 * Who is logged in right now (a Staff member or a Member).
 * Controllers read it so the audit log and loans record the acting librarian.
 */
public final class Session {

    private static Staff staff;
    private static Member member;

    private Session() {
    }

    static void startStaff(Staff s) {
        staff = s;
        member = null;
    }

    static void startMember(Member m) {
        member = m;
        staff = null;
    }

    public static void end() {
        staff = null;
        member = null;
    }

    public static Staff getStaff() {
        return staff;
    }

    public static Member getMember() {
        return member;
    }

    public static boolean isLibrarian() {
        return staff instanceof Librarian;
    }

    public static boolean isAdministrator() {
        return staff instanceof LibraryAdministrator;
    }

    public static boolean isMember() {
        return member != null;
    }

    /** Name shown in the dashboard. */
    public static String displayName() {
        if (staff != null) return staff.getName();
        if (member != null) return member.getFullName();
        return "";
    }
}
