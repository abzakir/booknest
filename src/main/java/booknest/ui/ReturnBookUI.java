package booknest.ui;

import booknest.bl.controller.ReturnBookController;
import booknest.bl.domain.BookCopy;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/** UC-5 Return Book - copies in a loop, then the totals and the receipt. */
public class ReturnBookUI extends Screen {

    private final ReturnBookController controller = new ReturnBookController();

    private final TextField accessionNo = new TextField();
    private final ComboBox<String> condition = new ComboBox<>();
    private final TableView<ReturnBookController.ReturnedCopy> returned = Ui.table("Returned copies appear here.");
    private final VBox destination = new VBox(8);
    private final FlowPane totals = new FlowPane(24, 10);
    private final Button receiptBtn = Ui.secondary("Return receipt", Icons.RECEIPT);

    @Override
    protected String title() {
        return "Return Book";
    }

    @Override
    protected String subtitle() {
        return "Record returns. Late fines are worked out by the fine policy; reserved copies are kept for the next member.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-5  ·  Librarian";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"enterCopyId(accessionNo)  ↻", "endReturn()", "requestReturnReceipt()"};
    }

    @Override
    protected Node buildContent() {
        accessionNo.setPromptText("ACC-00014");
        InputCheck.live(accessionNo, InputCheck.ACCESSION_NO);
        condition.setItems(FXCollections.observableArrayList(BookCopy.CONDITION_GOOD, BookCopy.CONDITION_FAIR,
                BookCopy.CONDITION_DAMAGED));
        condition.setValue(BookCopy.CONDITION_GOOD);
        Button ret = Ui.primary("Return copy", Icons.RETURN);
        ret.setOnAction(e -> enterCopy());
        accessionNo.setOnAction(e -> enterCopy());

        returned.getColumns().addAll(List.of(
                Ui.col("Copy", ReturnBookController.ReturnedCopy::accessionNo, 85),
                Ui.col("Title", ReturnBookController.ReturnedCopy::title, 190),
                Ui.col("Borrower", ReturnBookController.ReturnedCopy::borrower, 170),
                Ui.badgeCol("Returned", r -> r.returnedOnTime() ? "On time" : r.daysLate() + " days late",
                        r -> r.returnedOnTime() ? "success" : "danger", 100),
                Ui.col("Fine", r -> r.fine() == 0 ? "-" : Ui.money(r.fine()), 90),
                Ui.col("Where it goes", ReturnBookController.ReturnedCopy::destination, 230)));
        returned.setPrefHeight(280);
        VBox step1 = Ui.stepCard(1, "Scan or type each returned copy", "enterCopyId(accessionNo)",
                Ui.row(10, accessionNo, Ui.label("Condition", "field-label"), condition, ret), returned);

        Button end = Ui.secondary("End return", Icons.CHECK);
        end.setOnAction(e -> endReturn());
        receiptBtn.setDisable(true);
        receiptBtn.setOnAction(e -> run(() -> {
            Ui.showText("Return receipt", controller.requestReturnReceipt());
            markStep(3);
        }));
        VBox step2 = Ui.stepCard(2, "Finish", "endReturn()  ·  requestReturnReceipt()", Ui.row(10, end, receiptBtn), totals);

        destination.getChildren().setAll(Ui.muted("After each return the system says where the copy has to go."));
        VBox right = Ui.card("Where does this copy go?", destination);

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(16);
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(50);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(50);
        grid.getColumnConstraints().addAll(a, b);
        grid.add(step1, 0, 0, 2, 1);
        grid.add(step2, 0, 1);
        grid.add(right, 1, 1);
        step2.setMaxHeight(Double.MAX_VALUE);
        right.setMaxHeight(Double.MAX_VALUE);
        return grid;
    }

    /** SSD event 1 (loop) */
    private void enterCopy() {
        if (!InputCheck.matches(accessionNo, InputCheck.ACCESSION_NO)) {
            banner.warning("Accession number must look like ACC-00001.");
            return;
        }
        String acc = accessionNo.getText().trim().toUpperCase();
        if (BookCopy.CONDITION_DAMAGED.equals(condition.getValue())) {            // extension 1b
            int choice = Ui.choose("Damaged copy",
                    "A damaged copy can be reported under \"Report Lost or Damaged Book\", which closes the loan and "
                            + "charges the member. Or it can simply be returned and taken off the shelf list.",
                    "Report damage", "Return only");
            if (choice == -1) {
                return;
            }
            if (choice == 0) {
                shell.open(new LossDamageUI(acc), LibrarianDashboard.LOSS);
                return;
            }
        }
        run(() -> {
            ReturnBookController.ReturnedCopy rc = controller.enterCopyId(acc, condition.getValue());
            returned.getItems().add(rc);
            showDestination(rc);
            if (!rc.returnedOnTime()) {                                            // extension 1a
                banner.warning("Returned " + rc.daysLate() + " day(s) late - a fine of " + Ui.money(rc.fine())
                        + " was added to the member's account. It can be paid now through Pay Fine.");
            } else {
                banner.success("\"" + rc.title() + "\" returned on time.");
            }
            accessionNo.clear();
            condition.setValue(BookCopy.CONDITION_GOOD);
            accessionNo.requestFocus();
            markStep(0);
        });
    }

    private void showDestination(ReturnBookController.ReturnedCopy rc) {
        boolean hold = rc.destination().startsWith("Hold");
        boolean damaged = rc.destination().startsWith("Damaged");
        StackPane icon = new StackPane(Icons.of(hold ? Icons.BOOKMARK : damaged ? Icons.WARNING : Icons.BOOKS, 26));
        icon.getStyleClass().addAll("stat-icon", hold ? "amber" : damaged ? "red" : "green");
        HBox line = Ui.row(14, icon, new VBox(2, Ui.h3(rc.title()), Ui.muted(rc.accessionNo())));
        destination.getChildren().setAll(line, Ui.label(rc.destination(), "h2"),
                Ui.muted(hold ? "Reserved: keep it at the counter. The member was notified (extension 1c)."
                        : damaged ? "The copy is off the shelf list." : "Put it back on its shelf."));
    }

    /** SSD event 2 */
    private void endReturn() {
        ReturnBookController.Summary s = controller.endReturn();
        totals.getChildren().setAll(
                Ui.info("Copies returned", String.valueOf(s.copiesReturned())),
                Ui.info("Total fine raised", Ui.money(s.totalFine())));
        receiptBtn.setDisable(s.copiesReturned() == 0);
        markStep(2);
    }
}
