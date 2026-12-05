package booknest.ui;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.DialogPane;

import java.util.Objects;

/** Light / dark theme: one stylesheet, the ".dark" class on the root switches the palette. */
public final class Theme {

    private static final String CSS = Objects.requireNonNull(
            Theme.class.getResource("/booknest/ui/booknest.css")).toExternalForm();
    private static boolean dark;

    private Theme() {
    }

    public static void apply(Scene scene) {
        if (!scene.getStylesheets().contains(CSS)) {
            scene.getStylesheets().add(CSS);
        }
        applyClass(scene.getRoot());
    }

    public static void apply(DialogPane pane) {
        if (!pane.getStylesheets().contains(CSS)) {
            pane.getStylesheets().add(CSS);
        }
        pane.getStyleClass().add("root");
        applyClass(pane);
    }

    private static void applyClass(Parent root) {
        if (root == null) {
            return;
        }
        root.getStyleClass().remove("dark");
        if (dark) {
            root.getStyleClass().add("dark");
        }
    }

    public static void toggle(Scene scene) {
        dark = !dark;
        apply(scene);
    }

    public static boolean isDark() {
        return dark;
    }
}
