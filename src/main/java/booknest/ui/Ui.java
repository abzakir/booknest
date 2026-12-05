package booknest.ui;

import booknest.bl.exception.BookNestException;
import booknest.bl.exception.DataAccessException;
import booknest.bl.exception.ValidationException;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.function.Function;

/** Small factory of styled JavaFX nodes and the single place where errors become friendly messages. */
public final class Ui {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private Ui() {
    }

    /** An event handler body that may throw any business exception. */
    @FunctionalInterface
    public interface UiAction {
        void run() throws Exception;
    }

    /**
     * Runs a handler and turns every exception into a message in the banner. The user never
     * sees a stack trace; "Cannot connect to database" is shown when MySQL is off.
     */
    public static boolean runSafely(Banner banner, UiAction action) {
        try {
            banner.clear();
            action.run();
            return true;
        } catch (ValidationException e) {
            banner.warning(e.getMessage());
        } catch (BookNestException e) {
            banner.error(e.getTitle() + ": " + e.getMessage());
        } catch (DataAccessException e) {
            banner.error(e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            banner.error(e.getMessage());
        } catch (Exception e) {
            banner.error("Something went wrong: " + e.getMessage());
        }
        return false;
    }

    // ------------------------------------------------------------------ text

    public static Label label(String text, String... styles) {
        Label l = new Label(text);
        l.getStyleClass().addAll(styles);
        l.setWrapText(true);
        return l;
    }

    public static Label h1(String text) {
        return label(text, "h1");
    }

    public static Label h2(String text) {
        return label(text, "h2");
    }

    public static Label h3(String text) {
        return label(text, "h3");
    }

    public static Label muted(String text) {
        return label(text, "muted");
    }

    public static Label value(String text) {
        return label(text, "value");
    }

    public static Label badge(String text, String kind) {
        Label l = new Label(text);
        l.getStyleClass().addAll("badge", "badge-" + kind);
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    public static Label chip(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("chip");
        return l;
    }

    // ------------------------------------------------------------------ containers

    public static VBox card(String title, Node... content) {
        VBox box = new VBox();
        box.getStyleClass().add("card");
        if (title != null) {
            box.getChildren().add(label(title, "card-title"));
        }
        box.getChildren().addAll(content);
        return box;
    }

    /** A card for one SSD system event: number, title and the event signature. */
    public static VBox stepCard(int number, String title, String event, Node... content) {
        StackPane num = new StackPane(new Label(String.valueOf(number)));
        num.getStyleClass().add("step-number");
        VBox heading = new VBox(1, label(title, "card-title"), label(event, "event-caption"));
        HBox head = new HBox(12, num, heading);
        head.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(head);
        box.getStyleClass().add("card");
        box.getChildren().addAll(content);
        return box;
    }

    public static HBox row(double spacing, Node... nodes) {
        HBox h = new HBox(spacing, nodes);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    public static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    /** Two-column form: labels on the left, fields stretch on the right. */
    public static GridPane form() {
        GridPane g = new GridPane();
        g.setHgap(14);
        g.setVgap(10);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setMinWidth(130);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        c2.setFillWidth(true);
        g.getColumnConstraints().addAll(c1, c2);
        return g;
    }

    public static void addRow(GridPane form, String label, Node field) {
        int row = form.getRowCount();
        Label l = label(label, "field-label");
        form.add(l, 0, row);
        form.add(field, 1, row);
        if (field instanceof Region r) {
            r.setMaxWidth(Double.MAX_VALUE);
        }
    }

    /** A label / value pair stacked vertically (used in detail cards). */
    public static VBox info(String label, String value) {
        VBox v = new VBox(2, label(label, "field-label"), value(value == null ? "-" : value));
        v.setMinWidth(110);
        return v;
    }

    public static HBox statCard(String icon, String colour, String value, String label) {
        StackPane ic = new StackPane(Icons.of(icon, 22));
        ic.getStyleClass().addAll("stat-icon", colour);
        VBox text = new VBox(2, label(value, "stat-value"), label(label, "stat-label"));
        HBox card = new HBox(ic, text);
        card.getStyleClass().add("stat-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    // ------------------------------------------------------------------ buttons

    private static Button button(String text, String icon, String style) {
        Button b = new Button(text);
        b.getStyleClass().add(style);
        if (icon != null) {
            b.setGraphic(Icons.of(icon, 16));
        }
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    public static Button primary(String text, String icon) {
        return button(text, icon, "btn-primary");
    }

    public static Button secondary(String text, String icon) {
        return button(text, icon, "btn-secondary");
    }

    public static Button danger(String text, String icon) {
        return button(text, icon, "btn-danger");
    }

    public static Button ghost(String text, String icon) {
        return button(text, icon, "btn-ghost");
    }

    // ------------------------------------------------------------------ tables

    public static <T> TableView<T> table(String emptyText) {
        TableView<T> t = new TableView<>();
        t.setPlaceholder(muted(emptyText));
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        return t;
    }

    public static <T> TableColumn<T, String> col(String title, Function<T, String> value, double width) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new SimpleStringProperty(value.apply(cd.getValue())));
        c.setPrefWidth(width);
        // short columns (numbers, dates, badges) keep their width; long text columns give way
        c.setMinWidth(width <= 110 ? width : 90);
        c.setReorderable(false);
        return c;
    }

    /** A column that shows a coloured badge; kind() returns success / warning / danger / info / neutral. */
    public static <T> TableColumn<T, String> badgeCol(String title, Function<T, String> text,
                                                       Function<T, String> kind, double width) {
        TableColumn<T, String> c = col(title, text, width);
        c.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    setGraphic(badge(item, kind.apply(getTableRow().getItem())));
                    setText(null);
                }
            }
        });
        return c;
    }

