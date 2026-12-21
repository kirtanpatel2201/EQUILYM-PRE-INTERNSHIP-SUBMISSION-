# Core Java & OOP — Comprehensive Study Guide

**Folder:** `Backend_Submission/01_Core_Java_and_OOP`  
**Total Planned Duration:** 10 Days (with individual sub-topic breakdowns below)

| File | Topic | Key Reference | Duration |
| :--- | :--- | :--- | :---: |
| `JavaFundamentals.java` | Java Fundamentals | https://dev.java/learn/ | 3 Days |
| `OopConcepts.java` | OOP Concepts | https://docs.oracle.com/javase/tutorial/java/concepts/ | 4 Days |
| `EmployeeManagementSystem.java` | Java Practical Assignment | https://dev.java/learn/ | 3 Days |
| `CollectionsFramework.java` | Collections Framework | https://dev.java/learn/api/collections-framework/ | 2 Days |
| `ExceptionHandling.java` | Exception Handling | https://dev.java/learn/exceptions/ | 1 Day |
| `Java8To21Features.java` | Java 8–21 Features | https://dev.java/learn/api/streams/ | 2 Days |

---

## 1. Java Fundamentals (`JavaFundamentals.java`)

### 1.1 How Java Runs: JDK, JRE, and JVM
Understanding how a `.java` file turns into a running process is one of the first things interviewers ask:

```text
  JavaFundamentals.java (source code)
            |
            v   [javac — included in JDK]
  JavaFundamentals.class (platform-independent bytecode)
            |
            v   [java — runs on JVM + runtime libraries]
  Machine instructions (Windows / Linux / macOS)
```

- **JVM (Java Virtual Machine):** Executes `.class` bytecode, verifies bytecode safety, manages memory (Stack vs. Heap), runs the Garbage Collector (GC), and optimizes hot paths via JIT (Just-In-Time) compilation.
- **JRE (Java Runtime Environment):** JVM + the standard Java class libraries (`java.lang`, `java.util`, `java.io`, etc.) required to *run* a Java program.
- **JDK (Java Development Kit):** JRE + developer tooling (`javac`, `jar`, `javadoc`, `jdb`, `jshell`). Since Java 11+, Oracle/OpenJDK ship a single JDK download instead of separate standalone JRE packages.

### 1.2 Stack vs. Heap (Mental Model)
- **Stack:** Stores method call frames, local primitive variables (`int`, `double`, `boolean`), and *references* (pointers) to objects. Fast, automatic cleanup when a method returns.
- **Heap:** Stores actual object instances (`new String(...)`, arrays, `Employee` objects). Managed automatically by the Garbage Collector.

### 1.3 Variables, Data Types & Constants
In `JavaFundamentals.java`, we separate:
- **Primitives** (`int`, `long`, `double`, `char`, `boolean`) — hold values directly; cannot be `null`.
- **Reference types** (`String`, arrays like `double[]`) — hold references to heap objects; can be `null`.
- **Constants** (`private static final double PASS_THRESHOLD = 40.0;`) — immutable class-level values using `UPPER_SNAKE_CASE`.
- **Readable numeric literals** (`1_250L`) — underscores are ignored by the compiler and make big numbers easier to scan.

### 1.4 Operators, Loops & Arrays
- **Operators covered:** arithmetic (`+`), relational (`>=`), short-circuit logical (`&&` stops evaluating right side if left is `false`), and ternary (`eligibleForCert ? "Eligible" : "Pending Requirements"`).
- **Choosing the right loop:**
  - Classic `for (int i = 0; i < n; i++)`: when you need the index (e.g., walking two parallel arrays `modules[i]` and `moduleScores[i]`).
  - Enhanced `for-each`: cleanest when reading every element without modifying structure.
  - `while`: when iteration depends on a dynamic condition.
  - `do-while`: guarantees the loop body executes **at least once** before checking the condition.
