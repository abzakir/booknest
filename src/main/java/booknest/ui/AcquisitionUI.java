package booknest.ui;

import booknest.bl.controller.AcquisitionController;
import booknest.bl.domain.AcquisitionOrder;
import booknest.bl.domain.BookSupplier;
import booknest.bl.domain.OrderLine;
import booknest.bl.domain.OrderStatus;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** UC-11 Process Book Acquisition - review demand, order, record (partial) deliveries. */
public class AcquisitionUI extends Screen {

    private final AcquisitionController controller = new AcquisitionController();

    private final TableView<Ui.Pick<AcquisitionController.Candidate>> candidates = Ui.table("Press \"Review requests\".");
    private final Map<Integer, Spinner<Integer>> copySpinners = new HashMap<>();
    private final ListView<String> unmet = new ListView<>();
    private final VBox estimate = new VBox(10);
    private final ComboBox<BookSupplier> supplier = new ComboBox<>();
    private final Button confirmBtn = Ui.primary("Confirm order", Icons.CART);
    private final Button draftBtn = Ui.secondary("Save as draft", Icons.RECEIPT);

    private final TableView<AcquisitionOrder> orders = Ui.table("No orders yet.");
    private final TableView<OrderLine> lines = Ui.table("Select an order to see its lines.");
    private final Map<Integer, Spinner<Integer>> receivedSpinners = new HashMap<>();
    private final VBox delivery = new VBox(10);
    private final Button deliverBtn = Ui.primary("Record delivery", Icons.DOWNLOAD);
    private final Button deleteBtn = Ui.danger("Delete draft", Icons.TRASH);
    private final Button openDraftBtn = Ui.secondary("Open draft to place it", Icons.EDIT);
    private TabPane tabs;

    @Override
    protected String title() {
        return "Process Book Acquisition";
    }

