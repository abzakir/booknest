package booknest.bl.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** GoF: Strategy (concrete) - every calendar day after the due date is charged. */
public class PerDayFineStrategy implements FineCalculationStrategy {

    public static final String NAME = "PER_DAY";

    @Override
    public int chargeableDays(LocalDate dueDate, LocalDate returnedOn) {
        return (int) Math.max(0, ChronoUnit.DAYS.between(dueDate, returnedOn));
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return "Per calendar day";
    }
}
