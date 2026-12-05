package booknest.ui;

import javafx.scene.control.Label;

/** A coloured message line (success / error / warning / info). Hidden while empty. */
public class Banner extends Label {

    public enum Kind { SUCCESS, ERROR, WARNING, INFO }

    public Banner() {
        getStyleClass().add("banner");
        setWrapText(true);
        setMaxWidth(Double.MAX_VALUE);
        clear();
    }

    public void show(Kind kind, String text) {
        getStyleClass().removeAll("banner-success", "banner-error", "banner-warning", "banner-info");
        String icon;
        switch (kind) {
            case SUCCESS -> {
                getStyleClass().add("banner-success");
                icon = Icons.CHECK;
            }
            case ERROR -> {
                getStyleClass().add("banner-error");
                icon = Icons.CROSS;
            }
            case WARNING -> {
                getStyleClass().add("banner-warning");
                icon = Icons.WARNING;
            }
            default -> {
                getStyleClass().add("banner-info");
                icon = Icons.INFO;
            }
        }
        setGraphic(Icons.of(icon, 18));
        setText(text);
        setVisible(true);
        setManaged(true);
    }

    public void success(String text) {
        show(Kind.SUCCESS, text);
    }

    public void error(String text) {
        show(Kind.ERROR, text);
    }

    public void warning(String text) {
        show(Kind.WARNING, text);
    }

    public void info(String text) {
        show(Kind.INFO, text);
    }

    public void clear() {
        setText("");
        setGraphic(null);
        setVisible(false);
        setManaged(false);
    }
}
