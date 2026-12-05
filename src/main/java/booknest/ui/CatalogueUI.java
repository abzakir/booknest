package booknest.ui;

import booknest.bl.controller.CatalogueController;
import booknest.bl.domain.BookCopy;
import booknest.bl.domain.CatalogueChange;
import booknest.bl.domain.Title;
import booknest.bl.domain.TitleDetails;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.List;

/** UC-9 Manage Book Catalogue - add / correct titles, add / move / withdraw / delete copies. */
public class CatalogueUI extends Screen {

    private final CatalogueController controller = new CatalogueController();

    private final TextField filter = new TextField();
    private final TableView<Title> titles = Ui.table("No titles.");
    private FilteredList<Title> filtered;

    private final ComboBox<CatalogueChange> changeType = new ComboBox<>();
    private final ComboBox<String> target = new ComboBox<>();
    private final VBox current = new VBox(10);

    private final TextField isbn = new TextField();
    private final TextField name = new TextField();
    private final TextField author = new TextField();
    private final ComboBox<String> subject = new ComboBox<>();
    private final TextField course = new TextField();
    private final TextField year = new TextField();
    private final TextField cost = new TextField();
    private final CheckBox referenceOnly = new CheckBox("Reference only (cannot be borrowed)");
    private final TextField shelf = new TextField();
    private final TextField copies = new TextField();
    private final GridPane form = Ui.form();
    private final VBox check = new VBox(8);
    private final Button checkBtn = Ui.primary("Check change", Icons.CHECK);
    private final Button confirmBtn = Ui.primary("Confirm change", Icons.EDIT);
    private final VBox updated = new VBox(10);

    @Override
    protected String title() {
        return "Manage Book Catalogue";
    }

