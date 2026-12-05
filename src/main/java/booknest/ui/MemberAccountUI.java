package booknest.ui;

import booknest.bl.controller.MemberAccountController;
import booknest.bl.domain.AccountChange;
import booknest.bl.domain.Charge;
import booknest.bl.domain.Member;
import booknest.bl.domain.MemberStatus;
import booknest.bl.domain.MembershipCategory;
import booknest.bl.service.AuditTrail;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/** UC-10 Manage Member Accounts - identify, choose the change, give value and reason, confirm. */
public class MemberAccountUI extends Screen {

    private final MemberAccountController controller = new MemberAccountController();

    private final TextField membershipNo = new TextField();
    private final TextField nameSearch = new TextField();
    private final ListView<Member> found = new ListView<>();
    private final VBox record = new VBox(12);
    private final ListView<AuditTrail.Entry> history = new ListView<>();

    private final ComboBox<AccountChange> changeType = new ComboBox<>();
    private final VBox valueBox = new VBox(8);
    private final DatePicker newExpiry = new DatePicker();
    private final ComboBox<MembershipCategory> newCategory = new ComboBox<>();
    private final ComboBox<Charge> chargeToWaive = new ComboBox<>();
    private final TextArea reason = new TextArea();
    private final VBox consequences = new VBox(6);
    private final Button checkBtn = Ui.primary("Check change", Icons.CHECK);
    private final Button confirmBtn = Ui.primary("Confirm change", Icons.EDIT);
    private List<Charge> charges = List.of();

    @Override
    protected String title() {
        return "Manage Member Accounts";
    }

