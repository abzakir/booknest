package booknest.ui;

import booknest.bl.controller.RegisterMemberController;
import booknest.bl.domain.ApplicantDetails;
import booknest.bl.domain.Member;
import booknest.bl.domain.MemberStatus;
import booknest.bl.domain.MembershipCategory;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/** UC-1 Register Member - one button per SSD system event, all calls go to RegisterMemberController. */
public class RegisterMemberUI extends Screen {

    private final RegisterMemberController controller = new RegisterMemberController();

    private final TextField fullName = new TextField();
    private final TextField institutionalId = new TextField();
    private final TextField email = new TextField();
    private final PasswordField password = new PasswordField();
    private final ComboBox<MembershipCategory> category = new ComboBox<>();
    private final TextField deposit = new TextField();
    private final Button checkBtn = Ui.primary("Check details", Icons.CHECK);
    private final Button depositBtn = Ui.primary("Record deposit & register", Icons.PEOPLE);
    private final VBox detailsCard;
    private final VBox depositCard;
    private final FlowPane terms = new FlowPane(24, 10);
    private final VBox result = new VBox(10);

    public RegisterMemberUI() {
        detailsCard = Ui.stepCard(2, "Applicant details and category", "enterApplicantDetails(details, categoryId)");
        depositCard = Ui.stepCard(3, "Security deposit", "recordSecurityDeposit(amount)");
    }

    @Override
    protected String title() {
        return "Register Member";
    }

    @Override
    protected String subtitle() {
        return "Add a new borrower with a unique membership number.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-1  ·  Librarian";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"startMemberRegistration()", "enterApplicantDetails(details, categoryId)", "recordSecurityDeposit(amount)"};
    }

    @Override
    protected Node buildContent() {
        Button start = Ui.primary("Start registration", Icons.PLUS);
        start.setOnAction(e -> start());
        VBox startCard = Ui.stepCard(1, "Start a new registration", "startMemberRegistration()",
                Ui.muted("Clears the form and loads the membership categories with their limits."), start);

        fullName.setPromptText("e.g. Fatima Noor");
        institutionalId.setPromptText("e.g. 25I-0624 (from the university ID card)");
        email.setPromptText("name@booknest.edu.pk");
        password.setPromptText("At least 6 characters");
        category.setPromptText("Choose a category");
        category.setMaxWidth(Double.MAX_VALUE);
        InputCheck.live(email, InputCheck.EMAIL);
        GridPane form = Ui.form();
        Ui.addRow(form, "Full name", fullName);
        Ui.addRow(form, "University ID", institutionalId);
        Ui.addRow(form, "Email", email);
        Ui.addRow(form, "Initial password", password);
        Ui.addRow(form, "Category", category);
        checkBtn.setOnAction(e -> enterDetails());
        detailsCard.getChildren().addAll(form, checkBtn, terms);

        deposit.setPromptText("Amount in rupees");
        InputCheck.live(deposit, InputCheck.AMOUNT);
        depositBtn.setOnAction(e -> recordDeposit());
        depositCard.getChildren().addAll(
                Ui.muted("Enter 0 if the applicant cannot pay today - the account is saved as DEPOSIT PENDING and "
                        + "cannot borrow until the deposit is paid (extension 1c)."),
                Ui.row(10, Ui.label("Deposit (Rs)", "field-label"), deposit), depositBtn);

        result.getChildren().setAll(Ui.muted("The new member record appears here after registration."));
        VBox resultCard = Ui.card("Member record", result);

        setEnabled(detailsCard, false);
        setEnabled(depositCard, false);

        GridPane grid = new GridPane();
        grid.setHgap(18);
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(58);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(42);
        grid.getColumnConstraints().addAll(left, right);
        VBox steps = new VBox(16, startCard, detailsCard, depositCard);
        grid.add(steps, 0, 0);
        grid.add(resultCard, 1, 0);
        GridPane.setValignment(resultCard, javafx.geometry.VPos.TOP);
        return grid;
    }

    private void setEnabled(VBox card, boolean on) {
        card.setDisable(!on);
        card.getStyleClass().remove("disabled-step");
        if (!on) {
            card.getStyleClass().add("disabled-step");
        }
    }

    /** SSD event 1 */
    private void start() {
        run(() -> {
            category.setItems(FXCollections.observableArrayList(controller.startMemberRegistration()));
            fullName.clear();
            institutionalId.clear();
            email.clear();
            password.clear();
            deposit.clear();
            terms.getChildren().clear();
            category.getSelectionModel().clearSelection();
            setEnabled(detailsCard, true);
            setEnabled(depositCard, false);
            markStep(1);
            fullName.requestFocus();
        });
    }

    /** SSD event 2 */
    private void enterDetails() {
        boolean ok = InputCheck.required(fullName) & InputCheck.required(institutionalId)
                & InputCheck.matches(email, InputCheck.EMAIL) & InputCheck.required(password);
        InputCheck.mark(category, category.getValue() != null);
        if (category.getValue() == null) {
            ok = false;
        }
        if (!ok) {
            banner.warning("Some required details are missing or wrong (marked in red).");
            return;
        }
        run(() -> {
            ApplicantDetails details = new ApplicantDetails(fullName.getText(), institutionalId.getText(),
                    email.getText(), password.getText());
            RegisterMemberController.Terms t = controller.enterApplicantDetails(details, category.getValue().getCategoryId());
            terms.getChildren().setAll(
                    Ui.info("Borrowing limit", t.borrowingLimit() + " books"),
                    Ui.info("Loan period", t.loanPeriodDays() + " days"),
                    Ui.info("Membership expires", Ui.date(t.expiryDate())),
                    Ui.info("Deposit required", Ui.money(t.depositRequired())));
            deposit.setText(String.format("%.2f", t.depositRequired()));
            setEnabled(depositCard, true);
            markStep(2);
            banner.success("Details are valid and this person is not a member yet. Record the deposit to finish.");
        });
    }

    /** SSD event 3 */
    private void recordDeposit() {
        double amount = InputCheck.amount(deposit);
        if (Double.isNaN(amount)) {
            banner.warning("Deposit must be a number with at most two decimals (0 if not paid today).");
            return;
        }
        run(() -> {
            Member m = controller.recordSecurityDeposit(amount);
            boolean pending = m.getStatus() == MemberStatus.DEPOSIT_PENDING;
            result.getChildren().setAll(
                    Ui.muted("Membership number"),
                    Ui.label(m.getMembershipNo(), "big-number"),
                    Ui.row(12, Ui.avatar(m.getFullName(), true), new VBox(2, Ui.h2(m.getFullName()),
                            Ui.muted(m.getInstitutionalId() + "  ·  " + m.getEmail()))),
                    Ui.row(10, Ui.badge(m.getStatus().name().replace('_', ' '), pending ? "warning" : "success"),
                            Ui.badge(m.getCategory().getName(), "info")),
                    Ui.info("Member until", Ui.date(m.getExpiryDate())),
                    Ui.info("Registered by", m.getRegisteredBy() == null ? "-" : m.getRegisteredBy().getName()),
                    Ui.muted("Tell the applicant this membership number. Initial password: as entered."));
            setEnabled(detailsCard, false);
            setEnabled(depositCard, false);
            markStep(3);
            if (pending) {
                banner.warning("Member " + m.getMembershipNo() + " saved with the deposit PENDING - borrowing stays "
                        + "blocked until the Administrator confirms the deposit.");
            } else {
                banner.success("Member " + m.getMembershipNo() + " registered. They can borrow today.");
            }
        });
    }
}
