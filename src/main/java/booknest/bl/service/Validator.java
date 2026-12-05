package booknest.bl.service;

import booknest.bl.exception.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Business-layer validation of every value a user types. The UI checks the same things
 * for instant feedback, but these checks run again here so they cannot be bypassed.
 */
public final class Validator {

    public static final Pattern MEMBERSHIP_NO = Pattern.compile("BN-\\d{5}");
    public static final Pattern ACCESSION_NO = Pattern.compile("ACC-\\d{5}");
    public static final Pattern STAFF_ID = Pattern.compile("(LIB|ADM)-\\d{2}");
    public static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    public static final Pattern INSTITUTIONAL_ID = Pattern.compile("[A-Z0-9][A-Z0-9-]{3,19}");
    public static final Pattern SHELF = Pattern.compile("[A-Z0-9][A-Z0-9-]{1,19}");
    public static final Pattern COURSE_CODE = Pattern.compile("([A-Z]{2,4}-?\\d{3,4})?");

    private Validator() {
    }

    public static String required(String field, String value) throws ValidationException {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required.");
        }
        return value.trim();
    }

    /** UC-1 extension 1b: name every missing detail at once. */
    public static void noneMissing(List<String> missing) throws ValidationException {
        if (!missing.isEmpty()) {
            throw new ValidationException("Missing details: " + String.join(", ", missing) + ".");
        }
    }

    public static String membershipNo(String value) throws ValidationException {
        String v = required("Membership number", value).toUpperCase();
        if (!MEMBERSHIP_NO.matcher(v).matches()) {
            throw new ValidationException("Membership number must look like BN-10001.");
        }
        return v;
    }

    public static String accessionNo(String value) throws ValidationException {
        String v = required("Accession number", value).toUpperCase();
        if (!ACCESSION_NO.matcher(v).matches()) {
            throw new ValidationException("Accession number must look like ACC-00001.");
        }
        return v;
    }

    public static String email(String value) throws ValidationException {
        String v = required("Email", value);
        if (!EMAIL.matcher(v).matches()) {
            throw new ValidationException("\"" + v + "\" is not a valid email address.");
        }
        return v.toLowerCase();
    }

    public static String institutionalId(String value) throws ValidationException {
        String v = required("University ID", value).toUpperCase();
        if (!INSTITUTIONAL_ID.matcher(v).matches()) {
            throw new ValidationException("University ID must be 4-20 letters, digits or dashes (e.g. 25I-0624).");
        }
        return v;
    }

    public static String password(String value) throws ValidationException {
        String v = required("Password", value);
        if (v.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        return v;
    }

    public static String shelf(String value) throws ValidationException {
        String v = required("Shelf location", value).toUpperCase();
        if (!SHELF.matcher(v).matches()) {
            throw new ValidationException("Shelf location must look like CS-A1 (letters, digits, dashes).");
        }
        return v;
    }

    public static String courseCode(String value) throws ValidationException {
        String v = value == null ? "" : value.trim().toUpperCase();
        if (!COURSE_CODE.matcher(v).matches()) {
            throw new ValidationException("Course code must look like CS-3004 (or be left empty).");
        }
        return v;
    }

    /** ISBN-10 or ISBN-13 with a correct check digit. Dashes and spaces are ignored. */
    public static String isbn(String value) throws ValidationException {
        String v = required("ISBN", value).replace("-", "").replace(" ", "").toUpperCase();
        if (v.length() == 10 && isValidIsbn10(v)) {
            return v;
        }
        if (v.length() == 13 && isValidIsbn13(v)) {
            return v;
        }
        throw new ValidationException("\"" + value.trim() + "\" is not a valid ISBN-10 or ISBN-13 (check digit is wrong).");
    }

    public static boolean isValidIsbn10(String v) {
        if (!v.matches("\\d{9}[\\dX]")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            int digit = v.charAt(i) == 'X' ? 10 : v.charAt(i) - '0';
            sum += digit * (10 - i);
        }
        return sum % 11 == 0;
    }

    public static boolean isValidIsbn13(String v) {
        if (!v.matches("\\d{13}")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = v.charAt(i) - '0';
            sum += i % 2 == 0 ? digit : digit * 3;
        }
        int check = (10 - sum % 10) % 10;
        return check == v.charAt(12) - '0';
    }

    /** A positive amount with at most two decimal places. */
    public static double amount(String field, double value) throws ValidationException {
        if (Double.isNaN(value) || value <= 0) {
            throw new ValidationException(field + " must be greater than zero.");
        }
        if (BigDecimal.valueOf(value).stripTrailingZeros().scale() > 2) {
            throw new ValidationException(field + " can have at most two decimal places.");
        }
        if (value > 10_000_000) {
            throw new ValidationException(field + " is too large.");
        }
        return value;
    }

    /** Zero is allowed (e.g. a deposit not paid today, UC-1 extension 1c). */
    public static double nonNegativeAmount(String field, double value) throws ValidationException {
        if (value == 0) {
            return 0;
        }
        return amount(field, value);
    }

    public static int quantity(String field, int value) throws ValidationException {
        if (value < 1) {
            throw new ValidationException(field + " must be at least 1.");
        }
        if (value > 500) {
            throw new ValidationException(field + " cannot be more than 500.");
        }
        return value;
    }

    public static int year(int value) throws ValidationException {
        int max = LocalDate.now().getYear() + 1;
        if (value < 1450 || value > max) {
            throw new ValidationException("Publication year must be between 1450 and " + max + ".");
        }
        return value;
    }

    /** A sensible reporting period: both dates given, in order, not in the future. */
    public static void period(LocalDate from, LocalDate to) throws ValidationException {
        if (from == null || to == null) {
            throw new ValidationException("Both the start and the end date are required.");
        }
        if (to.isBefore(from)) {
            throw new ValidationException("The end date cannot be before the start date.");
        }
        if (from.isAfter(LocalDate.now())) {
            throw new ValidationException("The period cannot start in the future.");
        }
        if (from.isBefore(LocalDate.now().minusYears(10))) {
            throw new ValidationException("The period cannot start more than 10 years ago.");
        }
    }

    /** A date that must be in the future (e.g. a new membership expiry). */
    public static LocalDate futureDate(String field, LocalDate value) throws ValidationException {
        if (value == null) {
            throw new ValidationException(field + " is required.");
        }
        if (!value.isAfter(LocalDate.now())) {
            throw new ValidationException(field + " must be in the future.");
        }
        if (value.isAfter(LocalDate.now().plusYears(5))) {
            throw new ValidationException(field + " cannot be more than 5 years ahead.");
        }
        return value;
    }

    /** UC-7: checks the payment details for the chosen method (card numbers use the Luhn check). */
    public static void paymentDetails(booknest.bl.domain.PaymentDetails d) throws ValidationException {
        if (d == null || d.getMethod() == null) {
            throw new ValidationException("Choose a payment method.");
        }
        String acc = d.getAccountNumber();
        switch (d.getMethod()) {
            case CASH:
                return;
            case CARD:
                if (!acc.matches("\\d{13,19}") || !luhn(acc)) {
                    throw new ValidationException("The card number is not valid.");
                }
                if (!d.getExpiry().matches("(0[1-9]|1[0-2])/\\d{2}")) {
                    throw new ValidationException("Expiry must be in MM/YY format.");
                }
                int month = Integer.parseInt(d.getExpiry().substring(0, 2));
                int year = 2000 + Integer.parseInt(d.getExpiry().substring(3));
                LocalDate endOfMonth = LocalDate.of(year, month, 1).plusMonths(1).minusDays(1);
                if (endOfMonth.isBefore(LocalDate.now())) {
                    throw new ValidationException("The card has expired.");
                }
                if (!d.getSecurityCode().matches("\\d{3,4}")) {
                    throw new ValidationException("CVV must be 3 or 4 digits.");
                }
                return;
            case WALLET:
                if (!acc.matches("03\\d{9}")) {
                    throw new ValidationException("Wallet number must be an 11-digit mobile number starting with 03.");
                }
                return;
            case BANK:
            default:
                if (!acc.matches("[A-Za-z0-9]{6,20}")) {
                    throw new ValidationException("Bank transfer reference must be 6-20 letters or digits.");
                }
        }
    }

    public static boolean luhn(String digits) {
        int sum = 0;
        boolean dbl = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int n = digits.charAt(i) - '0';
            if (dbl) {
                n *= 2;
                if (n > 9) n -= 9;
            }
            sum += n;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }

    public static String reason(String value) throws ValidationException {
        String v = required("Reason", value);
        if (v.length() < 5) {
            throw new ValidationException("Please give a clear reason (at least 5 characters).");
        }
        return v.length() > 150 ? v.substring(0, 150) : v;
    }
}
