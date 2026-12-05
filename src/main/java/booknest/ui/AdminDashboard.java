package booknest.ui;

import java.util.List;

/** Dashboard of the Library Administrator (accounts, reports, settings, payroll). */
public class AdminDashboard extends DashboardShell {

    public static final String HOME = "Dashboard";
    public static final String ACCOUNTS = "Member Accounts";
    public static final String REPORTS = "Library Reports";
    public static final String SETTINGS = "Fine & Settings";
    public static final String PAYROLL = "Payroll";
    public static final String SEARCH = "Search Catalogue";

    @Override
    protected List<NavItem> navItems() {
        return List.of(
                new NavItem(null, HOME, Icons.HOME, () -> new StaffHomeUI(true)),
                new NavItem("Administration", ACCOUNTS, Icons.PEOPLE, MemberAccountUI::new),
                new NavItem("Administration", REPORTS, Icons.CHART, ReportUI::new),
                new NavItem("Administration", SETTINGS, Icons.SETTINGS, SettingsUI::new),
                new NavItem("Staff", PAYROLL, Icons.WALLET, PayrollUI::new),
                new NavItem("Catalogue", SEARCH, Icons.SEARCH, SearchCatalogueUI::new));
    }

    @Override
    protected String roleName() {
        return "Administrator";
    }
}
