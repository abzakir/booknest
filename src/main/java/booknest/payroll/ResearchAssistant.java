package booknest.payroll;

import java.util.LinkedHashMap;
import java.util.Map;

public class ResearchAssistant extends Employee {

    private double research_fund;
    private double overtime;

    public ResearchAssistant(int empno, String name, String address, String city,
                             double salary, String jobtitle,
                             double research_fund, double overtime) {
        super(empno, name, address, city, salary, jobtitle);
        this.research_fund = research_fund;
        this.overtime = overtime;
    }

    @Override
    public String getCategory() {
        return "Research Assistant";
    }

    @Override
    public double grossSalary() {
        return salary + research_fund + overtime;
    }

    // netSalary() is not overridden because there is no tax or pension here

    @Override
    public void showAllowances() {
        System.out.println("Research Fund: " + format(research_fund));
        System.out.println("Overtime: " + format(overtime));
    }

    @Override
    public Map<String, Double> allowances() {
        Map<String, Double> map = new LinkedHashMap<>();
        map.put("Research Fund", research_fund);
        map.put("Overtime", overtime);
        return map;
    }
}
