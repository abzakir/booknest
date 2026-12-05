package booknest.ui;

import booknest.bl.controller.ReserveBookController;
import booknest.bl.controller.SearchCatalogueController;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.ReservationStatus;
import booknest.bl.domain.SearchCriteria;
import booknest.bl.domain.Title;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/** UC-3 Reserve Book - select a title, confirm the reservation; see and cancel reservations. */
public class ReserveBookUI extends Screen {

    private final ReserveBookController controller = new ReserveBookController();
    private final SearchCatalogueController finder = new SearchCatalogueController();
    private final int preselected;

    private final TextField search = new TextField();
    private final TableView<Title> titles = Ui.table("Search for the book you want to reserve.");
    private final VBox queueInfo = new VBox(12);
    private final Button confirm = Ui.primary("Confirm reservation", Icons.BOOKMARK);
    private final VBox outcome = new VBox(10);
    private final TableView<Reservation> mine = Ui.table("You have no open reservations.");

    public ReserveBookUI(int preselectedTitleId) {
        this.preselected = preselectedTitleId;
    }

    @Override
    protected String title() {
        return "Reserve Book";
    }

    @Override
    protected String subtitle() {
        return "Join the queue for a book that is out. You will be told when a copy is kept for you.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-3  ·  Member";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"selectTitle(titleId)", "confirmReservation()"};
    }

    @Override
    protected Node buildContent() {
        search.setPromptText("Search a title or author, e.g. UML");
        HBox.setHgrow(search, Priority.ALWAYS);
        Button find = Ui.secondary("Find", Icons.SEARCH);
        find.setOnAction(e -> find());
        search.setOnAction(e -> find());
        titles.getColumns().addAll(List.of(
                Ui.col("Title", Title::getName, 240),
                Ui.col("Author", Title::getAuthor, 140),
                Ui.badgeCol("Free", t -> t.copiesFree() + " free", t -> t.copiesFree() > 0 ? "success" : "danger", 80)));
        titles.setPrefHeight(220);
        Button select = Ui.primary("Select title", Icons.CHECK);
        select.setOnAction(e -> {
            Title t = titles.getSelectionModel().getSelectedItem();
            if (t == null) {
                banner.warning("Pick a title in the list first.");
            } else {
                selectTitle(t.getTitleId());
            }
        });
        VBox step1 = Ui.stepCard(1, "Choose the book", "selectTitle(titleId)",
                Ui.row(10, search, find), titles, Ui.row(10, select), queueInfo);

        confirm.setDisable(true);
        confirm.setOnAction(e -> confirmReservation());
        outcome.getChildren().setAll(Ui.muted("Your place in the queue and the expiry date appear here."));
        VBox step2 = Ui.stepCard(2, "Confirm the reservation", "confirmReservation()", confirm, outcome);

        mine.getColumns().addAll(List.of(
                Ui.col("Title", r -> r.getTitle().getName(), 200),
                Ui.badgeCol("Status", r -> r.getStatus() == ReservationStatus.READY ? "READY" : "#" + r.getQueuePosition() + " in queue",
                        r -> r.getStatus() == ReservationStatus.READY ? "success" : "info", 110),
                Ui.col("Until", r -> Ui.date(r.lapseDate()), 100),
                cancelColumn()));
        mine.setPrefHeight(260);
        VBox mineCard = Ui.card("My reservations", Ui.muted("Your category limits how many reservations can be open at once."), mine);

        GridPane grid = new GridPane();
        grid.setHgap(18);
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(57);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(43);
        grid.getColumnConstraints().addAll(a, b);
        grid.add(new VBox(16, step1, step2), 0, 0);
        grid.add(mineCard, 1, 0);
        GridPane.setValignment(mineCard, javafx.geometry.VPos.TOP);

        refreshMine();
        if (preselected > 0) {
            selectTitle(preselected);
        }
        return grid;
    }

    private TableColumn<Reservation, String> cancelColumn() {
        TableColumn<Reservation, String> c = new TableColumn<>("");
        c.setPrefWidth(100);
        c.setMinWidth(100);
        c.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                Reservation r = getTableRow() == null ? null : getTableRow().getItem();
                if (empty || r == null) {
                    setGraphic(null);
                } else {
                    Button b = Ui.ghost("Cancel", Icons.TRASH);
                    b.setOnAction(e -> cancel(r));
                    setGraphic(b);
                }
            }
        });
        return c;
    }

    private void find() {
        if (!InputCheck.required(search)) {
            banner.warning("Type part of the title or the author.");
            return;
        }
        run(() -> titles.setItems(FXCollections.observableArrayList(finder.searchCatalogue(new SearchCriteria(search.getText())))));
    }

    /** SSD event 1 */
    private void selectTitle(int titleId) {
        confirm.setDisable(true);
        queueInfo.getChildren().clear();
        boolean ok = run(() -> {
            ReserveBookController.QueueInfo qi = controller.selectTitle(titleId);
            queueInfo.getChildren().setAll(
                    Ui.h3(qi.title().getName()),
                    new FlowPane(24, 10,
                            Ui.info("Members already waiting", String.valueOf(qi.queueLength())),
                            Ui.info("Earliest availability", qi.earliestAvailability() == null ? "a copy is free now"
                                    : Ui.date(qi.earliestAvailability())),
                            Ui.info("Free copies", String.valueOf(qi.copiesFree()))));
            if (qi.copiesFree() > 0) {
                banner.info("A copy is free right now - confirming will keep it for you at the counter.");
            }
            confirm.setDisable(false);
            markStep(1);
        });
        if (!ok) {
            refreshMine();
        }
    }

    /** SSD event 2 */
    private void confirmReservation() {
        run(() -> {
            Reservation r = controller.confirmReservation();
            boolean ready = r.getStatus() == ReservationStatus.READY;
            outcome.getChildren().setAll(
                    Ui.muted(ready ? "A copy is being kept for you" : "Your place in the queue"),
                    Ui.label(ready ? r.getHeldCopy().getAccessionNo() : "#" + r.getQueuePosition(), "big-number"),
                    Ui.info(ready ? "Collect it by" : "Reservation expires on", Ui.date(r.lapseDate())));
            banner.success(ready ? "Reserved - the copy is held for you and a notification was sent."
                    : "Reserved - you are number " + r.getQueuePosition() + " in the queue. You will be told when a copy comes back.");
            confirm.setDisable(true);
            markStep(2);
            refreshMine();
        });
    }

    private void cancel(Reservation r) {
        if (!Ui.confirm("Cancel reservation", "Cancel your reservation for \"" + r.getTitle().getName() + "\"?")) {
            return;
        }
        run(() -> {
            controller.cancelReservation(r.getReservationId());
            banner.success("Reservation cancelled. Members behind you moved up one place.");
            refreshMine();
        });
    }

    private void refreshMine() {
        Ui.runSafely(new Banner(), () -> mine.setItems(FXCollections.observableArrayList(controller.myReservations())));
    }
}