    @Override
    protected String subtitle() {
        return "Order the books members need, inside the budget, and add delivered copies to the catalogue.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-11  ·  Librarian";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"reviewAcquisitionRequests()", "selectTitles(titleIds, copies)", "confirmOrder(supplierId)",
                "recordDelivery(orderId, copies)"};
    }

    @Override
    protected Node buildContent() {
        tabs = new TabPane(new Tab("New order", newOrderTab()), new Tab("Orders and deliveries", ordersTab()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        refreshOrders();
        return tabs;
    }

    // ------------------------------------------------------------------ new order

    private Node newOrderTab() {
        Button review = Ui.primary("Review requests", Icons.SEARCH);
        review.setOnAction(e -> review());
        candidates.setEditable(true);
        candidates.getColumns().addAll(List.of(
                Ui.pickCol(c -> true),
                Ui.col("Title", p -> p.item().title().getName(), 230),
                Ui.badgeCol("Demand", p -> String.valueOf(p.item().demand()), p -> p.item().demand() >= 5 ? "danger"
                        : p.item().demand() > 0 ? "warning" : "neutral", 75),
                Ui.col("Held", p -> String.valueOf(p.item().copiesHeld()), 50),
                Ui.col("Free", p -> String.valueOf(p.item().copiesFree()), 50),
                Ui.col("Waiting", p -> String.valueOf(p.item().waiting()), 65),
                Ui.col("On order", p -> String.valueOf(p.item().onOrder()), 70),
                Ui.col("Est. price", p -> Ui.money(p.item().estimatedPrice()), 100),
                spinnerColumn()));
        candidates.setPrefHeight(330);
        unmet.setPrefHeight(150);
        unmet.setPlaceholder(Ui.muted("No unmet searches."));
        VBox step1 = Ui.stepCard(1, "Demand: requests, queues and recent loans", "reviewAcquisitionRequests()",
                review, candidates, Ui.label("Asked for but not in the catalogue (demand log)", "field-label"), unmet);

        Button select = Ui.primary("Work out the cost", Icons.CARD);
        select.setOnAction(e -> selectTitles());
        estimate.getChildren().setAll(Ui.muted("Tick titles above and set the number of copies."));
        VBox step2 = Ui.stepCard(2, "Selected titles and cost", "selectTitles(titleIds, copies)", select, estimate);

        supplier.setPromptText("Choose a supplier");
        supplier.setMaxWidth(Double.MAX_VALUE);
        run(() -> supplier.setItems(FXCollections.observableArrayList(controller.suppliers())));
        confirmBtn.setOnAction(e -> confirmOrder());
        draftBtn.setOnAction(e -> saveDraft());
        confirmBtn.setDisable(true);
        draftBtn.setDisable(true);
        VBox step3 = Ui.stepCard(3, "Place the order", "confirmOrder(supplierId)",
                Ui.row(10, Ui.label("Supplier", "field-label"), supplier), Ui.row(10, confirmBtn, draftBtn));
        return new VBox(16, step1, step2, step3);
    }

    private TableColumn<Ui.Pick<AcquisitionController.Candidate>, Integer> spinnerColumn() {
        TableColumn<Ui.Pick<AcquisitionController.Candidate>, Integer> c = new TableColumn<>("Copies");
        c.setPrefWidth(90);
        c.setCellValueFactory(cd -> new SimpleObjectProperty<>(1));
        c.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                Ui.Pick<AcquisitionController.Candidate> p = getTableRow() == null ? null : getTableRow().getItem();
                if (empty || p == null) {
                    setGraphic(null);
                } else {
                    Spinner<Integer> s = copySpinners.computeIfAbsent(p.item().title().getTitleId(), k -> {
                        Spinner<Integer> sp = new Spinner<>(1, 50, 1);
                        sp.setEditable(true);
                        sp.setPrefWidth(76);
                        return sp;
                    });
                    setGraphic(s);
                }
            }
        });
        return c;
    }

    /** SSD event 1 */
    private void review() {
        run(() -> {
            copySpinners.clear();
            List<Ui.Pick<AcquisitionController.Candidate>> rows = new ArrayList<>();
            for (AcquisitionController.Candidate c : controller.reviewAcquisitionRequests()) {
                rows.add(new Ui.Pick<>(c));
            }
            candidates.setItems(FXCollections.observableArrayList(rows));
            List<String> asked = new ArrayList<>();
            controller.unmetRequests().forEach((terms, times) -> asked.add(terms + "   (asked " + times + "x)"));
            unmet.setItems(FXCollections.observableArrayList(asked));
            markStep(1);
        });
    }

    /** SSD event 2 */
    private void selectTitles() {
        List<Integer> ids = new ArrayList<>();
        List<Integer> copies = new ArrayList<>();
        for (Ui.Pick<AcquisitionController.Candidate> p : candidates.getItems()) {
            if (p.isSelected()) {
                int id = p.item().title().getTitleId();
                ids.add(id);
                Spinner<Integer> s = copySpinners.get(id);
                copies.add(s == null ? 1 : s.getValue());
            }
        }
        run(() -> {
            AcquisitionController.CostEstimate e = controller.selectTitles(ids, copies);
            showEstimate(e);
            markStep(2);
        });
    }

    private void showEstimate(AcquisitionController.CostEstimate e) {
        FlowPane facts = new FlowPane(24, 10,
                Ui.info("Titles", String.valueOf(e.order().getLines().size())),
                Ui.info("Estimated cost", Ui.money(e.estimatedCost())),
                Ui.info("Budget remaining", Ui.money(e.budgetRemaining())),
                Ui.info("Amount set aside", Ui.money(e.estimatedCost())));
        estimate.getChildren().setAll(facts);
        if (e.shortfall() > 0) {                                                   // extension 1a
            Banner b = new Banner();
            b.error("Over budget by " + Ui.money(e.shortfall()) + ". Reduce the copies or ask the Administrator to approve.");
            estimate.getChildren().add(b);
        }
        confirmBtn.setDisable(false);
        draftBtn.setDisable(e.order().getOrderId() != 0);
    }

    /** SSD event 3 */
    private void confirmOrder() {
        if (supplier.getValue() == null) {
            InputCheck.mark(supplier, false);
            banner.warning("Choose the supplier.");
            return;
        }
        InputCheck.mark(supplier, true);
        run(() -> {
            AcquisitionController.OrderConfirmation oc = controller.confirmOrder(supplier.getValue().getSupplierId());
            banner.success("Order #" + oc.order().getOrderId() + " placed with " + supplier.getValue().getName()
                    + " for " + Ui.money(oc.order().totalCost()) + ".");
            confirmBtn.setDisable(true);
            draftBtn.setDisable(true);
            markStep(3);
            refreshOrders();
            Ui.showText("Order sent to supplier", oc.sentToSupplier());
        });
    }

    private void saveDraft() {
        run(() -> {
            AcquisitionOrder d = controller.saveDraft();
            banner.info("Saved as draft order #" + d.getOrderId() + ". It can be placed or deleted under Orders.");
            confirmBtn.setDisable(true);
            draftBtn.setDisable(true);
            refreshOrders();
        });
    }

    // ------------------------------------------------------------------ orders and deliveries

    private Node ordersTab() {
        orders.getColumns().addAll(List.of(
                Ui.col("#", o -> String.valueOf(o.getOrderId()), 50),
                Ui.col("Supplier", o -> o.getSupplier() == null ? "(not chosen)" : o.getSupplier().getName(), 200),
                Ui.col("Placed", o -> Ui.date(o.getPlacedOn()), 100),
                Ui.badgeCol("Status", o -> o.getStatus().name(), o -> switch (o.getStatus()) {
                    case COMPLETE -> "success";
                    case PARTIAL -> "warning";
                    case PLACED -> "info";
                    default -> "neutral";
                }, 90),
                Ui.col("Value", o -> Ui.money(o.totalCost()), 110),
                Ui.col("Still set aside", o -> Ui.money(o.totalCommitted()), 120)));
        orders.setPrefHeight(230);
        orders.getSelectionModel().selectedItemProperty().addListener((obs, a, o) -> showLines(o));

        lines.getColumns().addAll(List.of(
                Ui.col("Title", l -> l.getTitle().getName(), 240),
                Ui.col("Ordered", l -> String.valueOf(l.getCopiesOrdered()), 70),
                Ui.col("Received", l -> String.valueOf(l.getCopiesReceived()), 75),
                Ui.col("Outstanding", l -> String.valueOf(l.outstandingCopies()), 90),
                receivedColumn()));
        lines.setPrefHeight(200);
        deliverBtn.setOnAction(e -> recordDelivery());
        deleteBtn.setOnAction(e -> deleteDraft());
        openDraftBtn.setOnAction(e -> openDraft());
        deliverBtn.setDisable(true);
        deleteBtn.setDisable(true);
        openDraftBtn.setDisable(true);
        delivery.getChildren().setAll(Ui.muted("Accession numbers of received copies appear here."));
        VBox step4 = Ui.stepCard(4, "Record a delivery", "recordDelivery(orderId, copies)",
                Ui.muted("Enter how many copies of each title arrived. Fewer than ordered marks the order PARTIAL (extension 1b)."),
                lines, Ui.row(10, deliverBtn, Ui.spacer(), openDraftBtn, deleteBtn), delivery);

        GridPane grid = new GridPane();
        grid.setVgap(16);
        ColumnConstraints full = new ColumnConstraints();
        full.setPercentWidth(100);
        grid.getColumnConstraints().add(full);
        grid.add(Ui.card("All orders", orders), 0, 0);
        grid.add(step4, 0, 1);
        return grid;
    }

    private TableColumn<OrderLine, Integer> receivedColumn() {
        TableColumn<OrderLine, Integer> c = new TableColumn<>("Arrived now");
        c.setPrefWidth(110);
        c.setCellValueFactory(cd -> new SimpleObjectProperty<>(0));
        c.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                OrderLine l = getTableRow() == null ? null : getTableRow().getItem();
                if (empty || l == null || l.outstandingCopies() == 0) {
                    setGraphic(null);
                } else {
                    Spinner<Integer> s = receivedSpinners.computeIfAbsent(l.getTitle().getTitleId(), k -> {
                        Spinner<Integer> sp = new Spinner<>(0, 500, 0);
                        sp.setEditable(true);
                        sp.setPrefWidth(80);
                        return sp;
                    });
                    setGraphic(s);
                }
            }
        });
        return c;
    }

    private void showLines(AcquisitionOrder o) {
        receivedSpinners.clear();
        if (o == null) {
            lines.getItems().clear();
            deliverBtn.setDisable(true);
            deleteBtn.setDisable(true);
            openDraftBtn.setDisable(true);
            return;
        }
        lines.setItems(FXCollections.observableArrayList(o.getLines()));
        boolean open = o.getStatus() == OrderStatus.PLACED || o.getStatus() == OrderStatus.PARTIAL;
        deliverBtn.setDisable(!open);
        deleteBtn.setDisable(!o.isDraft());
        openDraftBtn.setDisable(!o.isDraft());
    }

    /** SSD event 4 */
    private void recordDelivery() {
        AcquisitionOrder o = orders.getSelectionModel().getSelectedItem();
        if (o == null) {
            banner.warning("Select an order first.");
            return;
        }
        Map<Integer, Integer> copies = new HashMap<>();
        receivedSpinners.forEach((titleId, s) -> copies.put(titleId, s.getValue()));
        run(() -> {
            AcquisitionController.Delivery d = controller.recordDelivery(o.getOrderId(), copies);
            FlowPane chips = new FlowPane(8, 8);
            d.accessionNumbers().forEach(acc -> chips.getChildren().add(Ui.chip(acc)));
            delivery.getChildren().setAll(
                    Ui.row(10, Ui.label("Order #" + o.getOrderId(), "h3"),
                            Ui.badge(d.orderComplete() ? "COMPLETE" : "PARTIAL", d.orderComplete() ? "success" : "warning")),
                    Ui.label("New copies added to the catalogue", "field-label"), chips);
            banner.success(d.accessionNumbers().size() + " copies added to the catalogue and ready to issue."
                    + (d.orderComplete() ? " The order is complete." : " The rest stays on order."));
            markStep(4);
            refreshOrders();
        });
    }

    private void deleteDraft() {
        AcquisitionOrder o = orders.getSelectionModel().getSelectedItem();
        if (o == null || !Ui.confirm("Delete draft", "Delete draft order #" + o.getOrderId() + " and its lines?")) {
            return;
        }
        run(() -> {
            controller.deleteDraft(o.getOrderId());
            banner.success("Draft order #" + o.getOrderId() + " deleted.");
            refreshOrders();
        });
    }

    private void openDraft() {
        AcquisitionOrder o = orders.getSelectionModel().getSelectedItem();
        if (o == null) {
            return;
        }
        run(() -> {
            showEstimate(controller.openDraft(o.getOrderId()));
            tabs.getSelectionModel().select(0);
            banner.info("Draft order #" + o.getOrderId() + " is open. Choose the supplier and confirm the order.");
            markStep(2);
        });
    }

    private void refreshOrders() {
        Ui.runSafely(banner, () -> {
            orders.setItems(FXCollections.observableArrayList(controller.allOrders()));
            showLines(null);
        });
    }
}