- **Arrays:** fixed-size contiguous structures. Always guard against `null` or `length == 0` before computing averages or accessing `scores[0]`.
- **2D Arrays (`int[][]`):** Java stores them as arrays of arrays, traversed cleanly with nested loops (`countPresentDays`).

### 1.5 Methods & Compile-Time Polymorphism (Overloading)
- `calculateAverage`, `findHighest`, and `countPresentDays` each do **one clear job**.
- **Method overloading:** `formatGreeting(String name)` and `formatGreeting(String name, String track)` share the same name with different parameter lists. The compiler picks the exact match at **compile time** based on argument types/count.
- Note: return type *alone* does not overload a method.

### 1.6 Common Beginner Mistakes
- Integer division truncation (`5 / 2` gives `2`, not `2.5` — cast one side to `double`).
- Off-by-one errors (`i <= arr.length` throws `ArrayIndexOutOfBoundsException`).
- Comparing strings with `==` (compares memory addresses) instead of `.equals(...)` (compares characters).

---

## 2. OOP Concepts (`OopConcepts.java`)

### 2.1 The Four Pillars + How Our Code Demonstrates Them

| Pillar | What It Means | Where to See It in `OopConcepts.java` |
| :--- | :--- | :--- |
| **Encapsulation** | Hide internal state (`private`) and enforce invariants via methods/setters. | `StaffMember` rejects blank `staffId`/`fullName` and negative `baseMonthlySalary`. |
| **Inheritance** | Reuse shared structure/behavior in a parent class (*is-a* relationship). | `FullTimeDoctor` and `VisitingConsultant` extend `StaffMember`. |
| **Polymorphism** | Interact with subclasses through a shared parent/interface reference. | `StaffMember[] roster` calls `member.calculateMonthlyPay()`, dispatching to each subclass at runtime. |
| **Abstraction** | Expose essential contract while hiding implementation details. | `abstract class StaffMember` + `abstract double calculateMonthlyPay()` and `interface BonusEligible`. |

### 2.2 Abstract Class vs. Interface — When to Use Which?
- Use an **`abstract class`** when subclasses share **identity and state** (fields like `staffId`, `fullName`, `baseMonthlySalary`, constructors, and shared template logic like `summary()`).
- Use an **`interface`** when unrelated or selective classes share a **capability** (like `BonusEligible`). Here, `FullTimeDoctor` implements `BonusEligible`, while `VisitingConsultant` does not — avoiding polluting the base class with dummy `return 0` methods.
- Java allows **single class inheritance** (`extends` one class) but **multiple interface implementation** (`implements A, B`).

### 2.3 Constructors, `this(...)` & `super(...)`
- `StaffMember(String staffId, String fullName)` chains to the 3-argument constructor via `this(staffId, fullName, 0.0)` so validation lives in **one single place**.
- Child constructors call `super(...)` on the **first line** to initialize parent fields before setting child fields.

### 2.4 Modern Java Touch: Pattern Matching `instanceof`
```java
if (member instanceof BonusEligible eligible) {
    System.out.printf("   -> Annual Bonus: %.2f (%s)%n",
            eligible.calculateBonus(), eligible.bonusNote());
}
```
This checks the type and binds the strongly typed variable `eligible` in one step — no ugly `(BonusEligible) member` cast.

### 2.5 Method Overloading vs. Overriding
- **Overloading:** same class, same name, different parameter list → resolved at **compile time**.
- **Overriding:** subclass replaces parent method with identical signature (`@Override`) → resolved at **runtime** (dynamic dispatch).

---

## 3. Java Practical Assignment — Employee Management System (`EmployeeManagementSystem.java`)

### 3.1 Architecture & Why It Isn't Just One Big `main()` Method
A real console assignment becomes much cleaner and easier to maintain when split by responsibility:

