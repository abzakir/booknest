package booknest.ui;

import booknest.bl.controller.LoginController;
import booknest.bl.exception.BookNestException;
import booknest.bl.exception.DataAccessException;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Minimal, secure login (not a graded use case): one form for staff and members. */
public class LoginUI {

    private final LoginController controller = new LoginController();
    private final TextField userId = new TextField();
    private final PasswordField password = new PasswordField();
    private final Banner banner = new Banner();
    private final Button signIn = Ui.primary("Sign in", Icons.LOGOUT);
    private final ProgressIndicator spinner = new ProgressIndicator();

    public Parent build() {
        HBox root = new HBox(brandPanel(), formPanel());
        HBox.setHgrow(root.getChildren().get(1), Priority.ALWAYS);
        return root;
    }

    private Node brandPanel() {
        StackPane logo = new StackPane(Icons.of(Icons.LOGO, 34));
        logo.getStyleClass().add("logo-box");
        logo.setStyle("-fx-min-width: 58; -fx-min-height: 58; -fx-max-width: 58; -fx-max-height: 58; -fx-background-radius: 16;");
        logo.lookupAll(".icon").forEach(n -> n.setStyle(n.getStyle() + "-fx-stroke: white;"));

        Label title = Ui.label("BookNest", "login-title");
        Label tag = Ui.label("Intelligent Library Resource Management for academic libraries", "muted");
        tag.setStyle("-fx-font-size: 15px;");

        VBox features = new VBox(16,
                feature(Icons.ISSUE, "Fast circulation", "Issue, return, renew and reserve with every rule checked."),
                feature(Icons.CARD, "Fines and payments", "Overdue fines worked out by policy, paid by card, wallet or cash."),
                feature(Icons.CHART, "Reports that matter", "Circulation, overdue lists, fine collection and spending."));

        VBox box = new VBox(18, logo, title, tag, features, Ui.spacer(),
                Ui.label("CS-3004 Software Design & Analysis  ·  Section H", "muted"),
                Ui.label("Usman Asmatullah (25I-0624)  ·  Abdul Zakir (25I-0563)", "muted"));
        box.getStyleClass().add("login-brand");
        box.setPrefWidth(520);
        box.setMinWidth(440);
        return box;
    }

    private Node feature(String icon, String head, String text) {
        StackPane ic = new StackPane(Icons.of(icon, 20));
        ic.getStyleClass().add("feature-icon");
        VBox t = new VBox(2, Ui.label(head, "h3"), Ui.label(text, "muted"));
        HBox row = new HBox(12, ic, t);
        row.getStyleClass().add("login-feature");
        return row;
    }

    private Node formPanel() {
        userId.setPromptText("LIB-01, ADM-01 or BN-10001");
        password.setPromptText("Password");
        userId.setOnAction(e -> password.requestFocus());
        password.setOnAction(e -> signIn());
        signIn.setMaxWidth(Double.MAX_VALUE);
        signIn.setDefaultButton(true);
        signIn.setOnAction(e -> signIn());
        spinner.setPrefSize(22, 22);
        spinner.setVisible(false);

        VBox demo = new VBox(4,
                Ui.label("Demo accounts", "field-label"),
                Ui.label("Librarian   LIB-01 / librarian123", "mono", "small"),
                Ui.label("Admin       ADM-01 / admin123", "mono", "small"),
                Ui.label("Member      BN-10002 / member123", "mono", "small"));
        demo.getStyleClass().add("demo-box");

        VBox card = new VBox(
                Ui.h1("Welcome back"),
                Ui.muted("Sign in with your staff ID or your membership number."),
                fieldBlock("User ID", userId),
                fieldBlock("Password", password),
                banner,
                new HBox(10, signIn, spinner),
                demo);
        card.getStyleClass().addAll("card", "login-card");
        HBox.setHgrow(signIn, Priority.ALWAYS);

        Button theme = new Button();
        theme.getStyleClass().add("icon-button");
        theme.setGraphic(Icons.of(Theme.isDark() ? Icons.SUN : Icons.MOON, 18));
        theme.setTooltip(new Tooltip("Switch light / dark theme"));
        theme.setOnAction(e -> {
            Navigator.toggleTheme();
            theme.setGraphic(Icons.of(Theme.isDark() ? Icons.SUN : Icons.MOON, 18));
        });
        HBox top = new HBox(Ui.spacer(), theme);
        top.setPadding(new Insets(18, 22, 0, 0));

        StackPane centre = new StackPane(card);
        centre.setAlignment(Pos.CENTER);
        VBox.setVgrow(centre, Priority.ALWAYS);
        VBox panel = new VBox(top, centre);
        panel.getStyleClass().add("content-area");
        return panel;
    }

    private Node fieldBlock(String label, Node field) {
        return new VBox(6, Ui.label(label, "field-label"), field);
    }

    private void signIn() {
        banner.clear();
        boolean ok = InputCheck.required(userId) & InputCheck.required(password);
        if (!ok) {
            banner.warning("Enter your user ID and password.");
            return;
        }
        String id = userId.getText().trim();
        String pw = password.getText();
        signIn.setDisable(true);
        spinner.setVisible(true);
        banner.info("Connecting to the database... (the first start after a reboot takes a few seconds)");
        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                return controller.login(id, pw);
            }
        };
        task.setOnSucceeded(e -> Navigator.showDashboard(task.getValue()));
        task.setOnFailed(e -> {
            signIn.setDisable(false);
            spinner.setVisible(false);
            Throwable t = task.getException();
            if (t instanceof BookNestException || t instanceof DataAccessException) {
                banner.error(t.getMessage());
            } else {
                banner.error("Could not sign in: " + t.getMessage());
            }
            password.clear();
            password.requestFocus();
        });
        Thread th = new Thread(task, "login");
        th.setDaemon(true);
        th.start();
    }
}