    /** A row wrapper with a tick box, for tables where the user picks several rows. */
    public static final class Pick<T> {
        private final T item;
        private final BooleanProperty selected = new SimpleBooleanProperty();

        public Pick(T item) {
            this.item = item;
        }

        public T item() {
            return item;
        }

        public BooleanProperty selectedProperty() {
            return selected;
        }

        public boolean isSelected() {
            return selected.get();
        }
    }

    public static <T> TableColumn<Pick<T>, Boolean> pickCol(Function<T, Boolean> enabled) {
        TableColumn<Pick<T>, Boolean> c = new TableColumn<>("");
        c.setCellValueFactory(cd -> cd.getValue().selectedProperty());
        c.setCellFactory(tc -> new CheckBoxTableCell<>() {
            @Override
            public void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                Pick<T> p = getTableRow() == null ? null : getTableRow().getItem();
                setDisable(p == null || !enabled.apply(p.item()));
            }
        });
        c.setPrefWidth(44);
        c.setMaxWidth(50);
        c.setEditable(true);
        c.setSortable(false);
        return c;
    }

    // ------------------------------------------------------------------ formatting

    public static String money(double v) {
        return String.format("Rs %,.2f", v);
    }

    public static String date(LocalDate d) {
        return d == null ? "-" : DAY.format(d);
    }

    public static String stamp(LocalDateTime t) {
        return t == null ? "-" : STAMP.format(t);
    }

    public static String initials(String name) {
        StringBuilder sb = new StringBuilder();
        for (String part : name.replace("Dr. ", "").replace("Prof. ", "").split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return sb.toString();
    }

    public static StackPane avatar(String name, boolean large) {
        StackPane a = new StackPane(new Label(initials(name)));
        a.getStyleClass().add("avatar");
        if (large) {
            a.getStyleClass().add("avatar-lg");
        }
        return a;
    }

    // ------------------------------------------------------------------ dialogs

    private static Alert alert(Alert.AlertType type, String title, String text) {
        Alert a = new Alert(type, text, ButtonType.OK);
        a.setTitle("BookNest");
        a.setHeaderText(title);
        a.initOwner(Navigator.stage());
        Theme.apply(a.getDialogPane());
        a.getDialogPane().setMinWidth(440);
        return a;
    }

    public static void message(String title, String text) {
        alert(Alert.AlertType.INFORMATION, title, text).showAndWait();
    }

    public static boolean confirm(String title, String text) {
        Alert a = alert(Alert.AlertType.CONFIRMATION, title, text);
        a.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> r = a.showAndWait();
        return r.isPresent() && r.get() == ButtonType.YES;
    }

    /** Asks a two-way question; returns 0 for the first choice, 1 for the second, -1 for cancel. */
    public static int choose(String title, String text, String first, String second) {
        Alert a = alert(Alert.AlertType.CONFIRMATION, title, text);
        ButtonType b1 = new ButtonType(first, ButtonBar.ButtonData.YES);
        ButtonType b2 = new ButtonType(second, ButtonBar.ButtonData.NO);
        a.getButtonTypes().setAll(b1, b2, ButtonType.CANCEL);
        Optional<ButtonType> r = a.showAndWait();
        if (r.isEmpty() || r.get() == ButtonType.CANCEL) return -1;
        return r.get() == b1 ? 0 : 1;
    }

    /** Shows a receipt / document in a monospaced box with a Copy button. */
    public static void showText(String title, String text) {
        TextArea area = new TextArea(text);
        area.setEditable(false);
        area.getStyleClass().add("receipt-area");
        area.setPrefSize(560, 380);
        Button copy = secondary("Copy to clipboard", Icons.RECEIPT);
        copy.setOnAction(e -> {
            ClipboardContent cc = new ClipboardContent();
            cc.putString(text);
            Clipboard.getSystemClipboard().setContent(cc);
            copy.setText("Copied");
        });
        VBox box = new VBox(10, area, copy);
        box.setPadding(new Insets(4));
        Alert a = alert(Alert.AlertType.NONE, title, null);
        a.getDialogPane().setContent(box);
        a.showAndWait();
    }
}
