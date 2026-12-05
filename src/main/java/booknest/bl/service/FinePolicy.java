package booknest.bl.service;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Loan;
import booknest.bl.domain.LossKind;

import java.time.LocalDate;
import java.util.List;

/**
 * Computes fines and replacement charges - nothing else (GRASP: High Cohesion).
 * GoF: Strategy - the context: the overdue rule is delegated to a FineCalculationStrategy
 * that the Administrator can switch at run time (stored in APP_SETTING).
 * The same loan and the same rules always give the same fine (UC-5 special requirement).
 */
public class FinePolicy {

    private FineCalculationStrategy strategy;
    private final LibrarySettings settings;
    private final double fixedDailyRate;
    private final double fixedProcessingFee;

    public FinePolicy(LibrarySettings settings) {
        this.settings = settings;
        this.fixedDailyRate = LibrarySettings.DEFAULT_DAILY_FINE;
        this.fixedProcessingFee = LibrarySettings.DEFAULT_PROCESSING_FEE;
        this.strategy = strategyFor(settings.fineStrategy());
    }

    /** For unit tests: fixed rates and a given strategy, no database. */
    public FinePolicy(FineCalculationStrategy strategy, double dailyRate, double processingFee) {
        this.settings = null;
        this.strategy = strategy;
        this.fixedDailyRate = dailyRate;
        this.fixedProcessingFee = processingFee;
    }

    /** The strategies the Administrator can choose from. */
    public static List<FineCalculationStrategy> availableStrategies() {
        return List.of(new PerDayFineStrategy(), new WorkingDayFineStrategy());
    }

    public static FineCalculationStrategy strategyFor(String name) {
        return WorkingDayFineStrategy.NAME.equals(name) ? new WorkingDayFineStrategy() : new PerDayFineStrategy();
    }

    /** Class diagram: + overdueFineFor(loan, today) : Double. SD-05 1.5 */
    public double overdueFineFor(Loan loan, LocalDate today) {
        LocalDate end = loan.getReturnedOn() != null ? loan.getReturnedOn() : today;
        if (!end.isAfter(loan.getDueDate())) {
            return 0;
        }
        return strategy.calculate(loan.getDueDate(), end, dailyRate());
    }

    /**
     * Class diagram: + replacementChargeFor(copy, kind) : Double. SD-08 2.2.
     * The book price plus the processing charge (UC-8 step 4). The overdue fine is raised separately.
     */
    public double replacementChargeFor(BookCopy copy, LossKind kind) {
        return Math.round((bookPriceFor(copy) + processingFee()) * 100) / 100.0;
    }

    public double bookPriceFor(BookCopy copy) {
        return copy.getTitle().getReplacementCost();
    }

    public double processingFee() {
        return settings != null ? settings.processingFee() : fixedProcessingFee;
    }

    public double dailyRate() {
        return settings != null ? settings.dailyFine() : fixedDailyRate;
    }

    public FineCalculationStrategy getStrategy() {
        return strategy;
    }

    /** The Administrator switches the rule (GoF Strategy swap at run time). */
    public void setStrategy(FineCalculationStrategy strategy) {
        this.strategy = strategy;
    }
}
