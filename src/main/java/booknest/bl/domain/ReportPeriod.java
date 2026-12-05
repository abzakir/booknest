package booknest.bl.domain;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** The "period" passed to ReportGenerator.generate(type, period, filters) (SD-12). */
public final class ReportPeriod {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final LocalDate from;
    private final LocalDate to;

    public ReportPeriod(LocalDate from, LocalDate to) {
        this.from = Objects.requireNonNull(from, "Start date is required");
        this.to = Objects.requireNonNull(to, "End date is required");
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("The end date cannot be before the start date");
        }
    }

    public boolean contains(LocalDate date) {
        return date != null && !date.isBefore(from) && !date.isAfter(to);
    }

    /** UC-12 extension 1a: the part of the period that has data. */
    public ReportPeriod startingFrom(LocalDate earliest) {
        return earliest != null && earliest.isAfter(from) ? new ReportPeriod(earliest, to) : this;
    }

    public LocalDate getFrom() {
        return from;
    }

    public LocalDate getTo() {
        return to;
    }

    @Override
    public String toString() {
        return FMT.format(from) + " - " + FMT.format(to);
    }
}
