package booknest.bl.controller;

import booknest.bl.exception.ValidationException;
import booknest.payroll.Employee;
import booknest.payroll.Faculty;
import booknest.payroll.ResearchAssistant;
import booknest.payroll.Staff;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Payroll module (Part 3 of our H-2 submission) behind the Administrator's Payroll screen.
 * Like the console PayrollMenu, the employees are kept in one ArrayList&lt;Employee&gt; for the
 * running session; polymorphism decides each employee's gross and net salary.
 */
public class PayrollController {

    public static final String[] CATEGORIES = {"Faculty", "Staff", "Research Assistant"};

    private static final List<Employee> EMPLOYEES = new ArrayList<>();

    static {
        EMPLOYEES.add(new Faculty(101, "Dr. Hina Farooq", "House 12, F-8/3", "Islamabad", 1_800_000,
                "Associate Professor", 210_000, 110_000, 90_000, 150_000));
        EMPLOYEES.add(new Faculty(102, "Dr. Kamran Shah", "Street 4, G-10/2", "Islamabad", 1_500_000,
                "Assistant Professor", 160_000, 95_000, 75_000, 120_000));
        EMPLOYEES.add(new Staff(201, "Ayesha Khan", "Flat 7, I-8 Markaz", "Islamabad", 900_000,
                "Librarian", 45_000, 80_000, 40_000));
        EMPLOYEES.add(new Staff(202, "Dr. Sana Malik", "House 3, E-11/4", "Islamabad", 1_300_000,
                "Library Administrator", 120_000, 100_000, 65_000));
        EMPLOYEES.add(new ResearchAssistant(301, "Hamza Iqbal", "Hostel 2, FAST", "Islamabad", 480_000,
                "Research Assistant", 60_000, 24_000));
    }

    public List<Employee> employees() {
        return Collections.unmodifiableList(EMPLOYEES);
    }

    /** Employees of one category, as option 4 of the console menu prints them. */
    public List<Employee> byCategory(String category) {
        List<Employee> list = new ArrayList<>();
        for (Employee e : EMPLOYEES) {
            if (e.getCategory().equals(category)) {
                list.add(e);
            }
        }
        return list;
    }

    public Employee addFaculty(int empno, String name, String address, String city, double salary, String jobtitle,
                               double tax, double medical, double pension, double research) throws ValidationException {
        checkCommon(empno, name, address, city, salary, jobtitle);
        checkMedical(medical);
        checkNotNegative(tax, pension, research);
        return add(new Faculty(empno, name.trim(), address.trim(), city.trim(), salary, jobtitle.trim(),
                tax, medical, pension, research));
    }

    public Employee addStaff(int empno, String name, String address, String city, double salary, String jobtitle,
                             double tax, double medical, double pension) throws ValidationException {
        checkCommon(empno, name, address, city, salary, jobtitle);
        checkMedical(medical);
        checkNotNegative(tax, pension);
        return add(new Staff(empno, name.trim(), address.trim(), city.trim(), salary, jobtitle.trim(),
                tax, medical, pension));
    }

    public Employee addResearchAssistant(int empno, String name, String address, String city, double salary,
                                         String jobtitle, double fund, double overtime) throws ValidationException {
        checkCommon(empno, name, address, city, salary, jobtitle);
        checkNotNegative(fund, overtime);
        return add(new ResearchAssistant(empno, name.trim(), address.trim(), city.trim(), salary, jobtitle.trim(),
                fund, overtime));
    }

    private Employee add(Employee e) {
        EMPLOYEES.add(e);
        return e;
    }

    private void checkCommon(int empno, String name, String address, String city, double salary, String jobtitle)
            throws ValidationException {
        if (empno <= 0) {
            throw new ValidationException("Employee No must be a positive number.");
        }
        for (Employee e : EMPLOYEES) {
            if (e.getEmpno() == empno) {
                throw new ValidationException("Employee No " + empno + " is already used by " + e.getName() + ".");
            }
        }
        if (isBlank(name) || isBlank(address) || isBlank(city) || isBlank(jobtitle)) {
            throw new ValidationException("Name, address, city and job title are required.");
        }
        if (salary <= 0) {
            throw new ValidationException("Salary must be greater than zero.");
        }
    }

    /** Medical allowance can not be more than 115,000 per year (rule from the problem statement). */
    private void checkMedical(double medical) throws ValidationException {
        if (medical < 0) {
            throw new ValidationException("Medical allowance cannot be negative.");
        }
        if (medical > Faculty.MAX_MEDICAL) {
            throw new ValidationException("Medical allowance can not be more than 115,000.");
        }
    }

    private void checkNotNegative(double... values) throws ValidationException {
        for (double v : values) {
            if (v < 0) {
                throw new ValidationException("Amounts cannot be negative.");
            }
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
