import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Topic: Collections Framework
 * Sub-topics covered: List, Set, Map, generics and iteration
 * Reference: https://dev.java/learn/api/collections-framework/
 * Duration: 2 Days
 *
 * Quick guide to choosing the right collection:
 * - List (ArrayList): ordered, allows duplicates, fast index lookup.
 * - Set (HashSet / TreeSet): stores unique elements; TreeSet also keeps them sorted.
 * - Map (HashMap / LinkedHashMap): key-value pairs; LinkedHashMap preserves insertion order.
 */
public class CollectionsFramework {

    // Generic helper method: works safely with any element type T
    public static <T> void printCollection(String label, Iterable<T> items) {
        System.out.println("\n--- " + label + " ---");
        for (T item : items) {
            System.out.println("  " + item);
        }
    }

    // Generic utility class storing an immutable key-value pair
    record Pair<K, V>(K key, V value) {
    }

    public static void main(String[] args) {
        // 1. LIST: ordered sequence allowing duplicate entries
        List<String> appointmentQueue = new ArrayList<>();
        appointmentQueue.add("PAT-101");
        appointmentQueue.add("PAT-102");
        appointmentQueue.add("PAT-101"); // duplicates allowed in List
        appointmentQueue.add("PAT-103");
        appointmentQueue.sort(Comparator.naturalOrder());
        printCollection("Sorted Appointment Queue (List)", appointmentQueue);

        // 2. SET: automatically removes duplicates
        Set<String> uniquePatients = new HashSet<>(appointmentQueue);
        printCollection("Unique Patients (HashSet)", uniquePatients);

        Set<String> sortedDepartments = new TreeSet<>(
                Set.of("Orthopedics", "Cardiology", "Neurology", "Dermatology"));
        printCollection("Sorted Departments (TreeSet)", sortedDepartments);

        // 3. MAP: key-value lookup (doctor -> patient count)
        Map<String, Integer> doctorLoad = new LinkedHashMap<>();
        doctorLoad.put("Dr. Desai", 14);
        doctorLoad.put("Dr. Verma", 9);
        doctorLoad.put("Dr. Nair", 11);

        // Compute/update safely using merge()
        doctorLoad.merge("Dr. Verma", 2, Integer::sum);

        System.out.println("\n--- Doctor Load (Map iteration via entrySet) ---");
        for (Map.Entry<String, Integer> entry : doctorLoad.entrySet()) {
            System.out.println("  " + entry.getKey() + " -> " + entry.getValue() + " patients");
        }

        // Group patient IDs by department using Map<String, List<String>>
        Map<String, List<String>> deptMap = new HashMap<>();
        deptMap.computeIfAbsent("Cardiology", k -> new ArrayList<>()).add("PAT-101");
        deptMap.computeIfAbsent("Cardiology", k -> new ArrayList<>()).add("PAT-104");
        deptMap.computeIfAbsent("Neurology", k -> new ArrayList<>()).add("PAT-102");
        System.out.println("\nGrouped by department: " + deptMap);

        // 4. SAFE REMOVAL WHILE ITERATING (using Iterator.remove to avoid ConcurrentModificationException)
        Iterator<String> iterator = appointmentQueue.iterator();
        while (iterator.hasNext()) {
            if ("PAT-102".equals(iterator.next())) {
                iterator.remove();
            }
        }
        printCollection("After safe Iterator removal of PAT-102", appointmentQueue);

        // 5. GENERIC PAIR DEMO
        Pair<String, Integer> topDept = new Pair<>("Cardiology", deptMap.get("Cardiology").size());
        System.out.println("\nTop Dept Pair: " + topDept.key() + " (" + topDept.value() + ")");
    }
}
