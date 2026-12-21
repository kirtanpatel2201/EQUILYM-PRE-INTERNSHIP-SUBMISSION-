import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Topic: Java 8–21 Features
 * Sub-topics covered: Lambda, streams, Optional, records and modern Java
 * Reference: https://dev.java/learn/api/streams/
 * Duration: 2 Days
 *
 * Highlights covered:
 * - Records (Java 16+): concise immutable data carriers with equals/hashCode/toString generated.
 * - Lambdas & Streams (Java 8+): declarative filter, map, sort, groupingBy pipelines.
 * - Optional (Java 8+): explicit handling for values that might be absent instead of null checks.
 * - Pattern matching for switch & text blocks (Java 17–21).
 */
public class Java8To21Features {

    // 1. RECORD (immutable DTO with compact constructor validation)
    record PatientRecord(int id, String name, String department, int age, boolean insured) {
        PatientRecord {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Patient name is required");
            }
            if (age < 0) {
                throw new IllegalArgumentException("Age cannot be negative");
            }
        }
    }

    // 2. SEALED INTERFACE (Java 17+): restricts which types can represent notification channels
    sealed interface Notification permits EmailNotification, SmsNotification {
    }

    record EmailNotification(String email, String subject) implements Notification {
    }

    record SmsNotification(String phone, String text) implements Notification {
    }

    // Pattern matching for switch (Java 21)
    public static String describeNotification(Notification notification) {
        return switch (notification) {
            case EmailNotification e -> "Email to " + e.email() + " [" + e.subject() + "]";
            case SmsNotification s -> "SMS to " + s.phone() + ": " + s.text();
        };
    }

    public static Optional<PatientRecord> findOldestInDepartment(List<PatientRecord> patients, String dept) {
        return patients.stream()
                .filter(p -> p.department().equalsIgnoreCase(dept))
                .max((a, b) -> Integer.compare(a.age(), b.age()));
    }

    public static void main(String[] args) {
        List<PatientRecord> patients = List.of(
                new PatientRecord(1, "Aarav", "Cardiology", 52, true),
                new PatientRecord(2, "Diya", "Neurology", 28, false),
                new PatientRecord(3, "Rohan", "Cardiology", 64, true),
                new PatientRecord(4, "Isha", "Orthopedics", 35, true)
        );

        // 3. STREAMS + LAMBDAS: insured patient names in uppercase, sorted
        List<String> insuredNames = patients.stream()
                .filter(PatientRecord::insured)
                .map(p -> p.name().toUpperCase())
                .sorted()
                .toList(); // Java 16+
        System.out.println("Insured Patients: " + insuredNames);

        // Grouping by department
        Map<String, List<PatientRecord>> byDepartment = patients.stream()
                .collect(Collectors.groupingBy(PatientRecord::department));
        byDepartment.forEach((dept, group) ->
                System.out.println(dept + " -> " + group.size() + " patient(s)"));

        // 4. OPTIONAL: safe lookup without NullPointerException
        Optional<PatientRecord> oldestCardio = findOldestInDepartment(patients, "Cardiology");
        System.out.println("Oldest in Cardiology: " + oldestCardio.map(PatientRecord::name).orElse("None"));

        Optional<PatientRecord> oldestDental = findOldestInDepartment(patients, "Dental");
        System.out.println("Oldest in Dental: " + oldestDental.map(PatientRecord::name).orElse("None"));

        // 5. SEALED TYPES + PATTERN MATCHING SWITCH
        Notification email = new EmailNotification("aarav@example.com", "Appointment Confirmed");
        Notification sms = new SmsNotification("+91-9876543210", "Reminder: Visit at 10:30 AM");
        System.out.println(describeNotification(email));
        System.out.println(describeNotification(sms));

        // 6. TEXT BLOCK (Java 15+)
        String summaryTemplate = """
                --- Clinic Snapshot ---
                Total Patients : %d
                Insured Count  : %d
                """.formatted(patients.size(), insuredNames.size());
        System.out.print(summaryTemplate);
    }
}
