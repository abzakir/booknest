package booknest.ui;

import booknest.bl.controller.RenewLoanController;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/** UC-6 Renew Loan - list the member's loans, tick some, renew them. */
public class RenewLoanUI extends Screen {

    private final RenewLoanController controller = new RenewLoanController();
    private final TableView<Ui.Pick<RenewLoanController.LoanRow>> loans = Ui.table("Press \"Show my loans\".");
    private final ListView<RenewLoanController.RenewalResult> results = new ListView<>();

    @Override
    protected String title() {
        return "Renew Loans";
    }

    @Override
    protected String subtitle() {
        return "Keep a book longer. Late books, reserved books and loans with no renewals left cannot be renewed.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-6  ·  Member";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"requestCurrentLoans()", "selectLoansToRenew(loanIds)"};
    }

    @Override
    protected Node buildContent() {
        Button show = Ui.primary("Show my loans", Icons.BOOKS);
        show.setOnAction(e -> requestLoans());
        loans.setEditable(true);
        loans.getColumns().addAll(List.of(
                Ui.pickCol(RenewLoanController.LoanRow::renewableToday),
                Ui.col("Title", p -> p.item().loan().getTitle().getName(), 230),
                Ui.col("Copy", p -> p.item().loan().getCopy().getAccessionNo(), 85),
                Ui.col("Due date", p -> Ui.date(p.item().loan().getDueDate()), 100),
                Ui.col("Renewals", p -> p.item().loan().getRenewalCount() + " used, " + p.item().renewalsLeft() + " left", 120),
                Ui.badgeCol("Renewable today", p -> p.item().renewableToday() ? "Yes" : "No",
                        p -> p.item().renewableToday() ? "success" : "danger", 110),
                Ui.col("Why not", p -> p.item().reason() == null ? "" : p.item().reason(), 260)));
        loans.setPrefHeight(300);
        VBox step1 = Ui.stepCard(1, "Your current loans", "requestCurrentLoans()", show, loans);

        Button renew = Ui.primary("Renew selected", Icons.RENEW);
        renew.setOnAction(e -> renew());
        results.setPrefHeight(200);
        results.setPlaceholder(Ui.muted("The new due date (or the reason) for each loan appears here."));
        results.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(RenewLoanController.RenewalResult r, boolean empty) {
                super.updateItem(r, empty);
                if (empty || r == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                StackPane ic = new StackPane(Icons.of(r.renewed() ? Icons.CHECK : Icons.CROSS, 18));
                ic.getStyleClass().addAll("stat-icon", r.renewed() ? "green" : "red");
                ic.setStyle("-fx-min-width: 32; -fx-min-height: 32; -fx-max-width: 32; -fx-max-height: 32;");
                VBox text = new VBox(2, Ui.h3(r.loan().getTitle().getName()),
                        r.renewed() ? Ui.label("Renewed - new due date " + Ui.date(r.newDueDate()), "label")
                                : Ui.label("Not renewed: " + r.reason(), "muted"));
                setGraphic(new HBox(12, ic, text));
                setText(null);
            }
        });
        VBox step2 = Ui.stepCard(2, "Renew the ticked loans", "selectLoansToRenew(loanIds)", renew, results);
        return new VBox(16, step1, step2);
    }

    /** SSD event 1 */
    private void requestLoans() {
        run(() -> {
            List<Ui.Pick<RenewLoanController.LoanRow>> rows = new ArrayList<>();
            for (RenewLoanController.LoanRow r : controller.requestCurrentLoans()) {
                rows.add(new Ui.Pick<>(r));
            }
            loans.setItems(FXCollections.observableArrayList(rows));
            if (rows.isEmpty()) {
                banner.info("You have no books on loan.");
            }
            markStep(1);
        });
    }

    /** SSD event 2 */
    private void renew() {
        List<Integer> ids = new ArrayList<>();
        for (Ui.Pick<RenewLoanController.LoanRow> p : loans.getItems()) {
            if (p.isSelected()) {
                ids.add(p.item().loan().getLoanId());
            }
        }
        run(() -> {
            List<RenewLoanController.RenewalResult> res = controller.selectLoansToRenew(ids);
            results.setItems(FXCollections.observableArrayList(res));
            long ok = res.stream().filter(RenewLoanController.RenewalResult::renewed).count();
            if (ok == res.size()) {
                banner.success(ok + " loan(s) renewed.");
            } else {
                banner.warning(ok + " of " + res.size() + " loan(s) renewed - the reasons are listed below.");
            }
            markStep(2);
            requestLoansQuietly();
        });
    }

    private void requestLoansQuietly() {
        Ui.runSafely(new Banner(), () -> {
            List<Ui.Pick<RenewLoanController.LoanRow>> rows = new ArrayList<>();
            for (RenewLoanController.LoanRow r : controller.requestCurrentLoans()) {
                rows.add(new Ui.Pick<>(r));
            }
            loans.setItems(FXCollections.observableArrayList(rows));
        });
    }
}
