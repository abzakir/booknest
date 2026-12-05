package booknest.ui;

import javafx.application.Application;
import javafx.stage.Stage;

/**
 * JavaFX entry point (mvn clean javafx:run).
 * Layers: ui (this package) -> bl.controller -> bl.domain / bl.service -> db.dao -> db.mysql -> MySQL.
 */
public class BookNestApp extends Application {

    @Override
    public void start(Stage stage) {
        Navigator.init(stage, getHostServices());
        Navigator.showLogin();
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
