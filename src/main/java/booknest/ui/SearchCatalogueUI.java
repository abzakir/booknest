package booknest.ui;

import booknest.bl.controller.LoginController;
import booknest.bl.controller.SearchCatalogueController;
import booknest.bl.domain.BookCopy;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.SearchCriteria;
import booknest.bl.domain.Title;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/** UC-2 Search Catalogue - search, refine (loop) and select a title. */
public class SearchCatalogueUI extends Screen {

    private final SearchCatalogueController controller = new SearchCatalogueController();
    private final boolean member = new LoginController().isMember();

    private final TextField keyword = new TextField();
    private final ComboBox<SearchCriteria.Field> field = new ComboBox<>();
    private final ComboBox<String> subject = new ComboBox<>();
    private final CheckBox availableOnly = new CheckBox("Only titles with a free copy");
    private final ComboBox<SearchCriteria.Sort> sort = new ComboBox<>();
    private final TableView<Title> results = Ui.table("Search to see matching titles.");
    private final VBox details = new VBox(12);
    private final VBox closest = new VBox(10);
    private final javafx.scene.control.Label count = Ui.muted("");

    @Override
    protected String title() {
        return "Search Catalogue";
    }

    @Override
    protected String subtitle() {
        return "Find a book by title, author, subject, course code or ISBN, and see where every copy is.";
    }

