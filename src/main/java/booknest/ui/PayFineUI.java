package booknest.ui;

import booknest.bl.controller.LoginController;
import booknest.bl.controller.PayFineController;
import booknest.bl.domain.Charge;
import booknest.bl.domain.ChargeType;
import booknest.bl.domain.PaymentDetails;
import booknest.bl.domain.PaymentMethod;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/** UC-7 Pay Fine - charges, selection with amount, payment through the gateway (or cash at the counter). */
public class PayFineUI extends Screen {

    private final PayFineController controller = new PayFineController();
    private final boolean librarian = new LoginController().isLibrarian();

    private final TextField membershipNo = new TextField();
    private final TableView<Ui.Pick<Charge>> charges = Ui.table("Press \"Show charges\".");
    private final Label total = Ui.label("", "big-number");
    private final TextField amount = new TextField();
    private final ComboBox<PaymentMethod> method = new ComboBox<>();
    private final TextField account = new TextField();
    private final TextField expiry = new TextField();
    private final PasswordField cvv = new PasswordField();
    private final GridPane payForm = Ui.form();
    private final Label hint = Ui.muted("");
    private final Button payBtn = Ui.primary("Pay now", Icons.CARD);
    private final VBox result = new VBox(10);

    @Override
    protected String title() {
        return librarian ? "Pay Fine at the Counter" : "Pay Fines";
    }