```text
  [Console Menu / I/O]   EmployeeManagementSystem (main, printMenu, *Flow, readInt/readDouble)
           |
           v
  [Service / Registry]   EmployeeRegistry (add, findAll, findById, update, remove, payroll)
           |
           v
  [Domain Model]         abstract Employee -> PermanentEmployee | ContractEmployee
```

### 3.2 Key Design Decisions Worth Remembering
1. **Polymorphic payroll:** `employees.stream().mapToDouble(Employee::calculateSalary).sum()` works for both permanent and contract employees without a single `if (type == ...)` branch. Adding an `InternEmployee` later requires zero changes to `totalMonthlyPayroll()`.
2. **Defensive copies:** `findAll()` returns `List.copyOf(employees)` (an unmodifiable snapshot) so callers cannot bypass `EmployeeRegistry` and mutate the backing `ArrayList`.
3. **Resilient input parsing:** `Scanner.nextInt()` leaves a trailing `\n` in the buffer that silently skips the next `nextLine()`. Reading *every* prompt via `scanner.nextLine().trim()` and parsing inside `readInt`/`readDouble` with a retry loop eliminates that classic Java bug completely.
4. **Automatic cleanup:** `try (Scanner scanner = new Scanner(System.in))` guarantees the scanner closes cleanly when exiting.
5. **Safe lookups:** `findById(int id)` returns `Optional<Employee>` instead of `null`, making "not found" cases explicit in `updateDepartment`.

---

## 4. Collections Framework (`CollectionsFramework.java`)

### 4.1 Quick Comparison Table

| Interface | Common Implementation | Ordering | Duplicates | Nulls | Typical Use Case |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `List` | `ArrayList` | Insertion order | Yes | Yes | Queues, ordered lists, fast index lookup (`O(1)`) |
| `Set` | `HashSet` | Unordered | No | 1 null | Fast uniqueness / membership checks (`O(1)` avg) |
| `Set` | `TreeSet` | Sorted natural/Comparator | No | No | Always-sorted unique values (`O(log n)`) |
| `Map` | `HashMap` | Unordered | Keys: No, Values: Yes | 1 null key | Fast key→value lookup (`O(1)` avg) |
| `Map` | `LinkedHashMap` | Insertion order | Keys: No | 1 null key | Predictable iteration order (caches, reports) |

### 4.2 Generics & Type Safety
- `public static <T> void printCollection(String label, Iterable<T> items)` works for any `List`, `Set`, or queue without duplicating methods or using raw types.
- `record Pair<K, V>(K key, V value)` gives compile-time type checking on both key and value without casting.

### 4.3 Clean Modern Map Idioms
- **Merging counts:** `doctorLoad.merge("Dr. Verma", 2, Integer::sum);` replaces 5 lines of `if (map.containsKey(...))`.
- **Grouping into lists:** `deptMap.computeIfAbsent("Cardiology", k -> new ArrayList<>()).add("PAT-101");` automatically creates the list on first insert.
- **Iterating entries:** use `for (Map.Entry<String, Integer> entry : map.entrySet())` instead of iterating `keySet()` and calling `map.get(k)` repeatedly.

### 4.4 Safe Removal While Iterating
Calling `list.remove(x)` inside a `for-each` loop throws `ConcurrentModificationException` because the loop's hidden iterator detects the structural modification. Use either:
- `iterator.remove()` (shown in `CollectionsFramework.java`), or
- `list.removeIf(item -> "PAT-102".equals(item))` (shorter Java 8+ version).

---

## 5. Exception Handling (`ExceptionHandling.java`)

### 5.1 Exception Hierarchy Mental Model
```text
              Throwable
             /         \
          Error      Exception
        (fatal JVM)   /      \
             Checked IO/SQL   RuntimeException (Unchecked)
                              (NullPointer, IllegalArgument, ...)
```

