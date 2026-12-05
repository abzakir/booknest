package booknest.ui;

import booknest.bl.controller.PayrollController;
import booknest.payroll.Employee;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;

/**
 * Payroll of the library's employees (Part 3 of our H-2 submission, package booknest.payroll).
 * One list of Employee objects: gross and net salary are chosen at run time per class (polymorphism).
 */
public class PayrollUI extends Screen {

    private final PayrollController controller = new PayrollController();

    private final ComboBox<String> category = new ComboBox<>();
    private final TextField empno = new TextField();
    private final TextField name = new TextField();
    private final TextField address = new TextField();
    private final TextField city = new TextField();
    private final TextField salary = new TextField();
    private final TextField jobtitle = new TextField();
    private final TextField tax = new TextField();
    private final TextField medical = new TextField();
    private final TextField pension = new TextField();
    private final TextField research = new TextField();
    private final TextField fund = new TextField();
    private final TextField overtime = new TextField();
    private final GridPane form = Ui.form();
    private final ComboBox<String> show = new ComboBox<>();
    private final TableView<Employee> table = Ui.table("No employees.");
    private final VBox details = new VBox(10);

    @Override
    protected String title() {
        return "Payroll";
    }

    @Override
    protected String subtitle() {
        return "Faculty, Staff and Research Assistants - every employee is paid by the rules of their own class.";
    }

    @Override
    protected String useCaseTag() {
        return "Payroll module  ·  Administrator";
    }

    @Override
    protected String[] ssdEvents() {
        return new String[0];
    }

    @Override
    protected Node buildContent() {
        category.setItems(FXCollections.observableArrayList(PayrollController.CATEGORIES));
        category.setValue(PayrollController.CATEGORIES[0]);
        category.valueProperty().addListener((o, a, b) -> layoutForm());
        for (TextField f : List.of(salary, tax, medical, pension, research, fund, overtime)) {
            f.setPromptText("0");
            InputCheck.live(f, InputCheck.AMOUNT);
        }
        medical.setPromptText("at most 115,000");
        InputCheck.live(empno, InputCheck.WHOLE);
        Button add = Ui.primary("Add employee", Icons.PLUS);
        add.setOnAction(e -> add());
        layoutForm();
        VBox formCard = Ui.card("Add an employee", Ui.row(10, Ui.label("Category", "field-label"), category), form, add);

        table.getColumns().addAll(List.of(
                Ui.col("No", e -> String.valueOf(e.getEmpno()), 48),
                Ui.col("Name", Employee::getName, 150),
                Ui.badgeCol("Category", Employee::getCategory, e -> switch (e.getCategory()) {
                    case "Faculty" -> "info";
                    case "Staff" -> "success";
                    default -> "warning";
                }, 130),
                Ui.col("Job title", Employee::getJobtitle, 140),
                Ui.col("Salary", e -> Employee.format(e.getSalary()), 85),
                Ui.col("Gross", e -> Employee.format(e.grossSalary()), 85),
                Ui.col("Net", e -> Employee.format(e.netSalary()), 85)));
        table.setPrefHeight(330);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, e) -> showDetails(e));
        show.setItems(FXCollections.observableArrayList("All categories", "Faculty", "Staff", "Research Assistant"));
        show.setValue("All categories");
        show.valueProperty().addListener((o, a, b) -> refresh());
        details.getChildren().setAll(Ui.muted("Select an employee to see the allowances and deductions."));
        VBox listCard = Ui.card(null, Ui.row(10, Ui.label("Employees (yearly amounts)", "card-title"), Ui.spacer(), show),
                table, details);
        refresh();

        GridPane grid = new GridPane();
        grid.setHgap(18);
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(33);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(67);
        grid.getColumnConstraints().addAll(a, b);
        grid.add(formCard, 0, 0);
        grid.add(listCard, 1, 0);
        GridPane.setValignment(formCard, javafx.geometry.VPos.TOP);
        return grid;
    }

    private void layoutForm() {
        form.getChildren().clear();
        Ui.addRow(form, "Employee No", empno);
        Ui.addRow(form, "Name", name);
        Ui.addRow(form, "Address", address);
        Ui.addRow(form, "City", city);
        Ui.addRow(form, "Salary", salary);
        Ui.addRow(form, "Job title", jobtitle);
        switch (category.getValue()) {
            case "Faculty" -> {
                Ui.addRow(form, "Tax", tax);
                Ui.addRow(form, "Medical allowance", medical);
                Ui.addRow(form, "Pension", pension);
                Ui.addRow(form, "Research allowance", research);
            }
            case "Staff" -> {
                Ui.addRow(form, "Tax", tax);
                Ui.addRow(form, "Medical allowance", medical);
                Ui.addRow(form, "Pension", pension);
                Ui.addRow(form, "Bonus", Ui.muted("40,000 - added automatically"));
            }
            default -> {
                Ui.addRow(form, "Research fund", fund);
                Ui.addRow(form, "Overtime", overtime);
            }
        }
    }

    private double num(TextField f) {
        String t = f.getText() == null || f.getText().isBlank() ? "0" : f.getText().trim().replace(",", "");
        f.setText(t);
        return InputCheck.amount(f);
    }

    private void add() {
        int no = InputCheck.whole(empno);
        double sal = num(salary);
        if (no < 0 || Double.isNaN(sal)) {
            banner.warning("Employee No must be a whole number and amounts must be numbers.");
            return;
        }
        run(() -> {
            Employee e;
            switch (category.getValue()) {
                case "Faculty" -> e = controller.addFaculty(no, name.getText(), address.getText(), city.getText(), sal,
                        jobtitle.getText(), num(tax), num(medical), num(pension), num(research));
                case "Staff" -> e = controller.addStaff(no, name.getText(), address.getText(), city.getText(), sal,
                        jobtitle.getText(), num(tax), num(medical), num(pension));
                default -> e = controller.addResearchAssistant(no, name.getText(), address.getText(), city.getText(), sal,
                        jobtitle.getText(), num(fund), num(overtime));
            }
            banner.success(e.getCategory() + " " + e.getName() + " added. Gross " + Employee.format(e.grossSalary())
                    + ", net " + Employee.format(e.netSalary()) + ".");
            for (TextField f : List.of(empno, name, address, city, salary, jobtitle, tax, medical, pension, research, fund, overtime)) {
                f.clear();
            }
            refresh();
        });
    }

    private void refresh() {
        String c = show.getValue();
        List<Employee> list = c == null || c.startsWith("All") ? controller.employees() : controller.byCategory(c);
        table.setItems(FXCollections.observableArrayList(list));
    }

    private void showDetails(Employee e) {
        if (e == null) {
            return;
        }
        FlowPane facts = new FlowPane(22, 10, Ui.info("Address", e.getAddress() + ", " + e.getCity()),
                Ui.info("Salary", Employee.format(e.getSalary())));
        for (Map.Entry<String, Double> a : e.allowances().entrySet()) {
            facts.getChildren().add(Ui.info(a.getKey(), Employee.format(a.getValue())));
        }
        facts.getChildren().addAll(Ui.info("Gross salary", Employee.format(e.grossSalary())),
                Ui.info("Net salary", Employee.format(e.netSalary())));
        details.getChildren().setAll(Ui.h3(e.getName() + "  ·  " + e.getCategory()), facts);
    }
}
