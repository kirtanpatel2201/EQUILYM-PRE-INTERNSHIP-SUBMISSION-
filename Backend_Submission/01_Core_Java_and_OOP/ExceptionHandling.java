import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;

/**
 * Topic: Exception Handling
 * Sub-topics covered: Checked/unchecked and custom exceptions
 * Reference: https://dev.java/learn/exceptions/
 * Duration: 1 Day
 *
 * Study notes:
 * - Checked exceptions (extend Exception): compiler requires try-catch or `throws` (e.g. IOException).
 * - Unchecked exceptions (extend RuntimeException): represent programming or validation issues.
 * - Custom exceptions make business errors readable instead of returning magic numbers or null.
 * - Always use try-with-resources for Closeable streams so resources close even when errors occur.
 */
public class ExceptionHandling {

    // 1. CUSTOM CHECKED EXCEPTION (caller must handle or declare `throws`)
    static class AppointmentFileException extends Exception {
        public AppointmentFileException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    // 2. CUSTOM UNCHECKED EXCEPTION (domain rule violation)
    static class InvalidPatientAgeException extends RuntimeException {
        private final int invalidAge;

        public InvalidPatientAgeException(int invalidAge) {
            super("Patient age must be between 0 and 120. Received: " + invalidAge);
            this.invalidAge = invalidAge;
        }

        public int getInvalidAge() {
            return invalidAge;
        }
    }

    // Method that throws an unchecked custom exception
    public static void validatePatientAge(int age) {
        if (age < 0 || age > 120) {
            throw new InvalidPatientAgeException(age);
        }
        System.out.println("Patient age validated: " + age);
    }

    // Method that demonstrates try-with-resources and wrapping a checked IOException
    public static int countLines(String content) throws AppointmentFileException {
        try (BufferedReader reader = new BufferedReader(new StringReader(content))) {
            int count = 0;
            while (reader.readLine() != null) {
                count++;
            }
            return count;
        } catch (IOException ex) {
            throw new AppointmentFileException("Failed to read appointment notes", ex);
        }
    }

    public static void main(String[] args) {
        // Case A: catching custom unchecked exception
        try {
            validatePatientAge(29);
            validatePatientAge(-5);
        } catch (InvalidPatientAgeException ex) {
            System.out.println("Validation error (" + ex.getInvalidAge() + "): " + ex.getMessage());
        } finally {
            System.out.println("Finally block always runs for cleanup/logging.");
        }

        // Case B: catching custom checked exception + multi-catch example
        try {
            int lines = countLines("PAT-101,Dr. Desai\nPAT-102,Dr. Verma\n");
            System.out.println("Appointment records read: " + lines);

            int parsed = Integer.parseInt("NOT_A_NUMBER");
            System.out.println("Parsed: " + parsed);
        } catch (AppointmentFileException ex) {
            System.out.println("File error: " + ex.getMessage());
        } catch (NumberFormatException | ArithmeticException ex) {
            System.out.println("Input conversion error: " + ex.getMessage());
        }
    }
}
