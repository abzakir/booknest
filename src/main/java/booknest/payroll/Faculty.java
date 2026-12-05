package booknest.payroll;

import java.util.LinkedHashMap;
import java.util.Map;

public class Faculty extends Employee {

    public static final double MAX_MEDICAL = 115000;

    private double tax;
    private double medical_allowance;
    private double pension;
    private double research_allowance;

    public Faculty(int empno, String name, String address, String city,
                   double salary, String jobtitle, double tax,
                   double medical_allowance, double pension,
                   double research_allowance) {
        super(empno, name, address, city, salary, jobtitle);
        this.tax = tax;
        this.pension = pension;
        this.research_allowance = research_allowance;
        if (medical_allowance > MAX_MEDICAL) {
            this.medical_allowance = MAX_MEDICAL;
        } else {
            this.medical_allowance = medical_allowance;
        }
    }

    @Override
    public String getCategory() {
        return "Faculty";
    }

    @Override
    public double grossSalary() {
        return salary + medical_allowance + research_allowance;
    }

    @Override
    public double netSalary() {
        return grossSalary() - tax - pension;
    }

    @Override
    public void showAllowances() {
        System.out.println("Medical Allowance: " + format(medical_allowance));
        System.out.println("Research Allowance: " + format(research_allowance));
        System.out.println("Tax: " + format(tax));
        System.out.println("Pension: " + format(pension));
    }

    @Override
    public Map<String, Double> allowances() {
        Map<String, Double> map = new LinkedHashMap<>();
        map.put("Medical Allowance", medical_allowance);
        map.put("Research Allowance", research_allowance);
        map.put("Tax", tax);
        map.put("Pension", pension);
        return map;
    }
}
