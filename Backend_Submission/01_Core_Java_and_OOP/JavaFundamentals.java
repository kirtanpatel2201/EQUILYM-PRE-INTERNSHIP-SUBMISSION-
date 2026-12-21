/**
 * Topic: Java Fundamentals
 * Sub-topics covered: JDK, JVM, JRE, variables, operators, loops, arrays, methods
 * Reference: https://dev.java/learn/
 * Duration: 3 Days
 *
 * Quick architecture notes (JDK vs JRE vs JVM):
 * - JVM (Java Virtual Machine): executes compiled bytecode (.class) on any OS ("Write Once, Run Anywhere").
 * - JRE (Java Runtime Environment): JVM + standard runtime libraries needed to run Java apps.
 * - JDK (Java Development Kit): JRE + development tools such as javac (compiler), jar, and javadoc.
 *   Note: Since Java 11+, Oracle/OpenJDK distribute a single JDK bundle rather than a standalone JRE.
 */
public class JavaFundamentals {

    // Class-level constant (static final) shared across all methods
    private static final double PASS_THRESHOLD = 40.0;

    public static void main(String[] args) {
        // 1. VARIABLES & PRIMITIVE DATA TYPES
        int studentBatch = 2026;
        long totalEnrolled = 1_250L;
        double attendancePercent = 87.5;
        char sectionGrade = 'A';
        boolean feePaid = true;
        String studentName = "Kirtan";

        System.out.println("Student: " + studentName + " | Batch: " + studentBatch
                + " | Enrolled: " + totalEnrolled + " | Grade: " + sectionGrade
                + " | Fee Paid: " + feePaid);

        // 2. OPERATORS (arithmetic, relational, logical, ternary)
        int labMarks = 42;
        int theoryMarks = 46;
        int totalMarks = labMarks + theoryMarks;
        boolean eligibleForCert = feePaid && attendancePercent >= 75.0 && totalMarks >= PASS_THRESHOLD;
        String statusLabel = eligibleForCert ? "Eligible" : "Pending Requirements";
        System.out.println("Total Marks: " + totalMarks + " -> Status: " + statusLabel);

        // 3. ARRAYS (single-dimensional and 2D array)
        double[] moduleScores = {78.5, 84.0, 91.5, 69.0, 88.0};
        String[] modules = {"Core Java", "MySQL", "Spring Boot", "JPA", "Kafka"};

        // 4. LOOPS (classic for, enhanced for-each, while, do-while)
        System.out.println("\n--- Module Scores (for loop) ---");
        for (int i = 0; i < modules.length; i++) {
            System.out.println(modules[i] + ": " + moduleScores[i]);
        }

        double average = calculateAverage(moduleScores);
        double highest = findHighest(moduleScores);
        System.out.printf("Average Score: %.2f | Highest Score: %.2f%n", average, highest);

        // while loop: count modules with score >= 80
        int idx = 0;
        int distinctionCount = 0;
        while (idx < moduleScores.length) {
            if (moduleScores[idx] >= 80.0) {
                distinctionCount++;
            }
            idx++;
        }
        System.out.println("Modules >= 80: " + distinctionCount);

        // do-while loop: runs at least once before checking condition
        int countdown = 3;
        do {
            System.out.println("Review check #" + countdown);
            countdown--;
        } while (countdown > 0);

        // 2D array example: weekly attendance (2 weeks x 3 days)
        int[][] attendanceMatrix = {
                {1, 1, 1},
                {1, 0, 1}
        };
        System.out.println("Days present in 2 weeks: " + countPresentDays(attendanceMatrix));

        // 5. METHOD OVERLOADING (same method name, different parameter lists)
        System.out.println(formatGreeting(studentName));
        System.out.println(formatGreeting(studentName, "Backend Track"));
    }

    // Reusable method to compute the average of a double array
    public static double calculateAverage(double[] scores) {
        if (scores == null || scores.length == 0) {
            return 0.0;
        }
        double sum = 0.0;
        for (double score : scores) {
            sum += score;
        }
        return sum / scores.length;
    }

    // Finds the maximum score in the array
    public static double findHighest(double[] scores) {
        if (scores == null || scores.length == 0) {
            throw new IllegalArgumentException("Scores array must not be empty");
        }
        double max = scores[0];
        for (int i = 1; i < scores.length; i++) {
            if (scores[i] > max) {
                max = scores[i];
            }
        }
        return max;
    }

    // Nested loops over a 2D array
    public static int countPresentDays(int[][] matrix) {
        int present = 0;
        for (int[] week : matrix) {
            for (int day : week) {
                if (day == 1) {
                    present++;
                }
            }
        }
        return present;
    }

    // Overloaded methods
    public static String formatGreeting(String name) {
        return "Hello, " + name + "!";
    }

    public static String formatGreeting(String name, String track) {
        return "Hello, " + name + "! Welcome to the " + track + ".";
    }
}
