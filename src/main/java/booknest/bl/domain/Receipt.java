package booknest.bl.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The loanReceipt / returnReceipt / paymentReceipt returned by the SSDs.
 * Each controller collects Lines while the use case runs and the receipt formats itself
 * (Information Expert: the receipt knows its lines, totals and earliest date).
 */
public class Receipt {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    /** One row of a receipt. */
    public static final class Line {
        private final String reference;
        private final String title;
        private final String detail;
        private final LocalDate date;
        private final double amount;

        public Line(String reference, String title, String detail, LocalDate date, double amount) {
            this.reference = reference;
            this.title = title;
            this.detail = detail;
            this.date = date;
            this.amount = amount;
        }

        public String getReference() {
            return reference;
        }

        public String getTitle() {
            return title;
        }

        public String getDetail() {
            return detail;
        }

        public LocalDate getDate() {
            return date;
        }

        public double getAmount() {
            return amount;
        }
    }

    private final String heading;
    private final String party;
    private final String servedBy;
    private final LocalDateTime createdOn = LocalDateTime.now();
    private final List<Line> lines = new ArrayList<>();
    private final List<String> footer = new ArrayList<>();

    public Receipt(String heading, String party, String servedBy) {
        this.heading = heading;
        this.party = party;
        this.servedBy = servedBy;
    }

    public void addLine(Line line) {
        lines.add(line);
    }

    public void addFooter(String text) {
        footer.add(text);
    }

    public int count() {
        return lines.size();
    }

    public double totalAmount() {
        double total = 0;
        for (Line l : lines) {
            total += l.getAmount();
        }
        return Math.round(total * 100) / 100.0;
    }

    /** Earliest date on the receipt (the earliest due date for a loan receipt). */
    public LocalDate earliestDate() {
        LocalDate earliest = null;
        for (Line l : lines) {
            if (l.getDate() != null && (earliest == null || l.getDate().isBefore(earliest))) {
                earliest = l.getDate();
            }
        }
        return earliest;
    }

    public List<Line> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public String getHeading() {
        return heading;
    }

    /** Printable text of the receipt. */
    public String format() {
        String rule = "-".repeat(64);
        StringBuilder sb = new StringBuilder();
        sb.append("BOOKNEST LIBRARY").append('\n');
        sb.append(heading.toUpperCase()).append('\n');
        sb.append(rule).append('\n');
        sb.append("Date      : ").append(STAMP.format(createdOn)).append('\n');
        if (party != null) sb.append("Member    : ").append(party).append('\n');
        if (servedBy != null) sb.append("Served by : ").append(servedBy).append('\n');
        sb.append(rule).append('\n');
        for (Line l : lines) {
            sb.append(String.format("%-11s %-30s%n", l.getReference(), cut(l.getTitle(), 30)));
            StringBuilder second = new StringBuilder("            ");
            if (l.getDetail() != null && !l.getDetail().isEmpty()) second.append(l.getDetail()).append("  ");
            if (l.getDate() != null) second.append(DAY.format(l.getDate())).append("  ");
            if (l.getAmount() != 0) second.append(String.format("Rs %.2f", l.getAmount()));
            sb.append(second.toString().stripTrailing()).append('\n');
        }
        sb.append(rule).append('\n');
        sb.append("Items     : ").append(lines.size()).append('\n');
        if (totalAmount() != 0) {
            sb.append(String.format("Total     : Rs %.2f%n", totalAmount()));
        }
        for (String f : footer) {
            sb.append(f).append('\n');
        }
        return sb.toString();
    }

    private static String cut(String s, int n) {
        if (s == null) return "";
        return s.length() <= n ? s : s.substring(0, n - 1) + ".";
    }
}