    @Override
    protected String useCaseTag() {
        return "UC-2  ·  Member";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"searchCatalogue(criteria)", "refineSearch(criteria)  ↻", "selectTitle(titleId)"};
    }

    @Override
    protected Node buildContent() {
        keyword.setPromptText("Title, author, subject, course code or ISBN");
        HBox.setHgrow(keyword, Priority.ALWAYS);
        field.setItems(FXCollections.observableArrayList(SearchCriteria.Field.values()));
        field.setValue(SearchCriteria.Field.ANY);
        Button search = Ui.primary("Search", Icons.SEARCH);
        search.setDefaultButton(true);
        search.setOnAction(e -> search());
        keyword.setOnAction(e -> search());

        subject.setPromptText("Any subject");
        run(() -> {
            List<String> subs = new ArrayList<>();
            subs.add("Any subject");
            subs.addAll(controller.subjects());
            subject.setItems(FXCollections.observableArrayList(subs));
        });
        sort.setItems(FXCollections.observableArrayList(SearchCriteria.Sort.values()));
        sort.setValue(SearchCriteria.Sort.TITLE);
        Button refine = Ui.secondary("Refine results", Icons.RENEW);
        refine.setOnAction(e -> refine());

        VBox searchCard = Ui.card(null,
                Ui.row(10, keyword, field, search),
                Ui.row(10, Ui.label("Refine:", "field-label"), subject, sort, availableOnly, Ui.spacer(), refine));

        results.getColumns().addAll(List.of(
                Ui.col("Title", Title::getName, 260),
                Ui.col("Author", Title::getAuthor, 150),
                Ui.col("Subject", Title::getSubject, 130),
                Ui.col("Year", t -> t.getPublicationYear() == 0 ? "-" : String.valueOf(t.getPublicationYear()), 60),
                Ui.col("Held", t -> String.valueOf(t.copiesHeld()), 55),
                Ui.badgeCol("Free", t -> t.isReferenceOnly() ? "reference" : t.copiesFree() + " free",
                        t -> t.isReferenceOnly() ? "info" : t.copiesFree() > 0 ? "success" : "danger", 90)));
        results.setPrefHeight(430);
        results.getSelectionModel().selectedItemProperty().addListener((obs, old, t) -> {
            if (t != null) {
                select(t);
            }
        });

        details.getChildren().setAll(Ui.muted("Click a title to see every copy, its shelf and when it is due back."));
        VBox detailCard = Ui.card("Title record", details);
        VBox resultCard = Ui.card(null, Ui.row(10, Ui.label("Matching titles", "card-title"), Ui.spacer(), count),
                results, closest);

        GridPane grid = new GridPane();
        grid.setHgap(18);
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(60);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(40);
        grid.getColumnConstraints().addAll(a, b);
        grid.add(resultCard, 0, 0);
        grid.add(detailCard, 1, 0);
        GridPane.setValignment(detailCard, javafx.geometry.VPos.TOP);
        return new VBox(16, searchCard, grid);
    }

    private SearchCriteria criteria() {
        String subj = subject.getValue() == null || subject.getValue().startsWith("Any") ? null : subject.getValue();
        return new SearchCriteria(keyword.getText(), field.getValue(), subj, availableOnly.isSelected(), sort.getValue());
    }

    /** SSD event 1 */
    private void search() {
        run(() -> show(controller.searchCatalogue(criteria())));
        markStep(1);
    }

    /** SSD event 2 (repeats) */
    private void refine() {
        run(() -> show(controller.refineSearch(criteria())));
    }

    private void show(List<Title> found) {
        results.setItems(FXCollections.observableArrayList(found));
        count.setText(found.size() + " title(s)");
        closest.getChildren().clear();
        if (found.isEmpty()) {                                          // extension 1a
            banner.warning("No book matches \"" + keyword.getText().trim() + "\". The closest matches are shown below.");
            List<Title> near = controller.closestMatches();
            FlowPane chips = new FlowPane(8, 8);
            for (Title t : near) {
                Button b = Ui.secondary(t.getName() + " - " + t.getAuthor(), Icons.BOOKS);
                b.setOnAction(e -> select(t));
                chips.getChildren().add(b);
            }
            Button ask = Ui.primary("Ask the library to buy it", Icons.CART);
            ask.setOnAction(e -> run(() -> {
                controller.requestPurchase(keyword.getText());
                banner.success("Your request for \"" + keyword.getText().trim() + "\" was sent to acquisitions.");
            }));
            closest.getChildren().addAll(Ui.label("Did you mean", "field-label"),
                    near.isEmpty() ? Ui.muted("Nothing similar was found.") : chips, ask);
        } else if (controller.tooManyResults()) {                       // extension 1b
            banner.info(found.size() + " titles match. Narrow them with a subject, \"only free copies\" or a sort order, "
                    + "then press Refine.");
        }
    }

    /** SSD event 3 */
    private void select(Title t) {
        run(() -> {
            SearchCatalogueController.TitleRecord rec = controller.selectTitle(t.getTitleId());
            Title title = rec.title();
            markStep(2);
            TableView<BookCopy> copies = Ui.table("No copies.");
            copies.getColumns().addAll(List.of(
                    Ui.col("Copy", BookCopy::getAccessionNo, 90),
                    Ui.col("Shelf", BookCopy::getShelfLocation, 70),
                    Ui.badgeCol("Status", c -> c.getStatus().name().replace('_', ' '), c -> statusKind(c.getStatus()), 90),
                    Ui.col("Due back", c -> c.getCurrentLoan() == null ? "-" : Ui.date(c.getCurrentLoan().getDueDate()), 100)));
            copies.setItems(FXCollections.observableArrayList(title.getCopies()));
            copies.setPrefHeight(Math.min(260, 48 + 38 * Math.max(1, title.getCopies().size())));

            FlowPane facts = new FlowPane(22, 10,
                    Ui.info("ISBN", title.getIsbn()),
                    Ui.info("Subject", title.getSubject()),
                    Ui.info("Course", title.getCourseCode() == null || title.getCourseCode().isEmpty() ? "-" : title.getCourseCode()),
                    Ui.info("Year", String.valueOf(title.getPublicationYear())),
                    Ui.info("Copies free", title.copiesFree() + " of " + title.copiesHeld()));
            details.getChildren().setAll(Ui.h2(title.getName()), Ui.muted("by " + title.getAuthor()), facts, copies);
            if (title.isReferenceOnly()) {
                details.getChildren().add(Ui.badge("Reference only - read it in the library", "info"));
            } else if (title.copiesFree() == 0) {                       // extension 1c
                Banner note = new Banner();
                note.warning("No copy is free. Earliest expected return: " + Ui.date(rec.earliestReturnDate()) + ".");
                details.getChildren().add(note);
                if (member) {
                    Button reserve = Ui.primary("Reserve this book", Icons.BOOKMARK);
                    reserve.setOnAction(e -> shell.open(new ReserveBookUI(title.getTitleId()), MemberDashboard.RESERVE));
                    details.getChildren().add(reserve);
                }
            }
        });
    }

    static String statusKind(CopyStatus s) {
        return switch (s) {
            case AVAILABLE -> "success";
            case ON_LOAN -> "info";
            case ON_HOLD -> "warning";
            default -> "danger";
        };
    }
}
