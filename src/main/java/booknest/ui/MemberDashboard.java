package booknest.ui;

import java.util.List;

/** Dashboard of a Member (student or faculty). */
public class MemberDashboard extends DashboardShell {

    public static final String HOME = "My Library";
    public static final String SEARCH = "Search Catalogue";
    public static final String RESERVE = "Reserve Book";
    public static final String RENEW = "Renew Loans";
    public static final String PAY = "Pay Fines";
    public static final String LOSS = "Report Lost / Damaged";

    @Override
    protected List<NavItem> navItems() {
        return List.of(
                new NavItem(null, HOME, Icons.HOME, MemberHomeUI::new),
                new NavItem("Books", SEARCH, Icons.SEARCH, SearchCatalogueUI::new),
                new NavItem("Books", RESERVE, Icons.BOOKMARK, () -> new ReserveBookUI(0)),
                new NavItem("Books", RENEW, Icons.RENEW, RenewLoanUI::new),
                new NavItem("Account", PAY, Icons.CARD, PayFineUI::new),
                new NavItem("Account", LOSS, Icons.WARNING, LossDamageUI::new));
    }

    @Override
    protected String roleName() {
        return "Member";
    }
}
