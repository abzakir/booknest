package booknest.bl.controller;

import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.FineCalculationStrategy;
import booknest.bl.service.FinePolicy;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.LibrarySettings;
import booknest.bl.service.Session;
import booknest.bl.service.TransactionScope;
import booknest.bl.service.Validator;

import java.time.LocalDate;
import java.util.List;

/**
 * Lets the Administrator switch the fine rule (GoF Strategy) and the notification channel
 * (GoF Factory + Adapter), and change the limits stored in APP_SETTING.
 */
public class SettingsController {

    public record Settings(String fineStrategy, double dailyFine, double fineLimit, double processingFee,
                           String notifyChannel, double budget) {
    }

    private final LibraryContext ctx;

    public SettingsController() {
        this.ctx = LibraryContext.get();
    }

    public Settings current() {
        LibrarySettings s = ctx.settings();
        return new Settings(ctx.finePolicy().getStrategy().getName(), s.dailyFine(), s.fineLimit(), s.processingFee(),
                s.notifyChannel(), s.acquisitionBudget());
    }

    public List<FineCalculationStrategy> strategies() {
        return FinePolicy.availableStrategies();
    }

    public void save(String strategy, double dailyFine, double fineLimit, double processingFee, String channel,
                     double budget) throws ValidationException, BusinessRuleException {
        if (!Session.isAdministrator()) {
            throw new BusinessRuleException("Only the Library Administrator can change the settings.");
        }
        Validator.amount("Daily fine", dailyFine);
        Validator.amount("Fine limit", fineLimit);
        Validator.nonNegativeAmount("Processing fee", processingFee);
        Validator.amount("Acquisition budget", budget);
        if (!"EMAIL".equals(channel) && !"SMS".equals(channel)) {
            throw new ValidationException("Choose EMAIL or SMS for notifications.");
        }
        FineCalculationStrategy chosen = FinePolicy.strategyFor(strategy);
        try (TransactionScope tx = TransactionScope.begin()) {
            LibrarySettings s = ctx.settings();
            s.set(LibrarySettings.FINE_STRATEGY, chosen.getName());
            s.set(LibrarySettings.DAILY_FINE, String.valueOf(dailyFine));
            s.set(LibrarySettings.FINE_LIMIT, String.valueOf(fineLimit));
            s.set(LibrarySettings.PROCESSING_FEE, String.valueOf(processingFee));
            s.set(LibrarySettings.NOTIFY_CHANNEL, channel);
            s.set(LibrarySettings.ACQUISITION_BUDGET, String.valueOf(budget));
            ctx.audit().record(Session.getStaff(), "SETTINGS_CHANGED",
                    "fine=" + chosen.getName() + " " + dailyFine + "/day, limit=" + fineLimit + ", notify=" + channel);
            tx.commit();
        }
        ctx.finePolicy().setStrategy(chosen);       // GoF Strategy: swapped at run time
        ctx.switchNotifier(channel);                // GoF Factory picks the new Notifier
    }

    /** Shows how the two strategies differ for the same late return (demo of the Strategy pattern). */
    public double previewFine(String strategy, LocalDate due, LocalDate returned) {
        return FinePolicy.strategyFor(strategy).calculate(due, returned, ctx.finePolicy().dailyRate());
    }
}
