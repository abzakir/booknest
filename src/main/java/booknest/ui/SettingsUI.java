package booknest.ui;

import booknest.bl.controller.SettingsController;
import booknest.bl.service.FineCalculationStrategy;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * Fine rule and library settings (Administrator). Switching the fine rule swaps the
 * FineCalculationStrategy inside FinePolicy at run time (GoF Strategy); switching the channel
 * makes NotifierFactory pick EmailNotifier or SmsNotifier (GoF Factory + Adapter).
 */
public class SettingsUI extends Screen {

    private final SettingsController controller = new SettingsController();

    private final ToggleGroup strategy = new ToggleGroup();
    private final ToggleGroup channel = new ToggleGroup();
    private final TextField dailyFine = new TextField();
    private final TextField fineLimit = new TextField();
    private final TextField processingFee = new TextField();
    private final TextField budget = new TextField();
    private final FlowPane preview = new FlowPane(24, 10);

    @Override
    protected String title() {
        return "Fine Rule & Settings";
    }

    @Override
    protected String subtitle() {
        return "Rules the Administrator controls. They are saved in the APP_SETTING table.";
    }

    @Override
    protected String useCaseTag() {
        return "Administrator";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[0];
    }

    @Override
    protected Node buildContent() {
        SettingsController.Settings s = controller.current();
        VBox strategies = new VBox(10);
        for (FineCalculationStrategy f : controller.strategies()) {
            RadioButton rb = new RadioButton(f.getDescription() + "   (" + f.getName() + ")");
            rb.setUserData(f.getName());
            rb.setToggleGroup(strategy);
            rb.setSelected(f.getName().equals(s.fineStrategy()));
            strategies.getChildren().add(rb);
        }
        LocalDate due = LocalDate.now().with(TemporalAdjusters.previous(DayOfWeek.FRIDAY)).minusWeeks(1);
        LocalDate returned = LocalDate.now();
        for (FineCalculationStrategy f : controller.strategies()) {
            preview.getChildren().add(Ui.info(f.getDescription(), Ui.money(controller.previewFine(f.getName(), due, returned))));
        }
        VBox stratCard = Ui.card("Overdue fine rule (GoF Strategy)", strategies,
                Ui.muted("Example - a book due on " + Ui.date(due) + " and returned today would be fined:"), preview);

        RadioButton email = new RadioButton("Email");
        email.setUserData("EMAIL");
        RadioButton sms = new RadioButton("SMS");
        sms.setUserData("SMS");
        email.setToggleGroup(channel);
        sms.setToggleGroup(channel);
        (s.notifyChannel().equals("SMS") ? sms : email).setSelected(true);
        VBox chanCard = Ui.card("Notification channel", Ui.row(20, email, sms),
                Ui.muted("Messages are simulated: they are stored in the NOTIFICATION table and shown to the member."));

        dailyFine.setText(String.format("%.2f", s.dailyFine()));
        fineLimit.setText(String.format("%.2f", s.fineLimit()));
        processingFee.setText(String.format("%.2f", s.processingFee()));
        budget.setText(String.format("%.2f", s.budget()));
        for (TextField f : new TextField[]{dailyFine, fineLimit, processingFee, budget}) {
            InputCheck.live(f, InputCheck.AMOUNT);
        }
        GridPane form = Ui.form();
        Ui.addRow(form, "Fine per day (Rs)", dailyFine);
        Ui.addRow(form, "Blocking fine limit (Rs)", fineLimit);
        Ui.addRow(form, "Processing charge (Rs)", processingFee);
        Ui.addRow(form, "Acquisition budget (Rs)", budget);
        VBox limits = Ui.card("Amounts", form);

        Button save = Ui.primary("Save settings", Icons.CHECK);
        save.setOnAction(e -> save());
        return new VBox(16, stratCard, chanCard, limits, save);
    }

    private void save() {
        double d = InputCheck.amount(dailyFine);
        double l = InputCheck.amount(fineLimit);
        double p = InputCheck.amount(processingFee);
        double b = InputCheck.amount(budget);
        if (Double.isNaN(d) || Double.isNaN(l) || Double.isNaN(p) || Double.isNaN(b)) {
            banner.warning("Every amount must be a number with at most two decimals.");
            return;
        }
        run(() -> {
            controller.save((String) strategy.getSelectedToggle().getUserData(), d, l, p,
                    (String) channel.getSelectedToggle().getUserData(), b);
            banner.success("Settings saved. New fines use the " + controller.current().fineStrategy()
                    + " rule; notifications go by " + controller.current().notifyChannel() + ".");
        });
    }
}
