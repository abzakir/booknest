package booknest.ui;

import booknest.bl.controller.DashboardController;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.MemberStatus;
import booknest.bl.domain.Notification;
import booknest.bl.domain.Recommendation;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.ReservationStatus;
import booknest.bl.domain.Title;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Home page of a Member: loans with due dates, reservations, charges and messages. */
public class MemberHomeUI extends Screen {

    private final DashboardController dashboard = new DashboardController();

    @Override
    protected String title() {
        return "My Library";
    }

    @Override
    protected String subtitle() {
        return "Your loans, reservations, charges and messages.";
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
        VBox body = new VBox(16);
        run(() -> {
            DashboardController.MemberSummary s = dashboard.memberSummary();
            Member m = s.member();

            String statusKind = m.getStatus() == MemberStatus.ACTIVE ? "success"
                    : m.getStatus() == MemberStatus.SUSPENDED ? "danger" : "warning";
            VBox who = new VBox(4, Ui.label("Welcome, " + m.getFullName(), "h1"),
                    Ui.label(m.getMembershipNo() + "  ·  " + m.getCategory() + "  ·  member until "
                            + Ui.date(m.getExpiryDate()), "muted"));
            HBox hero = new HBox(16, Ui.avatar(m.getFullName(), true), who, Ui.spacer(),
                    Ui.badge(m.getStatus().name().replace('_', ' '), statusKind));
            hero.getStyleClass().add("hero");
            hero.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

            HBox stats = new HBox(14,
                    Ui.statCard(Icons.BOOKS, "teal", m.activeLoanCount() + " / " + m.getCategory().getBorrowingLimit(), "books on loan"),
                    Ui.statCard(Icons.ISSUE, "blue", String.valueOf(m.remainingLimit()), "more you can borrow"),
                    Ui.statCard(Icons.CARD, m.outstandingTotal() > 0 ? "amber" : "green", Ui.money(m.outstandingTotal()), "unpaid charges"),
                    Ui.statCard(Icons.BOOKMARK, "green", String.valueOf(s.reservations().size()), "reservations"));

            if (m.getStatus() != MemberStatus.ACTIVE) {
                banner.warning(m.inactiveReason());
            } else if (m.hasOverdue()) {
                banner.warning("You have an overdue book. Please return it - a fine is added for every late day.");
            }

            TableView<Loan> loans = Ui.table("You have no books on loan.");
            LocalDate today = LocalDate.now();
            loans.getColumns().addAll(List.of(
                    Ui.col("Title", l -> l.getTitle().getName(), 240),
                    Ui.col("Copy", l -> l.getCopy().getAccessionNo(), 90),
                    Ui.col("Issued", l -> Ui.date(l.getIssuedOn()), 100),
                    Ui.col("Due", l -> Ui.date(l.getDueDate()), 100),
                    Ui.badgeCol("Status", l -> l.isOverdue(today) ? l.daysLate(today) + " days late"
                                    : "due in " + ChronoUnit.DAYS.between(today, l.getDueDate()) + " days",
                            l -> l.isOverdue(today) ? "danger"
                                    : ChronoUnit.DAYS.between(today, l.getDueDate()) <= 3 ? "warning" : "success", 110)));
            loans.setItems(FXCollections.observableArrayList(s.loans()));
            loans.setPrefHeight(220);

            TableView<Reservation> resv = Ui.table("No reservations.");
            resv.getColumns().addAll(List.of(
                    Ui.col("Title", r -> r.getTitle().getName(), 220),
                    Ui.badgeCol("Status", r -> r.getStatus() == ReservationStatus.READY ? "READY to collect"
                                    : "Queue position " + r.getQueuePosition(),
                            r -> r.getStatus() == ReservationStatus.READY ? "success" : "info", 150),
                    Ui.col("Until", r -> Ui.date(r.lapseDate()), 100)));
            resv.setItems(FXCollections.observableArrayList(s.reservations()));
            resv.setPrefHeight(220);

            ListView<Notification> inbox = new ListView<>(FXCollections.observableArrayList(s.notifications()));
            inbox.setPlaceholder(Ui.muted("No messages yet."));
            inbox.setPrefHeight(200);
            inbox.setCellFactory(lv -> new ListCell<>() {
                @Override
                protected void updateItem(Notification n, boolean empty) {
                    super.updateItem(n, empty);
                    if (empty || n == null) {
                        setGraphic(null);
                        setText(null);
                    } else {
                        Node msg = Ui.label(n.getMessage(), "label");
                        HBox top = Ui.row(8, Ui.badge(n.getChannel(), "info"), Ui.label(Ui.stamp(n.getSentAt()), "muted", "small"));
                        setGraphic(new VBox(4, top, msg));
                        setText(null);
                    }
                }
            });

            GridPane grid = new GridPane();
            grid.setHgap(16);
            grid.setVgap(16);
            VBox loanCard = Ui.card("My loans", loans);
            VBox resvCard = Ui.card("My reservations", resv);
            grid.add(loanCard, 0, 0);
            grid.add(resvCard, 1, 0);
            ColumnConstraints c1 = new ColumnConstraints();
            c1.setPercentWidth(60);
            ColumnConstraints c2 = new ColumnConstraints();
            c2.setPercentWidth(40);
            grid.getColumnConstraints().addAll(c1, c2);
            GridPane.setHgrow(loanCard, Priority.ALWAYS);

            Button search = Ui.primary("Find a book", Icons.SEARCH);
            search.setOnAction(e -> shell.navigate(MemberDashboard.SEARCH));
            Button renew = Ui.secondary("Renew loans", Icons.RENEW);
            renew.setOnAction(e -> shell.navigate(MemberDashboard.RENEW));
            Button pay = Ui.secondary("Pay fines", Icons.CARD);
            pay.setOnAction(e -> shell.navigate(MemberDashboard.PAY));

            body.getChildren().addAll(hero, stats, Ui.row(10, search, renew, pay), grid,
                    recommendedCard(), Ui.card("Messages from the library", inbox));
        });
        return body;
    }

    /** Proposal objective 6: rule-based suggestions from the member's history and category popularity. */
    private Node recommendedCard() {
        VBox list = new VBox(4);
        run(() -> {
            List<Recommendation> recs = dashboard.recommendationsForMe();
            if (recs.isEmpty()) {
                list.getChildren().add(Ui.muted("Borrow a few books and suggestions will appear here."));
            }
            for (Recommendation r : recs) {
                Title t = r.getTitle();
                VBox text = new VBox(3, Ui.label(t.getName(), "rec-title"),
                        Ui.label(t.getAuthor() + "  ·  " + t.getSubject(), "muted", "small"),
                        Ui.label(r.getReason(), "small"));
                Node availability = r.isOnShelf() ? Ui.badge(t.copiesFree() + " on the shelf", "success")
                        : Ui.badge("All on loan", "warning");
                Button open = Ui.ghost(r.isOnShelf() ? "Details" : "Reserve", Icons.BOOKMARK);
                open.setOnAction(e -> shell.open(new ReserveBookUI(t.getTitleId()), MemberDashboard.RESERVE));
                HBox row = new HBox(12, text, Ui.spacer(), availability, open);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("rec-row");
                list.getChildren().add(row);
            }
        });
        return Ui.card("Recommended for you",
                Ui.muted("Picked from the subjects you borrow and what members of your category read this year."),
                list);
    }
}
