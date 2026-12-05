package booknest.ui;

import booknest.bl.controller.ReportController;
import booknest.bl.domain.ExportFormat;
import booknest.bl.domain.LibraryReport;
import booknest.bl.domain.ReportType;
import booknest.bl.service.Document;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** UC-12 Generate Library Reports - type, period and filters, confirm, export. */
public class ReportUI extends Screen {

    private final ReportController controller = new ReportController();

    private final ToggleGroup types = new ToggleGroup();
    private final DatePicker from = new DatePicker(LocalDate.now().minusMonths(3));
    private final DatePicker to = new DatePicker(LocalDate.now());
    private final ComboBox<String> category = new ComboBox<>();
    private final ComboBox<String> subject = new ComboBox<>();
    private final javafx.scene.control.Label recordCount = Ui.muted("");
    private final Button generateBtn = Ui.primary("Generate report", Icons.CHART);
    private final Button exportBtn = Ui.secondary("Export CSV", Icons.DOWNLOAD);
    private final Button exportPdfBtn = Ui.secondary("Export PDF", Icons.RECEIPT);
    private final VBox reportBox = new VBox(14);

    @Override
    protected String title() {
        return "Library Reports";
    }

    @Override
    protected String subtitle() {
        return "Figures the Administrator can act on. Only the overdue list names members (privacy rule).";
    }

    @Override
    protected String useCaseTag() {
        return "UC-12  ·  Library Administrator";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[]{"selectReport(reportType)", "statePeriodAndFilters(from, to, filters)", "confirmRequest()", "requestExport()"};
    }

    @Override
    protected Node buildContent() {
        FlowPane typeButtons = new FlowPane(10, 10);
        for (ReportType t : ReportType.values()) {
            ToggleButton b = new ToggleButton(t.getLabel());
            b.setUserData(t);
            b.setToggleGroup(types);
            b.getStyleClass().add("btn-secondary");
            b.setGraphic(Icons.of(icon(t), 16));
            typeButtons.getChildren().add(b);
        }
        types.selectedToggleProperty().addListener((o, a, b) -> {
            if (b != null) {
                selectReport((ReportType) b.getUserData());
                for (var t : types.getToggles()) {
                    ((ToggleButton) t).getStyleClass().removeAll("btn-primary", "btn-secondary");
                    ((ToggleButton) t).getStyleClass().add(t == b ? "btn-primary" : "btn-secondary");
                }
            }
        });
        VBox step1 = Ui.stepCard(1, "Which report?", "selectReport(reportType)", typeButtons);

        List<String> cats = new ArrayList<>();
        cats.add("All categories");
        List<String> subs = new ArrayList<>();
        subs.add("All subjects");
        run(() -> {
            cats.addAll(controller.categoryNames());
            subs.addAll(controller.subjects());
        });
        category.setItems(FXCollections.observableArrayList(cats));
        category.setValue(cats.get(0));
        subject.setItems(FXCollections.observableArrayList(subs));
        subject.setValue(subs.get(0));
        Button checkPeriod = Ui.primary("Check period", Icons.CLOCK);
        checkPeriod.setOnAction(e -> statePeriod());
        VBox step2 = Ui.stepCard(2, "Period and filters", "statePeriodAndFilters(from, to, filters)",
                Ui.row(10, Ui.label("From", "field-label"), from, Ui.label("To", "field-label"), to),
                Ui.row(10, Ui.label("Member category", "field-label"), category, Ui.label("Subject", "field-label"), subject),
                Ui.row(12, checkPeriod, recordCount));

        generateBtn.setDisable(true);
        generateBtn.setOnAction(e -> generate());
        exportBtn.setDisable(true);
        exportBtn.setOnAction(e -> export(ExportFormat.CSV));
        exportPdfBtn.setDisable(true);
        exportPdfBtn.setOnAction(e -> export(ExportFormat.PDF));
        VBox step3 = Ui.stepCard(3, "Produce and keep the report", "confirmRequest()  ·  requestExport()",
                Ui.row(10, generateBtn, exportBtn, exportPdfBtn), reportBox);
        reportBox.getChildren().setAll(Ui.muted("The report appears here with its period, filters and the time it was made."));
        return new VBox(16, step1, step2, step3);
    }

