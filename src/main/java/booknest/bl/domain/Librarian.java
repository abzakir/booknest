package booknest.bl.domain;

/** Runs the counter: registration, issue, return, catalogue, orders. */
public class Librarian extends Staff {

    public static final String ROLE = "LIBRARIAN";

    private String counterDesk;

    public Librarian(String staffId, String fullName, String email, String counterDesk) {
        super(staffId, fullName, email);
        this.counterDesk = counterDesk;
    }

    public String getCounterDesk() {
        return counterDesk;
    }

    public void setCounterDesk(String counterDesk) {
        this.counterDesk = counterDesk;
    }

    @Override
    public String getRole() {
        return ROLE;
    }

    @Override
    public String describeDuty() {
        return "Librarian" + (counterDesk == null ? "" : " - " + counterDesk);
    }
}
