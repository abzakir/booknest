package booknest.ui;

import booknest.bl.controller.LoginController;
import javafx.application.HostServices;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.File;

/** Switches between the login screen and the role dashboards; owns the single Scene. */
public final class Navigator {

    private static Stage stage;
    private static Scene scene;
    private static HostServices hostServices;
    private static DashboardShell shell;

    private Navigator() {
    }

    static void init(Stage primary, HostServices host) {
        stage = primary;
        hostServices = host;
        scene = new Scene(new StackPane(), 1320, 840);
        Theme.apply(scene);
        stage.setScene(scene);
        stage.getIcons().add(appIcon());
    }

    public static Stage stage() {
        return stage;
    }

    public static void showLogin() {
        shell = null;
        setRoot(new LoginUI().build());
        stage.setTitle("BookNest - Sign in");
    }

    /** Opens the dashboard for the role returned by LoginController. */
    public static void showDashboard(String role) {
        switch (role) {
            case "ADMIN" -> shell = new AdminDashboard();
            case "LIBRARIAN" -> shell = new LibrarianDashboard();
            default -> shell = new MemberDashboard();
        }
        setRoot(shell.build());
        stage.setTitle("BookNest - " + new LoginController().displayName());
    }

    public static DashboardShell shell() {
        return shell;
    }

    private static void setRoot(Parent root) {
        scene.setRoot(root);
        Theme.apply(scene);
    }

    public static void toggleTheme() {
        Theme.toggle(scene);
    }

    /** Opens a file (an exported report) with the program Windows uses for it. */
    public static void openFile(String path) {
        if (hostServices != null) {
            hostServices.showDocument(new File(path).toURI().toString());
        }
    }

    private static WritableImage appIcon() {
        StackPane p = new StackPane(Icons.of(Icons.LOGO, 40));
        p.setStyle("-fx-background-color: linear-gradient(to bottom right, #2dd4bf, #0d9488); -fx-background-radius: 14;");
        p.lookupAll(".icon").forEach(n -> n.setStyle(n.getStyle() + "-fx-stroke: white;"));
        p.setPrefSize(64, 64);
        new Scene(p, 64, 64, Color.TRANSPARENT);
        SnapshotParameters sp = new SnapshotParameters();
        sp.setFill(Color.TRANSPARENT);
        return p.snapshot(sp, null);
    }
}
