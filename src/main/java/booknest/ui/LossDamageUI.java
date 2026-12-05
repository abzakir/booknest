package booknest.ui;

import booknest.bl.controller.LoginController;
import booknest.bl.controller.LossDamageController;
import booknest.bl.domain.Loan;
import booknest.bl.domain.LossDamageReport;
import booknest.bl.domain.LossKind;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.List;

/** UC-8 Report Lost or Damaged Book - report, state condition, accept the charge; the Librarian verifies. */
public class LossDamageUI extends Screen {

    private final LossDamageController controller = new LossDamageController();
    private final boolean librarian = new LoginController().isLibrarian();
    private final String presetAccession;

    private final TextField accessionNo = new TextField();
    private final VBox loanBox = new VBox(10);
    private final RadioButton lost = new RadioButton("Lost");
    private final RadioButton damaged = new RadioButton("Damaged");
    private final TextArea details = new TextArea();
    private final GridPane itemised = Ui.form();
    private final Button stateBtn = Ui.primary("Work out the charge", Icons.CARD);
    private final Button acceptBtn = Ui.danger("Accept the charge", Icons.CHECK);
    private final VBox outcome = new VBox(8);
    private final TableView<LossDamageReport> open = Ui.table("No reports are waiting.");

    public LossDamageUI() {
        this(null);
    }

    public LossDamageUI(String accessionNo) {
        this.presetAccession = accessionNo;
    }

    @Override
    protected String title() {
        return "Report Lost or Damaged Book";
    }

