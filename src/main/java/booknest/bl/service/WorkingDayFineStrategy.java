package booknest.bl.service;

import java.time.DayOfWeek;
import java.time.LocalDate;

/** GoF: Strategy (concrete) - only working days (Monday to Friday) after the due date are charged. */
public class WorkingDayFineStrategy implements FineCalculationStrategy {

    public static final String NAME = "WORKING_DAY";

    @Override
    public int chargeableDays(LocalDate dueDate, LocalDate returnedOn) {
        int days = 0;
        for (LocalDate d = dueDate.plusDays(1); !d.isAfter(returnedOn); d = d.plusDays(1)) {
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                days++;
            }
        }
        return days;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return "Per working day (weekends free)";
    }
}
