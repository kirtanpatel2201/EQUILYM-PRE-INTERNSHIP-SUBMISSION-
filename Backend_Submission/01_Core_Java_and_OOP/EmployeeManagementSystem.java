import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * Topic: Java Practical Assignment
 * Description: Console-based Employee Management System using OOP
 * Reference: https://dev.java/learn/
 * Duration: 3 Days
 *
 * Design overview:
 * - Employee (abstract base class) encapsulates shared fields (id, name, department, baseSalary).
 * - PermanentEmployee and ContractEmployee override calculateSalary() polymorphically.
 * - EmployeeRegistry separates CRUD logic from the console menu loop.
 */
public class EmployeeManagementSystem {

    // 1. ABSTRACT BASE MODEL
    static abstract class Employee {
        private final int id;
        private String name;
        private String department;
        private double baseSalary;

        protected Employee(int id, String name, String department, double baseSalary) {
            this.id = id;
            this.name = name;
            this.department = department;
            this.baseSalary = baseSalary;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDepartment() {
            return department;
        }

        public void setDepartment(String department) {
            this.department = department;
        }

        public double getBaseSalary() {
            return baseSalary;
        }

        public void setBaseSalary(double baseSalary) {
            if (baseSalary < 0) {
                throw new IllegalArgumentException("Salary cannot be negative");
            }
            this.baseSalary = baseSalary;
        }

        public abstract double calculateSalary();

        public abstract String getType();

        @Override
        public String toString() {
            return String.format("[%d] %-16s | %-12s | %-10s | Net Pay: %.2f",
                    id, name, department, getType(), calculateSalary());
        }
    }

    // 2. SUBCLASSES
    static class PermanentEmployee extends Employee {
        private final double bonus;

        public PermanentEmployee(int id, String name, String department, double baseSalary, double bonus) {
            super(id, name, department, baseSalary);
            this.bonus = bonus;
        }

        @Override
        public double calculateSalary() {
            return getBaseSalary() + bonus;
        }

        @Override
        public String getType() {
            return "Permanent";
        }
    }

    static class ContractEmployee extends Employee {
        private final int hoursWorked;
        private final double hourlyRate;

        public ContractEmployee(int id, String name, String department, int hoursWorked, double hourlyRate) {
            super(id, name, department, 0.0);
            this.hoursWorked = hoursWorked;
            this.hourlyRate = hourlyRate;
        }

        @Override
        public double calculateSalary() {
            return hoursWorked * hourlyRate;
        }

        @Override
        public String getType() {
            return "Contract";
        }
    }

    // 3. SERVICE / REGISTRY CLASS (keeps data operations separate from console I/O)
    static class EmployeeRegistry {
        private final List<Employee> employees = new ArrayList<>();
        private int nextId = 1;

        public Employee addPermanent(String name, String department, double baseSalary, double bonus) {
            Employee emp = new PermanentEmployee(nextId++, name, department, baseSalary, bonus);
            employees.add(emp);
            return emp;
        }

        public Employee addContract(String name, String department, int hours, double rate) {
            Employee emp = new ContractEmployee(nextId++, name, department, hours, rate);
            employees.add(emp);
            return emp;
        }

        public List<Employee> findAll() {
            return List.copyOf(employees);
        }

        public Optional<Employee> findById(int id) {
            return employees.stream().filter(emp -> emp.getId() == id).findFirst();
        }

        public boolean updateDepartment(int id, String newDepartment) {
            Optional<Employee> match = findById(id);
            if (match.isPresent()) {
                match.get().setDepartment(newDepartment);
                return true;
            }
            return false;
        }

        public boolean removeById(int id) {
            return employees.removeIf(emp -> emp.getId() == id);
        }

        public double totalMonthlyPayroll() {
            return employees.stream().mapToDouble(Employee::calculateSalary).sum();
        }
    }

    // 4. CONSOLE MENU
    public static void main(String[] args) {
        EmployeeRegistry registry = new EmployeeRegistry();
        // Seed two sample records so "List Employees" shows output immediately
        registry.addPermanent("Aarav Patel", "Engineering", 55000.0, 5000.0);
        registry.addContract("Neha Sharma", "QA", 120, 450.0);

        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printMenu();
                int choice = readInt(scanner, "Choose an option: ");

                switch (choice) {
                    case 1 -> addPermanentFlow(scanner, registry);
                    case 2 -> addContractFlow(scanner, registry);
                    case 3 -> listEmployees(registry);
                    case 4 -> updateDepartmentFlow(scanner, registry);
                    case 5 -> deleteEmployeeFlow(scanner, registry);
                    case 6 -> System.out.printf("Total Monthly Payroll: %.2f%n", registry.totalMonthlyPayroll());
                    case 0 -> {
                        System.out.println("Exiting Employee Management System.");
                        running = false;
                    }
                    default -> System.out.println("Invalid option. Please try again.");
                }
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n=== Employee Management System ===");
        System.out.println("1. Add Permanent Employee");
        System.out.println("2. Add Contract Employee");
        System.out.println("3. List All Employees");
        System.out.println("4. Update Employee Department");
        System.out.println("5. Delete Employee");
        System.out.println("6. Show Total Monthly Payroll");
        System.out.println("0. Exit");
    }

    private static void addPermanentFlow(Scanner scanner, EmployeeRegistry registry) {
        System.out.print("Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Department: ");
        String dept = scanner.nextLine().trim();
        double salary = readDouble(scanner, "Base Salary: ");
        double bonus = readDouble(scanner, "Monthly Bonus: ");
        Employee created = registry.addPermanent(name, dept, salary, bonus);
        System.out.println("Added: " + created);
    }

    private static void addContractFlow(Scanner scanner, EmployeeRegistry registry) {
        System.out.print("Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Department: ");
        String dept = scanner.nextLine().trim();
        int hours = readInt(scanner, "Hours Worked: ");
        double rate = readDouble(scanner, "Hourly Rate: ");
        Employee created = registry.addContract(name, dept, hours, rate);
        System.out.println("Added: " + created);
    }

    private static void listEmployees(EmployeeRegistry registry) {
        List<Employee> list = registry.findAll();
        if (list.isEmpty()) {
            System.out.println("No employees found.");
            return;
        }
        list.forEach(System.out::println);
    }

    private static void updateDepartmentFlow(Scanner scanner, EmployeeRegistry registry) {
        int id = readInt(scanner, "Employee ID: ");
        System.out.print("New Department: ");
        String dept = scanner.nextLine().trim();
        if (registry.updateDepartment(id, dept)) {
            System.out.println("Department updated.");
        } else {
            System.out.println("Employee ID " + id + " not found.");
        }
    }

    private static void deleteEmployeeFlow(Scanner scanner, EmployeeRegistry registry) {
        int id = readInt(scanner, "Employee ID to delete: ");
        if (registry.removeById(id)) {
            System.out.println("Employee removed.");
        } else {
            System.out.println("Employee ID " + id + " not found.");
        }
    }

    private static int readInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException ex) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private static double readDouble(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Double.parseDouble(line);
            } catch (NumberFormatException ex) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
}