    @Override
    protected String subtitle() {
        return "Every change is checked against the catalogue and written to the audit trail.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-9  ·  Librarian";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"stateChange(changeType, target)", "supplyNewDetails(details)", "confirmChange()"};
    }

    @Override
    protected Node buildContent() {
        filter.setPromptText("Filter by title, author or ISBN");
        filter.textProperty().addListener((o, a, b) -> applyFilter());
        titles.getColumns().addAll(List.of(
                Ui.col("#", t -> String.valueOf(t.getTitleId()), 45),
                Ui.col("Title", Title::getName, 220),
                Ui.col("Author", Title::getAuthor, 130),
                Ui.col("Held", t -> String.valueOf(t.copiesHeld()), 50),
                Ui.badgeCol("Free", t -> String.valueOf(t.copiesFree()), t -> t.copiesFree() > 0 ? "success" : "danger", 55)));
        titles.setPrefHeight(560);
        titles.getSelectionModel().selectedItemProperty().addListener((o, a, t) -> fillTarget(t));
        VBox list = Ui.card("Catalogue", filter, titles);

        changeType.setItems(FXCollections.observableArrayList(CatalogueChange.values()));
        changeType.setValue(CatalogueChange.ADD_TITLE);
        changeType.valueProperty().addListener((o, a, b) -> {
            fillTarget(titles.getSelectionModel().getSelectedItem());
            layoutForm();
        });
        target.setEditable(true);
        target.setPromptText("Title id or accession number");
        target.setMaxWidth(Double.MAX_VALUE);
        Button load = Ui.primary("Load record", Icons.SEARCH);
        load.setOnAction(e -> stateChange());
        GridPane pick = Ui.form();
        Ui.addRow(pick, "Change", changeType);
        Ui.addRow(pick, "Target", target);
        VBox step1 = Ui.stepCard(1, "What do you want to change?", "stateChange(changeType, target)", pick, load, current);

        isbn.setPromptText("ISBN-10 or ISBN-13");
        subject.setEditable(true);
        subject.setMaxWidth(Double.MAX_VALUE);
        course.setPromptText("e.g. CS-3004");
        year.setPromptText("e.g. 2019");
        cost.setPromptText("Book price in rupees");
        shelf.setPromptText("e.g. SE-A1");
        copies.setPromptText("1");
        InputCheck.live(year, InputCheck.WHOLE);
        InputCheck.live(cost, InputCheck.AMOUNT);
        InputCheck.live(copies, InputCheck.WHOLE);
        run(() -> subject.setItems(FXCollections.observableArrayList(controller.subjects())));
        checkBtn.setOnAction(e -> supplyDetails());
        VBox step2 = Ui.stepCard(2, "New details", "supplyNewDetails(details)", form, checkBtn, check);

        confirmBtn.setOnAction(e -> confirm());
        confirmBtn.setDisable(true);
        VBox step3 = Ui.stepCard(3, "Confirm", "confirmChange()", confirmBtn, updated);

        layoutForm();
        refreshTitles();

        GridPane grid = new GridPane();
        grid.setHgap(18);
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(44);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(56);
        grid.getColumnConstraints().addAll(a, b);
        grid.add(list, 0, 0);
        grid.add(new VBox(16, step1, step2, step3), 1, 0);
        GridPane.setValignment(list, javafx.geometry.VPos.TOP);
        return grid;
    }

    private void applyFilter() {
        if (filtered == null) {
            return;
        }
        String f = filter.getText() == null ? "" : filter.getText().trim().toLowerCase();
        filtered.setPredicate(t -> f.isEmpty() || t.getName().toLowerCase().contains(f)
                || t.getAuthor().toLowerCase().contains(f) || t.getIsbn().contains(f));
    }

    private void refreshTitles() {
        run(() -> {
            filtered = new FilteredList<>(FXCollections.observableArrayList(controller.allTitles()));
            titles.setItems(filtered);
            applyFilter();
        });
    }

    /** Fills the target box from the selected title: its id, or its copies for copy changes. */
    private void fillTarget(Title t) {
        CatalogueChange c = changeType.getValue();
        if (c == CatalogueChange.ADD_TITLE) {
            target.getItems().clear();
            target.setValue(null);
            target.setDisable(true);
            return;
        }
        target.setDisable(false);
        if (t == null) {
            return;
        }
        if (c.targetsCopy()) {
            target.setItems(FXCollections.observableArrayList(t.getCopies().stream().map(BookCopy::getAccessionNo).toList()));
            target.setValue(t.getCopies().isEmpty() ? null : t.getCopies().get(0).getAccessionNo());
        } else {
            target.getItems().clear();
            target.setValue(String.valueOf(t.getTitleId()));
        }
    }

    private void layoutForm() {
        form.getChildren().clear();
        CatalogueChange c = changeType.getValue();
        switch (c) {
            case ADD_TITLE, EDIT_TITLE -> {
                Ui.addRow(form, "ISBN", isbn);
                Ui.addRow(form, "Title", name);
                Ui.addRow(form, "Author", author);
                Ui.addRow(form, "Subject", subject);
                Ui.addRow(form, "Course code", course);
                Ui.addRow(form, "Year", year);
                Ui.addRow(form, "Replacement cost", cost);
                Ui.addRow(form, "", referenceOnly);
                if (c == CatalogueChange.ADD_TITLE) {
                    Ui.addRow(form, "Shelf location", shelf);
                    Ui.addRow(form, "Number of copies", copies);
                }
            }
            case ADD_COPY -> {
                Ui.addRow(form, "Shelf location", shelf);
                Ui.addRow(form, "Number of copies", copies);
            }
            case MOVE_COPY -> Ui.addRow(form, "New shelf", shelf);
            default -> form.add(Ui.muted("No new details are needed - press Check change."), 0, 0, 2, 1);
        }
        fillTarget(titles.getSelectionModel().getSelectedItem());
        confirmBtn.setDisable(true);
        check.getChildren().clear();
        markStep(0);
    }

    /** SSD event 1 */
    private void stateChange() {
        run(() -> {
            CatalogueController.CurrentRecord rec = controller.stateChange(changeType.getValue(),
                    target.getEditor().getText() == null ? null : target.getEditor().getText().trim());
            confirmBtn.setDisable(true);
            check.getChildren().clear();
            updated.getChildren().clear();
            if (rec.title() == null) {
                current.getChildren().setAll(Ui.muted("New title - fill in the details below."));
                isbn.clear();
                name.clear();
                author.clear();
                course.clear();
                year.clear();
                cost.clear();
                shelf.clear();
                copies.setText("1");
                referenceOnly.setSelected(false);
            } else {
                Title t = rec.title();
                current.getChildren().setAll(Ui.h3(t.getName()), new FlowPane(20, 8,
                        Ui.info("Title #", String.valueOf(t.getTitleId())), Ui.info("ISBN", t.getIsbn()),
                        Ui.info("Copies held", String.valueOf(t.copiesHeld())), Ui.info("Free", String.valueOf(t.copiesFree())),
                        rec.copy() == null ? Ui.info("Author", t.getAuthor())
                                : Ui.info("Copy " + rec.copy().getAccessionNo(), rec.copy().getStatus() + " on " + rec.copy().getShelfLocation())));
                isbn.setText(t.getIsbn());
                name.setText(t.getName());
                author.setText(t.getAuthor());
                subject.setValue(t.getSubject());
                course.setText(t.getCourseCode() == null ? "" : t.getCourseCode());
                year.setText(t.getPublicationYear() == 0 ? "" : String.valueOf(t.getPublicationYear()));
                cost.setText(String.format("%.2f", t.getReplacementCost()));
                referenceOnly.setSelected(t.isReferenceOnly());
                shelf.setText(rec.copy() != null ? "" : t.getCopies().isEmpty() ? "" : t.getCopies().get(0).getShelfLocation());
                copies.setText("1");
            }
            markStep(1);
        });
    }

    /** SSD event 2 */
    private void supplyDetails() {
        CatalogueChange c = changeType.getValue();
        int y = 0;
        double price = 0;
        int n = 0;
        if (c == CatalogueChange.ADD_TITLE || c == CatalogueChange.EDIT_TITLE) {
            y = InputCheck.whole(year);
            price = InputCheck.amount(cost);
            if (y < 0 || Double.isNaN(price)) {
                banner.warning("Year must be a whole number and the cost a number with at most two decimals.");
                return;
            }
        }
        if (c == CatalogueChange.ADD_TITLE || c == CatalogueChange.ADD_COPY) {
            n = InputCheck.whole(copies);
            if (n < 0) {
                banner.warning("Number of copies must be a whole number.");
                return;
            }
        }
        TitleDetails d = new TitleDetails(isbn.getText(), name.getText(), author.getText(),
                subject.getEditor().getText(), course.getText(), y, price, referenceOnly.isSelected(), shelf.getText(), n);
        run(() -> {
            CatalogueController.ChangeCheck r = controller.supplyNewDetails(d);
            check.getChildren().setAll(Ui.badge(r.validationResult(), "success"), new FlowPane(20, 8,
                    Ui.info("Copies held", String.valueOf(r.holdingCount())),
                    Ui.info("Open loans", String.valueOf(r.openLoans().size())),
                    Ui.info("Members waiting", String.valueOf(r.queued()))));
            for (String w : r.warnings()) {                                // extension 1c
                Banner b = new Banner();
                b.warning(w);
                check.getChildren().add(b);
            }
            confirmBtn.setDisable(false);
            markStep(2);
        });
    }

    /** SSD event 3 */
    private void confirm() {
        CatalogueChange c = changeType.getValue();
        if ((c == CatalogueChange.WITHDRAW_COPY || c == CatalogueChange.DELETE_COPY)
                && !Ui.confirm("Confirm", c.getLabel() + " " + target.getEditor().getText() + "?")) {
            return;
        }
        run(() -> {
            CatalogueController.UpdatedRecord u = controller.confirmChange();
            FlowPane ids = new FlowPane(8, 8);
            for (String acc : u.assignedIdentifiers()) {
                ids.getChildren().add(Ui.chip(acc));
            }
            updated.getChildren().setAll(Ui.h3(u.title().getName()),
                    Ui.muted("Title #" + u.title().getTitleId() + "  ·  " + u.title().copiesHeld() + " copies held"));
            if (!ids.getChildren().isEmpty()) {
                updated.getChildren().addAll(Ui.label("New accession numbers", "field-label"), ids);
            }
            banner.success(u.summary());
            confirmBtn.setDisable(true);
            markStep(3);
            refreshTitles();
        });
    }
}
