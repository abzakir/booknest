package booknest.ui;

import booknest.bl.controller.IssueBookController;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.MemberStatus;
import booknest.bl.domain.Receipt;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.ReservationStatus;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** UC-4 Issue Book - member, then copies in a loop, then end and receipt. */
public class IssueBookUI extends Screen {

    private final IssueBookController controller = new IssueBookController();

    private final TextField membershipNo = new TextField();
    private final TextField accessionNo = new TextField();
    private final VBox memberCard = new VBox(12);
    private final TableView<Loan> current = Ui.table("No books on loan.");
    private final TableView<Loan> issued = Ui.table("Copies issued now appear here.");
    private final Button issueBtn = Ui.primary("Issue copy", Icons.ISSUE);
    private final Button endBtn = Ui.secondary("End issue", Icons.CHECK);
    private final Button receiptBtn = Ui.secondary("Loan receipt", Icons.RECEIPT);
    private final FlowPane summary = new FlowPane(24, 10);

    @Override
    protected String title() {
        return "Issue Book";
    }

    @Override
    protected String subtitle() {
        return "Lend copies to a member. Every rule is checked and a refusal always says why.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-4  ·  Librarian";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"enterMembershipId(membershipNo)", "enterCopyId(accessionNo)  ↻", "endIssue()", "requestLoanReceipt()"};
    }

    @Override
    protected Node buildContent() {
        membershipNo.setPromptText("BN-10002");
        InputCheck.live(membershipNo, InputCheck.MEMBERSHIP_NO);
        Button find = Ui.primary("Find member", Icons.USER);
        find.setOnAction(e -> enterMember());
        membershipNo.setOnAction(e -> enterMember());
        memberCard.getChildren().setAll(Ui.muted("Member details, remaining limit and unpaid fines appear here."));
        VBox step1 = Ui.stepCard(1, "Member at the counter", "enterMembershipId(membershipNo)",
                Ui.row(10, membershipNo, find), memberCard);

        accessionNo.setPromptText("ACC-00004");
        InputCheck.live(accessionNo, InputCheck.ACCESSION_NO);
        issueBtn.setOnAction(e -> enterCopy());
        accessionNo.setOnAction(e -> enterCopy());
        issued.getColumns().addAll(List.of(
                Ui.col("Copy", l -> l.getCopy().getAccessionNo(), 90),
                Ui.col("Title", l -> l.getTitle().getName(), 240),
                Ui.badgeCol("Due date", l -> Ui.date(l.getDueDate()), l -> "info", 110)));
        issued.setPrefHeight(200);
        VBox step2 = Ui.stepCard(2, "Scan or type each copy", "enterCopyId(accessionNo)",
                Ui.row(10, accessionNo, issueBtn), issued);

        endBtn.setOnAction(e -> endIssue());
        receiptBtn.setOnAction(e -> receipt());
        VBox step3 = Ui.stepCard(3, "Finish and give the receipt", "endIssue()  ·  requestLoanReceipt()",
                Ui.row(10, endBtn, receiptBtn), summary);

        current.getColumns().addAll(List.of(
                Ui.col("Copy", l -> l.getCopy().getAccessionNo(), 90),
                Ui.col("Title", l -> l.getTitle().getName(), 200),
                Ui.badgeCol("Due", l -> Ui.date(l.getDueDate()),
                        l -> l.isOverdue(java.time.LocalDate.now()) ? "danger" : "neutral", 100)));
        current.setPrefHeight(300);
        VBox right = Ui.card("Books already on loan", current);

        setStage(false);
        GridPane grid = new GridPane();
        grid.setHgap(18);
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(60);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(40);
        grid.getColumnConstraints().addAll(a, b);
        grid.add(new VBox(16, step1, step2, step3), 0, 0);
        grid.add(right, 1, 0);
        GridPane.setValignment(right, javafx.geometry.VPos.TOP);
        return grid;
    }

    private void setStage(boolean memberFound) {
        accessionNo.setDisable(!memberFound);
        issueBtn.setDisable(!memberFound);
        endBtn.setDisable(!memberFound);
        receiptBtn.setDisable(true);
    }

    /** SSD event 1 */
    private void enterMember() {
        if (!InputCheck.matches(membershipNo, InputCheck.MEMBERSHIP_NO)) {
            banner.warning("Membership number must look like BN-10001.");
            return;
        }
        run(() -> {
            Member m = controller.enterMembershipId(membershipNo.getText().trim().toUpperCase());
            issued.getItems().clear();
            summary.getChildren().clear();
            current.setItems(FXCollections.observableArrayList(m.getLoans()));
            String kind = m.getStatus() == MemberStatus.ACTIVE ? "success" : m.getStatus() == MemberStatus.SUSPENDED ? "danger" : "warning";
            HBox head = Ui.row(12, Ui.avatar(m.getFullName(), true),
                    new VBox(2, Ui.h2(m.getFullName()), Ui.muted(m.getMembershipNo() + "  ·  " + m.getCategory())),
                    Ui.spacer(), Ui.badge(m.getStatus().name().replace('_', ' '), kind));
            StringBuilder held = new StringBuilder();
            for (Reservation r : m.getReservations()) {
                if (r.getStatus() == ReservationStatus.READY && r.getHeldCopy() != null) {
                    held.append(r.getHeldCopy().getAccessionNo()).append(" (").append(r.getTitle().getName()).append(")  ");
                }
            }
            FlowPane facts = new FlowPane(24, 10,
                    Ui.info("On loan", m.activeLoanCount() + " of " + m.getCategory().getBorrowingLimit()),
                    Ui.info("Remaining limit", String.valueOf(m.remainingLimit())),
                    Ui.info("Unpaid fine", Ui.money(m.outstandingTotal())),
                    Ui.info("Held for this member", held.length() == 0 ? "none" : held.toString().trim()));
            memberCard.getChildren().setAll(head, facts);
            String block = controller.getBlockReason();
            if (block != null) {                                       // extension 1a
                Banner b = new Banner();
                b.error("No issue allowed: " + block);
                memberCard.getChildren().add(b);
                setStage(false);
                endBtn.setDisable(true);
            } else {
                setStage(true);
                markStep(1);
                accessionNo.requestFocus();
            }
        });
    }

    /** SSD event 2 (loop) */
    private void enterCopy() {
        if (!InputCheck.matches(accessionNo, InputCheck.ACCESSION_NO)) {
            banner.warning("Accession number must look like ACC-00001.");
            return;
        }
        run(() -> {
            Loan l = controller.enterCopyId(accessionNo.getText().trim().toUpperCase());
            issued.getItems().add(l);
            banner.success("Issued \"" + l.getTitle().getName() + "\" - due back on " + Ui.date(l.getDueDate()) + ".");
            accessionNo.clear();
            accessionNo.requestFocus();
            markStep(1);
        });
    }

    /** SSD event 3 */
    private void endIssue() {
        run(() -> {
            Receipt r = controller.endIssue();
            summary.getChildren().setAll(
                    Ui.info("Copies issued", String.valueOf(r.count())),
                    Ui.info("Earliest due date", Ui.date(r.earliestDate())));
            receiptBtn.setDisable(r.count() == 0);
            accessionNo.setDisable(true);
            issueBtn.setDisable(true);
            markStep(3);
            banner.success(r.count() + " book(s) issued to the member.");
        });
    }

    /** SSD event 4 */
    private void receipt() {
        run(() -> Ui.showText("Loan receipt", controller.requestLoanReceipt()));
    }
}
