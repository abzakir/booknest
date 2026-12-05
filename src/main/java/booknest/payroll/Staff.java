package booknest.payroll;

import java.util.LinkedHashMap;
import java.util.Map;

// Librarian and Library Administrator are paid in this category
public class Staff extends Employee {

    public static final double MAX_MEDICAL = 115000;
    public static final double BONUS = 40000;

    private double tax;
    private double medical_allowance;
    private double pension;
    private double bonus;

    public Staff(int empno, String name, String address, String city,
                 double salary, String jobtitle, double tax,
                 double medical_allowance, double pension) {
        super(empno, name, address, city, salary, jobtitle);
        this.tax = tax;
        this.pension = pension;
        this.bonus = BONUS;
        if (medical_allowance > MAX_MEDICAL) {
            this.medical_allowance = MAX_MEDICAL;
        } else {
            this.medical_allowance = medical_allowance;
        }
    }

    @Override
    public String getCategory() {
        return "Staff";
    }

    @Override
    public double grossSalary() {
        return salary + medical_allowance + bonus;
    }

    @Override
    public double netSalary() {
        return grossSalary() - tax - pension;
    }

    @Override
    public void showAllowances() {
        System.out.println("Medical Allowance: " + format(medical_allowance));
        System.out.println("Bonus: " + format(bonus));
        System.out.println("Tax: " + format(tax));
        System.out.println("Pension: " + format(pension));
    }

    @Override
    public Map<String, Double> allowances() {
        Map<String, Double> map = new LinkedHashMap<>();
        map.put("Medical Allowance", medical_allowance);
        map.put("Bonus", bonus);
        map.put("Tax", tax);
        map.put("Pension", pension);
        return map;
    }
}