    private static String icon(ReportType t) {
        return switch (t) {
            case CIRCULATION -> Icons.RENEW;
            case OVERDUE_LIST -> Icons.CLOCK;
            case MOST_BORROWED -> Icons.BOOKS;
            case FINE_COLLECTION -> Icons.CARD;
            case SPENDING -> Icons.CART;
            case CATEGORY_DISTRIBUTION -> Icons.PEOPLE;
            case ACQUISITION_ADVICE -> Icons.PLUS;
        };
    }

    /** SSD event 1 */
    private void selectReport(ReportType t) {
        run(() -> {
            controller.selectReport(t);
            generateBtn.setDisable(true);
            exportBtn.setDisable(true);
            exportPdfBtn.setDisable(true);
            recordCount.setText("");
            markStep(1);
        });
    }

    /** SSD event 2 */
    private void statePeriod() {
        if (types.getSelectedToggle() == null) {
            banner.warning("Choose a report first.");
            return;
        }
        Map<String, String> filters = new HashMap<>();
        if (category.getValue() != null && !category.getValue().startsWith("All")) {
            filters.put("category", category.getValue());
        }
        if (subject.getValue() != null && !subject.getValue().startsWith("All")) {
            filters.put("subject", subject.getValue());
        }
        run(() -> {
            int n = controller.statePeriodAndFilters(from.getValue(), to.getValue(), filters);
            recordCount.setText("This report will cover " + n + (n == 1 ? " record." : " records."));
            generateBtn.setDisable(false);
            markStep(2);
        });
    }

    /** SSD event 3 */
    private void generate() {
        run(() -> {
            LibraryReport r = controller.confirmRequest();
            reportBox.getChildren().setAll(header(r));
            if (!r.getNote().isEmpty()) {
                Banner note = new Banner();
                if (r.isPartial()) {
                    note.warning(r.getNote());
                } else {
                    note.info(r.getNote());
                }
                reportBox.getChildren().add(note);
            }
            if (!r.getChartData().isEmpty()) {
                reportBox.getChildren().add(chart(r));
            }
            reportBox.getChildren().add(table(r));
            if (!r.getTotalLine().isEmpty()) {
                reportBox.getChildren().add(Ui.h3(r.getTotalLine()));
            }
            exportBtn.setDisable(false);
            exportPdfBtn.setDisable(false);
            markStep(3);
        });
    }

    private Node header(LibraryReport r) {
        FlowPane facts = new FlowPane(24, 10,
                Ui.info("Report", r.getReportType().getLabel()),
                Ui.info("Period", Ui.date(r.getPeriodFrom()) + " - " + Ui.date(r.getPeriodTo())),
                Ui.info("Filters", r.getFilters()),
                Ui.info("Generated", r.getGeneratedStamp()));
        if (r.isPartial()) {
            facts.getChildren().add(Ui.badge("PARTIAL", "warning"));
        }
        return facts;
    }

    private Node chart(LibraryReport r) {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefHeight(260);
        chart.setCategoryGap(18);
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        r.getChartData().forEach((k, v) -> s.getData().add(new XYChart.Data<>(k, v)));
        chart.getData().add(s);
        return chart;
    }

    private Node table(LibraryReport r) {
        TableView<List<String>> t = Ui.table("No records match this period and these filters.");
        for (int i = 0; i < r.getColumns().size(); i++) {
            final int idx = i;
            TableColumn<List<String>, String> c = new TableColumn<>(r.getColumns().get(i));
            c.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().get(idx)));
            int longest = r.getColumns().get(i).length();
            for (List<String> row : r.getRows()) {
                longest = Math.max(longest, row.get(idx).length());
            }
            c.setPrefWidth(Math.max(80, Math.min(360, 24 + longest * 7.2)));   // sized to its longest text
            t.getColumns().add(c);
        }
        t.setItems(FXCollections.observableArrayList(r.getRows()));
        t.setPrefHeight(Math.min(420, 50 + 38 * Math.max(2, r.getRows().size())));
        return t;
    }

    /** SSD event 4: requestExport() - CSV as in SD-12, or PDF (proposal objective 7). */
    private void export(ExportFormat format) {
        run(() -> {
            Document doc = format == ExportFormat.CSV ? controller.requestExport() : controller.requestExport(format);
            Banner saved = new Banner();
            saved.success("Saved " + doc.getFileName() + " in " + doc.getPath());
            Button openIt = Ui.secondary("Open the file", Icons.DOWNLOAD);
            openIt.setOnAction(e -> Navigator.openFile(doc.getPath()));
            reportBox.getChildren().add(0, Ui.row(10, saved, openIt));
            markStep(4);
        });
    }
}
