package booknest.ui;

import booknest.bl.controller.LoginController;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The window after login: sidebar navigation, top bar and the page area.
 * OOP: abstract class - LibrarianDashboard, AdminDashboard and MemberDashboard supply
 * their own navigation (polymorphism decides what each role sees).
 */
public abstract class DashboardShell {

    /** One entry in the sidebar. */
    public record NavItem(String section, String label, String icon, Supplier<Screen> factory) {
    }

    private final BorderPane root = new BorderPane();
    private final StackPane content = new StackPane();
    private final VBox toastLayer = new VBox(10);
    private final Label pageTitle = Ui.label("", "page-title");
    private final Label crumb = Ui.label("", "crumb");
    private final ToggleGroup group = new ToggleGroup();
    private final Map<String, ToggleButton> buttons = new LinkedHashMap<>();
    private final Map<String, NavItem> items = new LinkedHashMap<>();
    protected final LoginController login = new LoginController();
    private boolean switching;

    protected abstract List<NavItem> navItems();

    /** "Librarian", "Administrator" or "Member" - shown in the breadcrumb. */
    protected abstract String roleName();

    /** Called on logout so observers can be removed. */
    protected void onLogout() {
    }

    public Parent build() {
        root.setLeft(sidebar());
        root.setTop(topbar());
        content.getStyleClass().add("content-area");
        toastLayer.setAlignment(Pos.TOP_RIGHT);
        toastLayer.setPadding(new Insets(16));
        toastLayer.setPickOnBounds(false);
        toastLayer.setMouseTransparent(true);
        StackPane centre = new StackPane(content, toastLayer);
        root.setCenter(centre);
        if (!navItems().isEmpty()) {
            navigate(navItems().get(0).label());
        }
        return root;
    }

    private Node sidebar() {
        VBox side = new VBox();
        side.getStyleClass().add("sidebar");

        StackPane logo = new StackPane(Icons.of(Icons.LOGO, 24));
        logo.getStyleClass().add("logo-box");
        VBox brandText = new VBox(0, Ui.label("BookNest", "brand-title"), Ui.label("Library Resource Manager", "brand-sub"));
        HBox brand = new HBox(10, logo, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 4, 10, 4));
        side.getChildren().add(brand);

        String section = null;
        for (NavItem item : navItems()) {
            if (item.section() != null && !item.section().equals(section)) {
                section = item.section();
                side.getChildren().add(Ui.label(section.toUpperCase(), "nav-section"));
            }
            ToggleButton b = new ToggleButton(item.label());
            b.setGraphic(Icons.of(item.icon(), 18));
            b.getStyleClass().add("nav-button");
            b.setToggleGroup(group);
            b.setMaxWidth(Double.MAX_VALUE);
            b.setOnAction(e -> {
                if (!switching) {
                    if (!b.isSelected()) {
                        b.setSelected(true);
                    }
                    openItem(item);
                }
            });
            buttons.put(item.label(), b);
            items.put(item.label(), item);
            side.getChildren().add(b);
        }

        Circle dot = new Circle(4);
        dot.getStyleClass().add("status-dot");
        HBox status = new HBox(8, dot, Ui.label("Connected to MySQL", "sidebar-footer"));
        status.setAlignment(Pos.CENTER_LEFT);
        VBox footer = new VBox(4, status, Ui.label("CS-3004 SDA · Section H", "sidebar-footer"));
        footer.setPadding(new Insets(10, 6, 0, 6));
        side.getChildren().addAll(Ui.spacer(), footer);

        ScrollPane scroll = new ScrollPane(side);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #0f1e3d;");
        return scroll;
    }

    private Node topbar() {
        VBox titles = new VBox(1, pageTitle, crumb);

        Label today = Ui.label(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")), "muted");

        Button theme = new Button();
        theme.getStyleClass().add("icon-button");
        theme.setGraphic(Icons.of(Theme.isDark() ? Icons.SUN : Icons.MOON, 18));
        theme.setTooltip(new Tooltip("Switch light / dark theme"));
        theme.setOnAction(e -> {
            Navigator.toggleTheme();
            theme.setGraphic(Icons.of(Theme.isDark() ? Icons.SUN : Icons.MOON, 18));
        });

        VBox who = new VBox(0, Ui.label(login.displayName(), "h3"), Ui.label(login.duty(), "crumb"));
        who.setAlignment(Pos.CENTER_LEFT);
        HBox user = new HBox(10, Ui.avatar(login.displayName(), false), who);
        user.setAlignment(Pos.CENTER_LEFT);

        Button logout = Ui.ghost("Log out", Icons.LOGOUT);
        logout.setOnAction(e -> {
            onLogout();
            login.logout();
            Navigator.showLogin();
        });

        HBox bar = new HBox(titles, Ui.spacer(), today, theme, user, logout);
        bar.getStyleClass().add("topbar");
        return bar;
    }

    private void openItem(NavItem item) {
        try {
            show(item.factory().get(), item.label());
        } catch (RuntimeException e) {
            Banner b = new Banner();
            b.error(e.getMessage() == null ? "This page could not be opened." : e.getMessage());
            VBox page = new VBox(16, Ui.h1(item.label()), b);
            page.getStyleClass().add("page");
            content.getChildren().setAll(page);
        }
    }

    private void show(Screen screen, String navLabel) {
        screen.attach(this);
        pageTitle.setText(screen.getTitle());
        crumb.setText(roleName() + "  ›  " + navLabel);
        content.getChildren().setAll(screen.view());
        screen.onShow();
    }

    /** Opens the page of a sidebar entry. */
    public void navigate(String navLabel) {
        ToggleButton b = buttons.get(navLabel);
        NavItem item = items.get(navLabel);
        if (b == null || item == null) {
            return;
        }
        switching = true;
        b.setSelected(true);
        switching = false;
        openItem(item);
    }

    /** Opens a prepared page (e.g. Reserve Book with a title already chosen) under a sidebar entry. */
    public void open(Screen screen, String navLabel) {
        ToggleButton b = buttons.get(navLabel);
        if (b != null) {
            switching = true;
            b.setSelected(true);
            switching = false;
        }
        try {
            show(screen, navLabel);
        } catch (RuntimeException e) {
            toast("Could not open the page: " + e.getMessage());
        }
    }

    public boolean has(String navLabel) {
        return buttons.containsKey(navLabel);
    }

    /** A short message in the top-right corner that fades away. */
    public void toast(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.setMaxWidth(360);
        HBox box = new HBox(Icons.of(Icons.BELL, 20), l);
        box.getStyleClass().add("toast");
        box.setMaxWidth(420);
        box.setMaxHeight(HBox.USE_PREF_SIZE);
        toastLayer.getChildren().add(box);
        FadeTransition in = new FadeTransition(Duration.millis(250), box);
        in.setFromValue(0);
        in.setToValue(1);
        PauseTransition stay = new PauseTransition(Duration.seconds(5));
        FadeTransition out = new FadeTransition(Duration.millis(400), box);
        out.setFromValue(1);
        out.setToValue(0);
        SequentialTransition seq = new SequentialTransition(in, stay, out);
        seq.setOnFinished(e -> toastLayer.getChildren().remove(box));
        seq.play();
    }
}
