/**
 * Topic: OOP Concepts
 * Sub-topics covered: Classes, objects, constructors, encapsulation, inheritance,
 *                     polymorphism, abstraction, interfaces
 * Reference: https://docs.oracle.com/javase/tutorial/java/concepts/
 * Duration: 4 Days
 *
 * Study notes:
 * - Encapsulation: keep fields private and validate updates through getters/setters or methods.
 * - Inheritance: reuse common state/behavior in a parent class ("is-a" relationship).
 * - Polymorphism: treat different subclasses through a shared parent/interface reference.
 * - Abstraction & Interfaces: separate what a component can do from how it does it.
 */
public class OopConcepts {

    // INTERFACE: contract for any staff member eligible for a performance bonus
    interface BonusEligible {
        double calculateBonus();

        default String bonusNote() {
            return "Bonus eligible based on annual review.";
        }
    }

    // ABSTRACT CLASS: shared base blueprint that cannot be instantiated directly
    static abstract class StaffMember {
        // Encapsulated private fields
        private final String staffId;
        private String fullName;
        private double baseMonthlySalary;

        // Constructor chaining using this(...)
        protected StaffMember(String staffId, String fullName) {
            this(staffId, fullName, 0.0);
        }

        protected StaffMember(String staffId, String fullName, double baseMonthlySalary) {
            if (staffId == null || staffId.isBlank()) {
                throw new IllegalArgumentException("Staff ID cannot be blank");
            }
            this.staffId = staffId;
            this.fullName = fullName;
            setBaseMonthlySalary(baseMonthlySalary);
        }

        public String getStaffId() {
            return staffId;
        }

        public String getFullName() {
            return fullName;
        }

        public void setFullName(String fullName) {
            if (fullName == null || fullName.isBlank()) {
                throw new IllegalArgumentException("Full name cannot be blank");
            }
            this.fullName = fullName;
        }

        public double getBaseMonthlySalary() {
            return baseMonthlySalary;
        }

        public void setBaseMonthlySalary(double baseMonthlySalary) {
            if (baseMonthlySalary < 0) {
                throw new IllegalArgumentException("Salary cannot be negative");
            }
            this.baseMonthlySalary = baseMonthlySalary;
        }

        // Abstract method: each subclass must provide its own implementation
        public abstract double calculateMonthlyPay();

        public String summary() {
            return staffId + " | " + fullName + " | Monthly Pay: "
                    + String.format("%.2f", calculateMonthlyPay());
        }
    }

    // INHERITANCE + INTERFACE IMPLEMENTATION
    static class FullTimeDoctor extends StaffMember implements BonusEligible {
        private final String specialization;
        private final double onCallAllowance;

        public FullTimeDoctor(String staffId, String fullName, double baseSalary,
                              String specialization, double onCallAllowance) {
            super(staffId, fullName, baseSalary);
            this.specialization = specialization;
            this.onCallAllowance = onCallAllowance;
        }

        public String getSpecialization() {
            return specialization;
        }

        @Override
        public double calculateMonthlyPay() {
            return getBaseMonthlySalary() + onCallAllowance;
        }

        @Override
        public double calculateBonus() {
            return getBaseMonthlySalary() * 0.15;
        }
    }

    static class VisitingConsultant extends StaffMember {
        private final int hoursWorked;
        private final double hourlyRate;

        public VisitingConsultant(String staffId, String fullName, int hoursWorked, double hourlyRate) {
            super(staffId, fullName, 0.0);
            this.hoursWorked = hoursWorked;
            this.hourlyRate = hourlyRate;
        }

        @Override
        public double calculateMonthlyPay() {
            return hoursWorked * hourlyRate;
        }
    }

    public static void main(String[] args) {
        // Creating objects from concrete subclasses
        FullTimeDoctor cardiologist = new FullTimeDoctor(
                "DOC-101", "Dr. Meera Desai", 95000.0, "Cardiology", 12000.0);
        VisitingConsultant therapist = new VisitingConsultant(
                "CON-204", "Dr. Rohan Kulkarni", 32, 1800.0);

        // Runtime POLYMORPHISM: same StaffMember array holds different subclass types
        StaffMember[] roster = {cardiologist, therapist};
        System.out.println("=== Hospital Staff Payroll ===");
        for (StaffMember member : roster) {
            System.out.println(member.summary());
            if (member instanceof BonusEligible eligible) {
                System.out.printf("   -> Annual Bonus: %.2f (%s)%n",
                        eligible.calculateBonus(), eligible.bonusNote());
            }
        }
        System.out.println("Doctor Specialization: " + cardiologist.getSpecialization());
    }
}