    @Override
    protected String subtitle() {
        return "The copy is taken out of circulation, the loan is closed and a fair charge is added.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-8  ·  Member + Librarian";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"reportCopy(accessionNo)", "stateCondition(kind, damageDetails)", "acceptCharge()", "verifyReport(reportId)"};
    }

    @Override
    protected Node buildContent() {
        accessionNo.setPromptText("ACC-00028");
        InputCheck.live(accessionNo, InputCheck.ACCESSION_NO);
        Button report = Ui.primary("Report copy", Icons.WARNING);
        report.setOnAction(e -> reportCopy());
        accessionNo.setOnAction(e -> reportCopy());
        loanBox.getChildren().setAll(Ui.muted(librarian ? "Enter the accession number of the copy on loan."
                : "Enter the accession number of the book you borrowed (see My Library)."));
        VBox step1 = Ui.stepCard(1, "Which copy?", "reportCopy(accessionNo)", Ui.row(10, accessionNo, report), loanBox);

        ToggleGroup kind = new ToggleGroup();
        lost.setToggleGroup(kind);
        damaged.setToggleGroup(kind);
        lost.setSelected(true);
        details.setPromptText("Describe the damage (torn pages, water damage...)");
        details.setPrefRowCount(3);
        details.setWrapText(true);
        stateBtn.setOnAction(e -> stateCondition());
        stateBtn.setDisable(true);
        VBox step2 = Ui.stepCard(2, "Lost or damaged?", "stateCondition(kind, damageDetails)",
                Ui.row(18, lost, damaged), details, stateBtn, itemised);

        acceptBtn.setOnAction(e -> accept());
        acceptBtn.setDisable(true);
        outcome.getChildren().setAll(Ui.muted("Accepting withdraws the copy, closes the loan and adds the charge."));
        VBox step3 = Ui.stepCard(3, "Accept the charge", "acceptCharge()", acceptBtn, outcome);

        VBox reportPage = new VBox(16, step1, step2, step3);

        if (!librarian) {
            if (presetAccession != null) {
                accessionNo.setText(presetAccession);
            }
            return reportPage;
        }

        open.getColumns().addAll(List.of(
                Ui.col("#", r -> String.valueOf(r.getReportId()), 50),
                Ui.col("Reported", r -> Ui.date(r.getReportedOn()), 100),
                Ui.col("Member", r -> r.getMember().getMembershipNo() + " " + r.getMember().getFullName(), 170),
                Ui.col("Copy", r -> r.getCopy().getAccessionNo(), 85),
                Ui.col("Title", r -> r.getCopy().getTitle().getName(), 200),
                Ui.badgeCol("Kind", r -> r.getKind().name(), r -> r.getKind() == LossKind.LOST ? "danger" : "warning", 90),
                Ui.col("Details", LossDamageReport::getDamageDetails, 180)));
        open.setPrefHeight(320);
        Button verify = Ui.primary("Verify and close case", Icons.CHECK);
        verify.setOnAction(e -> verify());
        VBox verifyPage = new VBox(16, Ui.stepCard(4, "Verify reports", "verifyReport(reportId)",
                Ui.muted("Check each report against the copy and close the case."), open, verify));
        refreshOpen();

        TabPane tabs = new TabPane(new Tab("Report a copy", reportPage), new Tab("Verify reports", verifyPage));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        if (presetAccession != null) {
            accessionNo.setText(presetAccession);
            reportCopy();
        }
        return tabs;
    }

    /** SSD event 1 */
    private void reportCopy() {
        if (!InputCheck.matches(accessionNo, InputCheck.ACCESSION_NO)) {
            banner.warning("Accession number must look like ACC-00001.");
            return;
        }
        run(() -> {
            LossDamageController.LoanInfo li = controller.reportCopy(accessionNo.getText().trim().toUpperCase());
            Loan l = li.loan();
            loanBox.getChildren().setAll(Ui.h3(l.getTitle().getName()), new FlowPane(22, 10,
                    Ui.info("Copy", l.getCopy().getAccessionNo()),
                    Ui.info("Borrower", l.getMember().getFullName()),
                    Ui.info("Issued", Ui.date(l.getIssuedOn())),
                    Ui.info("Due", Ui.date(l.getDueDate())),
                    Ui.info("Days late", String.valueOf(li.daysLate())),
                    Ui.info("Fine so far", Ui.money(li.fineAccrued()))));
            stateBtn.setDisable(false);
            acceptBtn.setDisable(true);
            itemised.getChildren().clear();
            markStep(1);
        });
    }

    /** SSD event 2 */
    private void stateCondition() {
        run(() -> {
            LossDamageController.ChargeQuote q = controller.stateCondition(lost.isSelected() ? LossKind.LOST : LossKind.DAMAGED,
                    details.getText());
            itemised.getChildren().clear();
            Ui.addRow(itemised, "Book price", Ui.value(Ui.money(q.bookPrice())));
            Ui.addRow(itemised, "Processing charge", Ui.value(Ui.money(q.processingFee())));
            Ui.addRow(itemised, "Overdue fine so far", Ui.value(Ui.money(q.overdueFine())));
            Ui.addRow(itemised, "Total", Ui.label(Ui.money(q.total()), "big-number"));
            Ui.addRow(itemised, "If it is found", Ui.muted(q.reversalCondition()));
            acceptBtn.setDisable(false);
            markStep(2);
        });
    }

    /** SSD event 3 */
    private void accept() {
        if (!Ui.confirm("Accept the charge", "The copy will be withdrawn, the loan closed and the charge added. Continue?")) {
            return;
        }
        run(() -> {
            LossDamageController.Outcome o = controller.acceptCharge();
            outcome.getChildren().setAll(
                    Ui.row(8, Ui.badge("Charge added", "danger"), Ui.badge("Copy withdrawn", "warning")),
                    Ui.info("Report number", String.valueOf(o.reportId())),
                    Ui.info("Total charged", Ui.money(o.totalCharged())),
                    Ui.muted("A Librarian will verify the report and close the case."));
            acceptBtn.setDisable(true);
            stateBtn.setDisable(true);
            banner.success("Report filed. The late fine stops from today.");
            markStep(3);
            refreshOpen();
        });
    }

    /** SSD event 4 */
    private void verify() {
        LossDamageReport r = open.getSelectionModel().getSelectedItem();
        if (r == null) {
            banner.warning("Select a report in the list first.");
            return;
        }
        run(() -> {
            boolean closed = controller.verifyReport(r.getReportId());
            banner.success(closed ? "Report " + r.getReportId() + " verified - case closed." : "Report not closed.");
            markStep(4);
            refreshOpen();
        });
    }

    private void refreshOpen() {
        if (librarian) {
            Ui.runSafely(new Banner(), () -> open.setItems(FXCollections.observableArrayList(controller.openReports())));
        }
    }
}
