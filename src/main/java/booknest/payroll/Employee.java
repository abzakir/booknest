package booknest.payroll;

import java.util.LinkedHashMap;
import java.util.Map;

// Parent class for all employees of the library
public abstract class Employee {

    protected int empno;
    protected String name;
    protected String address;
    protected String city;
    protected double salary;
    protected String jobtitle;

    public Employee(int empno, String name, String address, String city,
                    double salary, String jobtitle) {
        this.empno = empno;
        this.name = name;
        this.address = address;
        this.city = city;
        this.salary = salary;
        this.jobtitle = jobtitle;
    }

    // every category has to give its own version of these
    public abstract String getCategory();

    public abstract double grossSalary();

    // by default there is no deduction, so net = gross
    public double netSalary() {
        return grossSalary();
    }

    // child classes override this to print their own attributes
    public void showAllowances() {
    }

    // child classes override this to list their own allowances and deductions (used by the JavaFX screen)
    public Map<String, Double> allowances() {
        return new LinkedHashMap<>();
    }

    public void display() {
        System.out.println("Employee No: " + empno);
        System.out.println("Employee name: " + name);
        System.out.println("Job Title: " + jobtitle);
        System.out.println("Address: " + address + ", " + city);
        System.out.println("Salary: " + format(salary));
        showAllowances();
        System.out.println("Gross Salary: " + format(grossSalary()));
        System.out.println("Net Salary: " + format(netSalary()));
    }

    public static String format(double amount) {
        return String.format("%,.0f", amount);
    }

    public int getEmpno() {
        return empno;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public double getSalary() {
        return salary;
    }

    public String getJobtitle() {
        return jobtitle;
    }
}