    @Override
    protected String subtitle() {
        return librarian ? "Record a member's payment - cash at the counter skips the payment gateway (extension 1a)."
                : "Clear your charges by card, mobile wallet or bank transfer. Card details are never stored.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-7  ·  " + (librarian ? "Librarian (cash)" : "Member");
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"requestOutstandingCharges()", "selectCharges(chargeIds, amount)", "providePayment(paymentDetails)"};
    }

    @Override
    protected Node buildContent() {
        Button show = Ui.primary("Show charges", Icons.RECEIPT);
        show.setOnAction(e -> requestCharges());
        VBox step1;
        if (librarian) {
            membershipNo.setPromptText("BN-10013");
            InputCheck.live(membershipNo, InputCheck.MEMBERSHIP_NO);
            membershipNo.setOnAction(e -> requestCharges());
            step1 = Ui.stepCard(1, "Charges on the account", "requestOutstandingCharges()",
                    Ui.row(10, Ui.label("Member", "field-label"), membershipNo, show), charges);
        } else {
            step1 = Ui.stepCard(1, "Charges on your account", "requestOutstandingCharges()", show, charges);
        }
        charges.setEditable(true);
        charges.getColumns().addAll(List.of(
                Ui.pickCol(c -> true),
                Ui.col("Raised", p -> Ui.date(p.item().getRaisedOn()), 100),
                Ui.badgeCol("Type", p -> p.item().getChargeType() == ChargeType.OVERDUE ? "Overdue fine" : "Replacement",
                        p -> p.item().getChargeType() == ChargeType.OVERDUE ? "warning" : "danger", 110),
                Ui.col("Reason", p -> p.item().getReason(), 380),
                Ui.col("Amount", p -> Ui.money(p.item().getAmount()), 100)));
        charges.setPrefHeight(240);
        step1.getChildren().add(Ui.row(10, Ui.muted("Total outstanding"), total));

        amount.setPromptText("0.00");
        InputCheck.live(amount, InputCheck.AMOUNT);
        Button fill = Ui.ghost("Use total of ticked charges", Icons.PLUS);
        fill.setOnAction(e -> amount.setText(String.format("%.2f", controller.totalOf(pickedIds()))));
        Button select = Ui.primary("Confirm selection", Icons.CHECK);
        select.setOnAction(e -> selectCharges());
        VBox step2 = Ui.stepCard(2, "Tick the charges and confirm the amount", "selectCharges(chargeIds, amount)",
                Ui.row(10, Ui.label("Amount (Rs)", "field-label"), amount, fill), select);

        List<PaymentMethod> methods = new ArrayList<>(List.of(PaymentMethod.CARD, PaymentMethod.WALLET, PaymentMethod.BANK));
        if (librarian) {
            methods.add(0, PaymentMethod.CASH);
        }
        method.setItems(FXCollections.observableArrayList(methods));
        method.valueProperty().addListener((o, a, b) -> layoutPayForm());
        method.setValue(methods.get(0));
        payBtn.setOnAction(e -> pay());
        payBtn.setDisable(true);
        result.getChildren().setAll(Ui.muted("The receipt and your new balance appear here."));
        VBox step3 = Ui.stepCard(3, "Payment", "providePayment(paymentDetails)", payForm, hint, payBtn);

        GridPane grid = new GridPane();
        grid.setHgap(18);
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(64);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(36);
        grid.getColumnConstraints().addAll(a, b);
        VBox right = Ui.card("Result", result);
        grid.add(new VBox(16, step1, step2, step3), 0, 0);
        grid.add(right, 1, 0);
        GridPane.setValignment(right, javafx.geometry.VPos.TOP);
        return grid;
    }

    private void layoutPayForm() {
        payForm.getChildren().clear();
        Ui.addRow(payForm, "Method", method);
        PaymentMethod m = method.getValue();
        account.clear();
        expiry.clear();
        cvv.clear();
        if (m == PaymentMethod.CARD) {
            account.setPromptText("4111 1111 1111 1111");
            expiry.setPromptText("MM/YY");
            cvv.setPromptText("CVV");
            Ui.addRow(payForm, "Card number", account);
            Ui.addRow(payForm, "Expiry", expiry);
            Ui.addRow(payForm, "CVV", cvv);
            hint.setText("Test cards: 4111 1111 1111 1111 is approved, 4000 0000 0000 0002 is refused (ext 1b), "
                    + "4000 0000 0009 0003 gets no reply (ext 1c).");
        } else if (m == PaymentMethod.WALLET) {
            account.setPromptText("03001234567");
            Ui.addRow(payForm, "Wallet number", account);
            hint.setText("Simulated JazzCash / Easypaisa wallet: a number ending in 0002 is refused.");
        } else if (m == PaymentMethod.BANK) {
            account.setPromptText("Transfer reference, e.g. IBFT77881234");
            Ui.addRow(payForm, "Bank reference", account);
            hint.setText("Enter the reference of your bank transfer.");
        } else {
            hint.setText("Cash received at the counter - the payment gateway is skipped (extension 1a).");
        }
    }

    private List<Integer> pickedIds() {
        List<Integer> ids = new ArrayList<>();
        for (Ui.Pick<Charge> p : charges.getItems()) {
            if (p.isSelected()) {
                ids.add(p.item().getChargeId());
            }
        }
        return ids;
    }

    /** SSD event 1 */
    private void requestCharges() {
        if (librarian && !InputCheck.matches(membershipNo, InputCheck.MEMBERSHIP_NO)) {
            banner.warning("Enter the member's number, e.g. BN-10013.");
            return;
        }
        run(() -> {
            if (librarian) {
                controller.selectMember(membershipNo.getText().trim().toUpperCase());
            }
            PayFineController.Statement st = controller.requestOutstandingCharges();
            List<Ui.Pick<Charge>> rows = new ArrayList<>();
            for (Charge c : st.charges()) {
                Ui.Pick<Charge> p = new Ui.Pick<>(c);
                p.selectedProperty().set(true);
                rows.add(p);
            }
            charges.setItems(FXCollections.observableArrayList(rows));
            total.setText(Ui.money(st.totalOutstanding()));
            amount.setText(String.format("%.2f", st.totalOutstanding()));
            payBtn.setDisable(true);
            if (rows.isEmpty()) {
                banner.success(st.member().getFullName() + " has no unpaid charges.");
            }
            markStep(1);
        });
    }

    /** SSD event 2 */
    private void selectCharges() {
        double value = InputCheck.amount(amount);
        if (Double.isNaN(value)) {
            banner.warning("Amount must be a positive number with at most two decimals.");
            return;
        }
        run(() -> {
            double confirmed = controller.selectCharges(pickedIds(), value);
            payBtn.setDisable(false);
            payBtn.setText("Pay " + Ui.money(confirmed));
            banner.info("Amount confirmed: " + Ui.money(confirmed) + ". Enter the payment details.");
            markStep(2);
        });
    }

    /** SSD event 3 */
    private void pay() {
        PaymentMethod m = method.getValue();
        if (m != PaymentMethod.CASH && !InputCheck.required(account)) {
            banner.warning("Enter the payment details.");
            return;
        }
        run(() -> {
            PayFineController.PaymentResult r = controller.providePayment(
                    new PaymentDetails(m, account.getText(), expiry.getText(), cvv.getText()));
            cvv.clear();
            if (r.pending()) {                                                     // extension 1c
                banner.warning(r.borrowingStatus());
                result.getChildren().setAll(Ui.badge("PENDING", "warning"),
                        Ui.info("Request reference", r.payment().getAuthorisationRef()),
                        Ui.info("Balance (unchanged)", Ui.money(r.newBalance())));
                return;
            }
            payBtn.setDisable(true);
            result.getChildren().setAll(Ui.badge("APPROVED", "success"),
                    Ui.info("Reference", r.payment().getAuthorisationRef()),
                    Ui.info("Paid", Ui.money(r.payment().getAmount())),
                    Ui.info("New balance", Ui.money(r.newBalance())),
                    Ui.label(r.borrowingStatus(), r.borrowingStatus().startsWith("Borrowing is allowed") ? "h3" : "muted"));
            Button receipt = Ui.secondary("Show receipt", Icons.RECEIPT);
            receipt.setOnAction(e -> Ui.showText("Payment receipt", r.receipt()));
            result.getChildren().add(receipt);
            banner.success("Payment recorded. Reference " + r.payment().getAuthorisationRef() + ".");
            markStep(3);
            refreshCharges();
        });
    }

    private void refreshCharges() {
        Ui.runSafely(new Banner(), () -> {
            PayFineController.Statement st = controller.requestOutstandingCharges();
            List<Ui.Pick<Charge>> rows = new ArrayList<>();
            for (Charge c : st.charges()) {
                rows.add(new Ui.Pick<>(c));
            }
            charges.setItems(FXCollections.observableArrayList(rows));
            total.setText(Ui.money(st.totalOutstanding()));
        });
    }
}
