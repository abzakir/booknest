package booknest.payroll;

import java.util.ArrayList;
import java.util.Scanner;

// Payroll module of BookNest (console version from Part 3; the JavaFX version is ui.PayrollUI)
public class PayrollMenu {

    static Scanner sc = new Scanner(System.in);
    static ArrayList<Employee> employees = new ArrayList<>();

    public static void main(String[] args) {
        int choice;
        do {
            System.out.println("\n===== BookNest Payroll =====");
            System.out.println("1. Add Faculty");
            System.out.println("2. Add Staff");
            System.out.println("3. Add Research Assistant");
            System.out.println("4. Display All Employees");
            System.out.println("0. Exit");
            System.out.print("Enter choice: ");
            choice = Integer.parseInt(sc.nextLine());
            switch (choice) {
                case 1:
                    addFaculty();
                    break;
                case 2:
                    addStaff();
                    break;
                case 3:
                    addResearchAssistant();
                    break;
                case 4:
                    displayAll();
                    break;
                case 0:
                    System.out.println("Exiting payroll...");
                    break;
                default:
                    System.out.println("Invalid choice");
            }
        } while (choice != 0);
    }

    static void addFaculty() {
        System.out.println("\n--- Enter Faculty Details ---");
        int empno = readInt("Employee No: ");
        String name = readText("Name: ");
        String address = readText("Address: ");
        String city = readText("City: ");
        double salary = readNumber("Salary: ");
        String jobtitle = readText("Job Title: ");
        double tax = readNumber("Tax: ");
        double medical = readMedical();
        double pension = readNumber("Pension: ");
        double research = readNumber("Research Allowance: ");
        employees.add(new Faculty(empno, name, address, city, salary, jobtitle,
                tax, medical, pension, research));
        System.out.println("Faculty added.");
    }

    static void addStaff() {
        System.out.println("\n--- Enter Staff Details ---");
        int empno = readInt("Employee No: ");
        String name = readText("Name: ");
        String address = readText("Address: ");
        String city = readText("City: ");
        double salary = readNumber("Salary: ");
        String jobtitle = readText("Job Title: ");
        double tax = readNumber("Tax: ");
        double medical = readMedical();
        double pension = readNumber("Pension: ");
        employees.add(new Staff(empno, name, address, city, salary, jobtitle,
                tax, medical, pension));
        System.out.println("Staff added. Bonus of 40,000 is added automatically.");
    }

    static void addResearchAssistant() {
        System.out.println("\n--- Enter Research Assistant Details ---");
        int empno = readInt("Employee No: ");
        String name = readText("Name: ");
        String address = readText("Address: ");
        String city = readText("City: ");
        double salary = readNumber("Salary: ");
        String jobtitle = readText("Job Title: ");
        double fund = readNumber("Research Fund: ");
        double overtime = readNumber("Overtime: ");
        employees.add(new ResearchAssistant(empno, name, address, city, salary,
                jobtitle, fund, overtime));
        System.out.println("Research Assistant added.");
    }

    // prints employees category wise, display() works for every type
    static void displayAll() {
        if (employees.size() == 0) {
            System.out.println("No employees added yet.");
            return;
        }
        String[] categories = {"Faculty", "Staff", "Research Assistant"};
        for (String cat : categories) {
            boolean first = true;
            for (Employee e : employees) {
                if (e.getCategory().equals(cat)) {
                    if (first) {
                        System.out.println("\nCategory: " + cat);
                        first = false;
                    }
                    e.display();
                    System.out.println("------------------------------------");
                }
            }
        }
    }

    // medical allowance can not be more than 115,000 per year
    static double readMedical() {
        double medical = readNumber("Medical Allowance: ");
        while (medical > Faculty.MAX_MEDICAL) {
            System.out.println("Medical allowance can not be more than 115,000.");
            medical = readNumber("Medical Allowance: ");
        }
        return medical;
    }

    static String readText(String msg) {
        System.out.print(msg);
        return sc.nextLine();
    }

    static int readInt(String msg) {
        System.out.print(msg);
        return Integer.parseInt(sc.nextLine());
    }

    static double readNumber(String msg) {
        System.out.print(msg);
        return Double.parseDouble(sc.nextLine());
    }
}