    @Override
    protected String subtitle() {
        return "Suspend, reinstate, extend, change category or waive a charge - always with a reason.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-10  ·  Library Administrator";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"identifyMember(membershipNo)", "stateChange(changeType)", "supplyNewValue(value, reason)", "confirmChange()"};
    }

    @Override
    protected Node buildContent() {
        membershipNo.setPromptText("BN-10019");
        InputCheck.live(membershipNo, InputCheck.MEMBERSHIP_NO);
        Button identify = Ui.primary("Identify member", Icons.USER);
        identify.setOnAction(e -> identify(membershipNo.getText()));
        membershipNo.setOnAction(e -> identify(membershipNo.getText()));
        nameSearch.setPromptText("...or search by name / university ID");
        HBox.setHgrow(nameSearch, Priority.ALWAYS);
        Button findBtn = Ui.secondary("Find", Icons.SEARCH);
        findBtn.setOnAction(e -> run(() -> found.setItems(FXCollections.observableArrayList(controller.findMembers(nameSearch.getText())))));
        nameSearch.setOnAction(e -> findBtn.fire());
        found.setPrefHeight(110);
        found.setPlaceholder(Ui.muted("Search results"));
        found.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Member m, boolean empty) {
                super.updateItem(m, empty);
                setText(empty || m == null ? null : m.getMembershipNo() + "   " + m.getFullName() + "   (" + m.getInstitutionalId() + ")");
            }
        });
        found.getSelectionModel().selectedItemProperty().addListener((o, a, m) -> {
            if (m != null) {
                membershipNo.setText(m.getMembershipNo());
                identify(m.getMembershipNo());
            }
        });
        record.getChildren().setAll(Ui.muted("The member record appears here."));
        history.setPrefHeight(150);
        history.setPlaceholder(Ui.muted("No changes recorded."));
        history.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(AuditTrail.Entry e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    setGraphic(new VBox(2, Ui.label(e.getAction() + "  ·  " + e.getWhen() + "  ·  " + e.getWho(), "h3"),
                            Ui.label(e.getTarget(), "muted", "small")));
                    setText(null);
                }
            }
        });
        VBox step1 = Ui.stepCard(1, "Find the member", "identifyMember(membershipNo)",
                Ui.row(10, membershipNo, identify), Ui.row(10, nameSearch, findBtn), found);

        changeType.setItems(FXCollections.observableArrayList(AccountChange.values()));
        changeType.setPromptText("Choose a change");
        changeType.setMaxWidth(Double.MAX_VALUE);
        Button choose = Ui.secondary("Select change", Icons.CHECK);
        choose.setOnAction(e -> stateChange());
        VBox step2 = Ui.stepCard(2, "What changes?", "stateChange(changeType)", Ui.row(10, changeType, choose));

        reason.setPromptText("Reason (required - it is saved with the change)");
        reason.setPrefRowCount(2);
        reason.setWrapText(true);
        newCategory.setMaxWidth(Double.MAX_VALUE);
        chargeToWaive.setMaxWidth(Double.MAX_VALUE);
        run(() -> newCategory.setItems(FXCollections.observableArrayList(controller.categories())));
        chargeToWaive.setCellFactory(lv -> chargeCell());
        chargeToWaive.setButtonCell(chargeCell());
        checkBtn.setOnAction(e -> supplyValue());
        checkBtn.setDisable(true);
        VBox step3 = Ui.stepCard(3, "New value and reason", "supplyNewValue(value, reason)", valueBox, reason, checkBtn, consequences);

        confirmBtn.setOnAction(e -> confirm());
        confirmBtn.setDisable(true);
        VBox step4 = Ui.stepCard(4, "Apply", "confirmChange()", confirmBtn);

        VBox right = new VBox(16, Ui.card("Member record", record), Ui.card("Change history", history));

        GridPane grid = new GridPane();
        grid.setHgap(18);
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(52);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(48);
        grid.getColumnConstraints().addAll(a, b);
        grid.add(new VBox(16, step1, step2, step3, step4), 0, 0);
        grid.add(right, 1, 0);
        GridPane.setValignment(right, javafx.geometry.VPos.TOP);
        return grid;
    }

    private ListCell<Charge> chargeCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Charge c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? null : "#" + c.getChargeId() + "  " + Ui.money(c.getAmount()) + "  " + c.getChargeType());
            }
        };
    }

    /** SSD event 1 */
    private void identify(String no) {
        if (no == null || !no.trim().toUpperCase().matches(InputCheck.MEMBERSHIP_NO)) {
            InputCheck.mark(membershipNo, false);
            banner.warning("Membership number must look like BN-10001.");
            return;
        }
        run(() -> {
            MemberAccountController.MemberRecord rec = controller.identifyMember(no.trim().toUpperCase());
            showRecord(rec);
            changeType.setValue(null);
            valueBox.getChildren().clear();
            consequences.getChildren().clear();
            checkBtn.setDisable(true);
            confirmBtn.setDisable(true);
            markStep(1);
        });
    }

    private void showRecord(MemberAccountController.MemberRecord rec) {
        Member m = rec.member();
        charges = rec.charges();
        String kind = m.getStatus() == MemberStatus.ACTIVE ? "success" : m.getStatus() == MemberStatus.SUSPENDED ? "danger" : "warning";
        TableView<Charge> ct = Ui.table("No unpaid charges.");
        ct.getColumns().addAll(List.of(
                Ui.col("#", c -> String.valueOf(c.getChargeId()), 50),
                Ui.col("Type", c -> c.getChargeType().name(), 100),
                Ui.col("Raised", c -> Ui.date(c.getRaisedOn()), 100),
                Ui.col("Amount", c -> Ui.money(c.getAmount()), 100)));
        ct.setItems(FXCollections.observableArrayList(charges));
        ct.setPrefHeight(Math.min(200, 50 + 38 * Math.max(1, charges.size())));
        record.getChildren().setAll(
                Ui.row(12, Ui.avatar(m.getFullName(), true), new VBox(2, Ui.h2(m.getFullName()),
                        Ui.muted(m.getMembershipNo() + "  ·  " + m.getInstitutionalId() + "  ·  " + m.getEmail())),
                        Ui.spacer(), Ui.badge(m.getStatus().name().replace('_', ' '), kind)),
                new FlowPane(22, 10,
                        Ui.info("Category", m.getCategory().getName()),
                        Ui.info("Limit", m.getCategory().getBorrowingLimit() + " books"),
                        Ui.info("Member until", Ui.date(m.getExpiryDate())),
                        Ui.info("Deposit", m.isDepositPaid() ? "paid" : "PENDING"),
                        Ui.info("On loan", String.valueOf(m.activeLoanCount())),
                        Ui.info("Reservations", String.valueOf(m.getReservations().size())),
                        Ui.info("Unpaid", Ui.money(m.outstandingTotal()))),
                Ui.label("Unpaid charges", "field-label"), ct);
        history.setItems(FXCollections.observableArrayList(rec.changeHistory()));
    }

    /** SSD event 2 */
    private void stateChange() {
        run(() -> {
            AccountChange c = changeType.getValue();
            controller.stateChange(c);
            valueBox.getChildren().clear();
            switch (c) {
                case EXTEND_MEMBERSHIP -> {
                    newExpiry.setValue(java.time.LocalDate.now().plusYears(1));
                    valueBox.getChildren().addAll(Ui.label("New expiry date", "field-label"), newExpiry);
                }
                case CHANGE_CATEGORY -> valueBox.getChildren().addAll(Ui.label("New category", "field-label"), newCategory);
                case WAIVE_CHARGE -> {
                    chargeToWaive.setItems(FXCollections.observableArrayList(charges));
                    valueBox.getChildren().addAll(Ui.label("Charge to waive", "field-label"), chargeToWaive);
                }
                default -> valueBox.getChildren().add(Ui.muted("No new value is needed - give the reason."));
            }
            consequences.getChildren().clear();
            checkBtn.setDisable(false);
            confirmBtn.setDisable(true);
            markStep(2);
        });
    }

    /** SSD event 3 */
    private void supplyValue() {
        if (!InputCheck.required(reason)) {
            banner.warning("A reason is required - no change can be saved without one.");
            return;
        }
        Object value = switch (changeType.getValue()) {
            case EXTEND_MEMBERSHIP -> newExpiry.getValue();
            case CHANGE_CATEGORY -> newCategory.getValue() == null ? null : newCategory.getValue().getCategoryId();
            case WAIVE_CHARGE -> chargeToWaive.getValue() == null ? null : chargeToWaive.getValue().getChargeId();
            default -> null;
        };
        run(() -> {
            MemberAccountController.Consequences c = controller.supplyNewValue(value, reason.getText());
            consequences.getChildren().setAll(Ui.label("What will happen", "field-label"));
            for (String line : c.consequences()) {
                consequences.getChildren().add(Ui.row(8, Icons.of(Icons.INFO, 16), Ui.label(line, "label")));
            }
            consequences.getChildren().add(Ui.muted("Affected: " + c.loans().size() + " loan(s), "
                    + c.reservations().size() + " reservation(s)."));
            confirmBtn.setDisable(false);
            markStep(3);
        });
    }

    /** SSD event 4 */
    private void confirm() {
        run(() -> {
            MemberAccountController.ChangeResult r = controller.confirmChange();
            showRecord(controller.identifyMember(r.member().getMembershipNo()));
            if (r.notified()) {
                banner.success("Change saved: " + r.summary() + ". The member was notified.");
            } else {                                                           // extension 1c
                banner.warning("Change saved: " + r.summary() + ". The notification service did not answer - "
                        + "tell the member at the counter.");
            }
            confirmBtn.setDisable(true);
            checkBtn.setDisable(true);
            reason.clear();
            consequences.getChildren().clear();
            valueBox.getChildren().clear();
            markStep(4);
        });
    }
}
