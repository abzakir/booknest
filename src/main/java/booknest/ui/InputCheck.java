package booknest.ui;

import javafx.scene.control.Control;
import javafx.scene.control.TextInputControl;

/**
 * UI-side validation for instant feedback (red border + message). The business layer
 * validates the same values again, so these checks can never be the only line of defence.
 */
public final class InputCheck {

    public static final String MEMBERSHIP_NO = "BN-\\d{5}";
    public static final String ACCESSION_NO = "ACC-\\d{5}";
    public static final String EMAIL = "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}";
    public static final String AMOUNT = "\\d{1,9}(\\.\\d{1,2})?";
    public static final String WHOLE = "\\d{1,6}";

    private InputCheck() {
    }

    /** Marks the field red when the text does not match; returns true when it is valid. */
    public static boolean matches(TextInputControl field, String regex) {
        String text = field.getText() == null ? "" : field.getText().trim().toUpperCase();
        if (regex.equals(EMAIL) || regex.equals(AMOUNT) || regex.equals(WHOLE)) {
            text = field.getText() == null ? "" : field.getText().trim();
        }
        boolean ok = text.matches(regex);
        mark(field, ok);
        return ok;
    }

    public static boolean required(TextInputControl field) {
        boolean ok = field.getText() != null && !field.getText().isBlank();
        mark(field, ok);
        return ok;
    }

    public static void mark(Control field, boolean ok) {
        field.getStyleClass().remove("input-error");
        if (!ok) {
            field.getStyleClass().add("input-error");
        }
    }

    /** Live check while typing: the border turns red as soon as the text stops matching. */
    public static void live(TextInputControl field, String regex) {
        field.textProperty().addListener((obs, old, now) -> {
            if (now == null || now.isEmpty()) {
                mark(field, true);
            } else {
                matches(field, regex);
            }
        });
    }

    /** Parses a money amount; returns NaN (and marks the field) when it is not a number with 2 decimals. */
    public static double amount(TextInputControl field) {
        String t = field.getText() == null ? "" : field.getText().trim().replace(",", "");
        if (!t.matches(AMOUNT)) {
            mark(field, false);
            return Double.NaN;
        }
        mark(field, true);
        return Double.parseDouble(t);
    }

    /** Parses a whole number; returns -1 (and marks the field) when it is not one. */
    public static int whole(TextInputControl field) {
        String t = field.getText() == null ? "" : field.getText().trim();
        if (!t.matches(WHOLE)) {
            mark(field, false);
            return -1;
        }
        mark(field, true);
        return Integer.parseInt(t);
    }
}
