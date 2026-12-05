package booknest.bl.domain;

/** Handles account policy, waivers and reports. */
public class LibraryAdministrator extends Staff {

    public static final String ROLE = "ADMIN";

    private String authorityLevel;

    public LibraryAdministrator(String staffId, String fullName, String email, String authorityLevel) {
        super(staffId, fullName, email);
        this.authorityLevel = authorityLevel;
    }

    public String getAuthorityLevel() {
        return authorityLevel;
    }

    public void setAuthorityLevel(String authorityLevel) {
        this.authorityLevel = authorityLevel;
    }

    @Override
    public String getRole() {
        return ROLE;
    }

    @Override
    public String describeDuty() {
        return "Library Administrator" + (authorityLevel == null ? "" : " (" + authorityLevel + ")");
    }
}