- **Checked exceptions** (extend `Exception`, not `RuntimeException`): compiler forces the caller to handle (`try/catch`) or declare (`throws`). Use for recoverable external conditions (file I/O, network). Shown by `AppointmentFileException`.
- **Unchecked exceptions** (extend `RuntimeException`): represent invalid input, violated business invariants, or programmer bugs. Shown by `InvalidPatientAgeException`, which stores `invalidAge` for structured reporting.

### 5.2 Rules of Thumb Demonstrated
1. **Wrap with the root cause:** `throw new AppointmentFileException("Failed to read appointment notes", ex);` preserves the full underlying stack trace.
2. **Always use `try-with-resources`** for `BufferedReader`, streams, JDBC connections, and scanners — it calls `close()` reliably even if an exception is thrown.
3. **Specific catches first, multi-catch when identical:** `catch (NumberFormatException | ArithmeticException ex)` keeps duplicated handling out of your codebase.
4. **Never swallow exceptions silently** (`catch (Exception e) {}`) — empty catches turn easy bugs into silent data corruption.
5. **`finally` always runs:** great for cleanup/logging (though for `Closeable` resources, `try-with-resources` is preferred).

---

## 6. Java 8–21 Features (`Java8To21Features.java`)

### 6.1 Records (Java 16+)
```java
record PatientRecord(int id, String name, String department, int age, boolean insured) {
    PatientRecord {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Patient name is required");
        if (age < 0) throw new IllegalArgumentException("Age cannot be negative");
    }
}
```
The compiler generates `private final` fields, canonical constructor, accessors (`name()`, not `getName()`), `equals()`, `hashCode()`, and `toString()`. A **compact constructor** lets you validate inputs cleanly without re-listing all parameters.

### 6.2 Streams & Lambdas (Java 8+)
- Streams are **lazy** (intermediate ops like `filter`, `map`, `sorted` do nothing until a terminal op like `toList()`, `collect(...)`, or `max(...)` runs).
- Streams **never mutate** the original collection.
- **Method references** (`PatientRecord::insured`, `PatientRecord::name`) make pipelines readable like plain English.
- `.toList()` (Java 16+) returns an unmodifiable list concisely instead of `.collect(Collectors.toList())`.
- `Collectors.groupingBy(PatientRecord::department)` turns flat records into a `Map<String, List<PatientRecord>>`.

### 6.3 `Optional<T>` (Java 8+)
- Use `Optional` primarily as a **return type** when a lookup may yield no match (`findOldestInDepartment`).
- Chain transformations cleanly: `oldestCardio.map(PatientRecord::name).orElse("None")`.
- **Avoid:** calling `.get()` blindly without checking `isPresent()`, or using `Optional` for entity fields, DTOs, or method parameters.

### 6.4 Sealed Types & Pattern Matching `switch` (Java 17–21)
- `sealed interface Notification permits EmailNotification, SmsNotification` locks the hierarchy to a known set of implementations.
- The `switch (notification)` expression is **compiler-checked for exhaustiveness** — if you later add `PushNotification`, the compiler immediately flags every `switch` that needs updating.

### 6.5 Text Blocks (Java 15+)
Multi-line `"""..."""` strings eliminate noisy `\n` and `+` concatenation while keeping indentation clean via `.formatted(...)`.

---

## Interview & Self-Review Checklist
- [ ] Can I trace `.java` → `javac` → `.class` → JVM execution and explain Stack vs. Heap?
- [ ] Can I explain `final`, `finally`, and `finalize`?
- [ ] Can I justify choosing an `interface` over an `abstract class` using `BonusEligible` vs. `StaffMember`?
- [ ] Why does `HashMap` require proper `equals()` **and** `hashCode()` together?
- [ ] Why does `Scanner.nextInt()` followed by `nextLine()` skip input, and how did we avoid it?
- [ ] What is the difference between a **checked** and **unchecked** exception in Java?
- [ ] What happens when you add a new permitted subtype to a `sealed interface`?
- [ ] Why are streams lazy, and what makes a stream pipeline execute?
