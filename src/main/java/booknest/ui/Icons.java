package booknest.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/** Simple line icons drawn on a 24 x 24 grid (stroke colour comes from the CSS class "icon"). */
public final class Icons {

    public static final String HOME = "M3 11 L12 4 L21 11 M5.5 9.5 V20 H10 V14.5 H14 V20 H18.5 V9.5";
    public static final String SEARCH = "M4 10.5 A6.5 6.5 0 1 0 17 10.5 A6.5 6.5 0 1 0 4 10.5 M15.3 15.3 L21 21";
    public static final String BOOKMARK = "M6 3.5 H18 V21 L12 16.5 L6 21 Z";
    public static final String ISSUE = "M4 4 H11 V20 H4 Z M14 12 H21 M18 8.8 L21.2 12 L18 15.2";
    public static final String RETURN = "M13 4 H20 V20 H13 Z M3 12 H10 M6.8 8.8 L3.6 12 L6.8 15.2";
    public static final String RENEW = "M19.5 12 A7.5 7.5 0 1 1 17.3 6.7 M19.8 3.5 V7.5 H15.8";
    public static final String CARD = "M3 6 H21 V18 H3 Z M3 10 H21 M6.5 14.5 H10";
    public static final String WARNING = "M12 3.5 L21.5 20 H2.5 Z M12 9.5 V14 M12 16.8 V17.2";
    public static final String BOOKS = "M4 4 H8 V20 H4 Z M10 4 H14 V20 H10 Z M16 5.2 L19.4 4.3 L22.4 18.8 L19 19.7 Z";
    public static final String PEOPLE = "M9 11 A3.5 3.5 0 1 0 9 4 A3.5 3.5 0 1 0 9 11 M2.5 20 C2.5 14.5 15.5 14.5 15.5 20 M16 4.6 A3 3 0 0 1 16 10.4 M18 14.4 C20.5 15 21.5 17 21.5 20";
    public static final String CART = "M2 4 H5 L7.5 15 H18 L20.5 7.5 H6.2 M8 19.5 A1.5 1.5 0 1 0 11 19.5 A1.5 1.5 0 1 0 8 19.5 M15 19.5 A1.5 1.5 0 1 0 18 19.5 A1.5 1.5 0 1 0 15 19.5";
    public static final String CHART = "M4 20 H20 M7 17 V11 M12 17 V6 M17 17 V13";
    public static final String WALLET = "M3 6.5 H21 V18 H3 Z M12 9.5 A2.75 2.75 0 1 0 12 15 A2.75 2.75 0 1 0 12 9.5 M6 9.5 V9.6 M18 15 V15.1";
    public static final String SETTINGS = "M12 9 A3 3 0 1 0 12 15 A3 3 0 1 0 12 9 M12 2.5 V5 M12 19 V21.5 M2.5 12 H5 M19 12 H21.5 M5.3 5.3 L7 7 M17 17 L18.7 18.7 M5.3 18.7 L7 17 M17 7 L18.7 5.3";
    public static final String LOGOUT = "M10 4 H4.5 V20 H10 M15 8 L19 12 L15 16 M8.5 12 H19";
    public static final String SUN = "M12 8 A4 4 0 1 0 12 16 A4 4 0 1 0 12 8 M12 2.5 V4.5 M12 19.5 V21.5 M2.5 12 H4.5 M19.5 12 H21.5 M5.3 5.3 L6.7 6.7 M17.3 17.3 L18.7 18.7 M5.3 18.7 L6.7 17.3 M17.3 6.7 L18.7 5.3";
    public static final String MOON = "M20 14.5 A8.5 8.5 0 1 1 9.5 4 A6.8 6.8 0 0 0 20 14.5 Z";
    public static final String USER = "M12 12 A4 4 0 1 0 12 4 A4 4 0 1 0 12 12 M4.5 21 C4.5 15.5 19.5 15.5 19.5 21";
    public static final String LOGO = "M2.5 5.5 C6 4 9 4.5 12 6.5 C15 4.5 18 4 21.5 5.5 V19 C18 17.5 15 18 12 20 C9 18 6 17.5 2.5 19 Z M12 6.5 V20";
    public static final String BELL = "M6 16.5 V11 A6 6 0 0 1 18 11 V16.5 L19.8 18.5 H4.2 Z M10 21 H14";
    public static final String CHECK = "M4.5 12.5 L9.5 17.5 L19.5 7";
    public static final String CROSS = "M6 6 L18 18 M18 6 L6 18";
    public static final String INFO = "M12 3.5 A8.5 8.5 0 1 0 12 20.5 A8.5 8.5 0 1 0 12 3.5 M12 11 V16.5 M12 7.6 V8";
    public static final String PLUS = "M12 5 V19 M5 12 H19";
    public static final String RECEIPT = "M6 3 H18 V21 L15.5 19.5 L13 21 L10.5 19.5 L8 21 L6 19.5 Z M9 8 H15 M9 12 H15 M9 16 H12.5";
    public static final String CLOCK = "M12 3.5 A8.5 8.5 0 1 0 12 20.5 A8.5 8.5 0 1 0 12 3.5 M12 7.5 V12 L15 14";
    public static final String DOWNLOAD = "M12 4 V15 M7.5 10.5 L12 15 L16.5 10.5 M4.5 19.5 H19.5";
    public static final String TRASH = "M4.5 7 H19.5 M9.5 7 V4.5 H14.5 V7 M6.5 7 L7.5 20 H16.5 L17.5 7";
    public static final String EDIT = "M4 20 L4.5 16 L15.5 5 L19 8.5 L8 19.5 Z M13.5 7 L17 10.5";
    public static final String MAIL = "M3 6 H21 V18 H3 Z M3.5 6.5 L12 13 L20.5 6.5";

    private Icons() {
    }

    /** An icon of the given size in pixels. */
    public static Node of(String path, double size) {
        SVGPath svg = new SVGPath();
        svg.setContent(path);
        svg.getStyleClass().add("icon");
        svg.setStyle("-fx-fill: transparent; -fx-stroke-width: 1.8; -fx-stroke-line-cap: round; -fx-stroke-line-join: round;");
        double scale = size / 24.0;
        svg.setScaleX(scale);
        svg.setScaleY(scale);
        StackPane box = new StackPane(new Group(svg));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setMouseTransparent(true);
        return box;
    }

    public static Node of(String path) {
        return of(path, 18);
    }
}
