package booknest.ui;

import booknest.bl.controller.DashboardController;
import booknest.bl.service.ReservationObserver;
import javafx.application.Platform;

import java.util.List;

/** Dashboard of the Librarian (counter work). */
public class LibrarianDashboard extends DashboardShell {

    public static final String HOME = "Dashboard";
    public static final String ISSUE = "Issue Book";
    public static final String RETURN = "Return Book";
    public static final String PAY = "Pay Fine (counter)";
    public static final String LOSS = "Lost / Damaged";
    public static final String REGISTER = "Register Member";
    public static final String SEARCH = "Search Catalogue";
    public static final String CATALOGUE = "Manage Catalogue";
    public static final String ACQUISITION = "Acquisitions";

    private final DashboardController dashboard = new DashboardController();

    /** GoF Observer: the dashboard hears when a returned copy is held for a member. */
    private final ReservationObserver holdListener = r -> Platform.runLater(() ->
            toast("Copy " + r.getHeldCopy().getAccessionNo() + " of \"" + r.getTitle().getName()
                    + "\" is now held for " + r.getMember().getFullName() + ". The member has been notified."));

    public LibrarianDashboard() {
        dashboard.addReservationObserver(holdListener);
    }

    @Override
    protected List<NavItem> navItems() {
        return List.of(
                new NavItem(null, HOME, Icons.HOME, () -> new StaffHomeUI(false)),
                new NavItem("Circulation", ISSUE, Icons.ISSUE, IssueBookUI::new),
                new NavItem("Circulation", RETURN, Icons.RETURN, ReturnBookUI::new),
                new NavItem("Circulation", PAY, Icons.CARD, PayFineUI::new),
                new NavItem("Circulation", LOSS, Icons.WARNING, LossDamageUI::new),
                new NavItem("Members", REGISTER, Icons.PEOPLE, RegisterMemberUI::new),
                new NavItem("Members", SEARCH, Icons.SEARCH, SearchCatalogueUI::new),
                new NavItem("Catalogue", CATALOGUE, Icons.BOOKS, CatalogueUI::new),
                new NavItem("Catalogue", ACQUISITION, Icons.CART, AcquisitionUI::new));
    }

    @Override
    protected String roleName() {
        return "Librarian";
    }

    @Override
    protected void onLogout() {
        dashboard.removeReservationObserver(holdListener);
    }
}
