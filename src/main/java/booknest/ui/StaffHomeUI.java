package booknest.ui;

import booknest.bl.controller.DashboardController;
import booknest.bl.controller.LoginController;
import booknest.bl.controller.ReserveBookController;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.ReservationStatus;
import booknest.bl.service.AuditTrail;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Home page of the Librarian and the Administrator: figures, holds, overdue loans, activity. */
public class StaffHomeUI extends Screen {

    private final boolean admin;
    private final DashboardController dashboard = new DashboardController();
    private final LoginController login = new LoginController();
    private final TableView<Reservation> holds = Ui.table("No reservations are waiting.");
    private final TableView<Loan> overdue = Ui.table("No loans are overdue.");
    private final ListView<AuditTrail.Entry> activity = new ListView<>();
    private final HBox stats = new HBox(14);

    public StaffHomeUI(boolean admin) {
        this.admin = admin;
    }

    @Override
    protected String title() {
        return "Dashboard";
    }

    @Override
    protected String subtitle() {
        return "Today's picture of the library at a glance.";
    }

    @Override
    protected String useCaseTag() {
        return "";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[0];
    }

    @Override
    protected Node buildContent() {
        int hour = LocalTime.now().getHour();
        String greet = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        VBox hero = new VBox(6, Ui.label(greet + ", " + login.displayName().replace("Dr. ", "").split(" ")[0], "h1"),
                Ui.label(login.duty() + "  ·  Fine rule: " + dashboard.fineRuleText(), "muted"));
        HBox heroRow = new HBox(hero, Ui.spacer(), quickActions());
        heroRow.getStyleClass().add("hero");

        holds.getColumns().addAll(List.of(
                Ui.col("Member", r -> r.getMember().getFullName(), 150),
                Ui.col("Title", r -> r.getTitle().getName(), 220),
                Ui.badgeCol("Status", r -> r.getStatus() == ReservationStatus.READY ? "READY" : "Queue #" + r.getQueuePosition(),
                        r -> r.getStatus() == ReservationStatus.READY ? (r.isHoldExpired(LocalDate.now()) ? "danger" : "success") : "neutral", 100),
                Ui.col("Hold until", r -> r.getHoldExpiryDate() == null ? "-" : Ui.date(r.getHoldExpiryDate()), 110)));
        holds.setPrefHeight(260);

        overdue.getColumns().addAll(List.of(
                Ui.col("Member", l -> l.getMember().getFullName(), 140),
                Ui.col("Title", l -> l.getTitle().getName(), 180),
                Ui.col("Due", l -> Ui.date(l.getDueDate()), 100),
                Ui.badgeCol("Late", l -> l.daysLate(LocalDate.now()) + " days", l -> "danger", 80)));
        overdue.setPrefHeight(260);

        activity.setPrefHeight(230);
        activity.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(AuditTrail.Entry e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    VBox v = new VBox(2, Ui.label(e.getAction().replace('_', ' ') + "  ·  " + e.getTarget(), "h3"),
                            Ui.label(e.getWhen() + "  by " + e.getWho(), "muted", "small"));
                    setGraphic(v);
                    setText(null);
                }
            }
        });

        Button lapse = Ui.secondary("Lapse expired holds", Icons.CLOCK);
        lapse.setOnAction(e -> run(() -> {
            List<Reservation> lapsed = new ReserveBookController().processExpiredHolds();
            refresh();
            if (lapsed.isEmpty()) {
                banner.info("No hold has expired. Nothing to do.");
            } else {
                banner.success(lapsed.size() + " hold(s) lapsed (UC-3 extension 1c). Each copy went to the next member "
                        + "in the queue, or back to the shelf.");
            }
        }));
        HBox holdHead = Ui.row(10, Ui.label("Reservations and holds", "card-title"), Ui.spacer());
        if (!admin) {
            holdHead.getChildren().add(lapse);
        }
        VBox holdCard = Ui.card(null, holdHead, holds);
        VBox overdueCard = Ui.card("Overdue loans", overdue);

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        grid.add(holdCard, 0, 0);
        grid.add(overdueCard, 1, 0);
        GridPane.setHgrow(holdCard, Priority.ALWAYS);
        GridPane.setHgrow(overdueCard, Priority.ALWAYS);
        holdCard.setMaxWidth(Double.MAX_VALUE);
        overdueCard.setMaxWidth(Double.MAX_VALUE);
        javafx.scene.layout.ColumnConstraints half = new javafx.scene.layout.ColumnConstraints();
        half.setPercentWidth(50);
        grid.getColumnConstraints().addAll(half, half);

        VBox body = new VBox(16, heroRow, stats, grid, Ui.card("Recent activity (audit trail)", activity));
        refresh();
        return body;
    }

    private Node quickActions() {
        VBox box = new VBox(8);
        if (admin) {
            box.getChildren().addAll(go("Member accounts", Icons.PEOPLE, AdminDashboard.ACCOUNTS),
                    go("Library reports", Icons.CHART, AdminDashboard.REPORTS));
        } else {
            box.getChildren().addAll(go("Issue a book", Icons.ISSUE, LibrarianDashboard.ISSUE),
                    go("Return a book", Icons.RETURN, LibrarianDashboard.RETURN));
        }
        return box;
    }

    private Button go(String text, String icon, String nav) {
        Button b = Ui.secondary(text, icon);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> shell.navigate(nav));
        return b;
    }

    private void refresh() {
        run(() -> {
            DashboardController.Stats s = dashboard.libraryStats();
            stats.getChildren().setAll(
                    Ui.statCard(Icons.BOOKS, "teal", String.valueOf(s.titles()), "titles · " + s.copies() + " copies"),
                    Ui.statCard(Icons.ISSUE, "blue", String.valueOf(s.onLoan()), "copies on loan"),
                    Ui.statCard(Icons.CLOCK, "red", String.valueOf(s.overdue()), "overdue loans"),
                    Ui.statCard(Icons.CARD, "amber", Ui.money(s.outstanding()), "unpaid charges"),
                    Ui.statCard(Icons.BOOKMARK, "green", String.valueOf(s.activeReservations()),
                            "reservations · " + s.readyHolds() + " ready"));
            holds.setItems(FXCollections.observableArrayList(dashboard.activeReservations()));
            overdue.setItems(FXCollections.observableArrayList(dashboard.overdueLoans()));
            activity.setItems(FXCollections.observableArrayList(dashboard.recentActivity(12)));
        });
    }
}
