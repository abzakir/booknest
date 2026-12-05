package booknest.bl.service;

import java.time.LocalDate;

/**
 * GoF: Strategy - how an overdue fine is calculated.
 * GRASP: Protected Variations - the fine rule may change ("per day or per working day",
 * UC-5 technology variation) without touching FinePolicy or any controller.
 */
public interface FineCalculationStrategy {

    /** Number of days that are charged between the due date and the return date. */
    int chargeableDays(LocalDate dueDate, LocalDate returnedOn);

    /** Fine in rupees for those days at the given daily rate. */
    default double calculate(LocalDate dueDate, LocalDate returnedOn, double dailyRate) {
        return Math.round(chargeableDays(dueDate, returnedOn) * dailyRate * 100) / 100.0;
    }

    /** Key stored in APP_SETTING.FINE_STRATEGY. */
    String getName();

    /** Text shown to the Administrator. */
    String getDescription();
}
