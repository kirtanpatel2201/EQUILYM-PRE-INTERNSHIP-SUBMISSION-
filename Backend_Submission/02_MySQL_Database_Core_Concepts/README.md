# MySQL 8.4 LTS Core Concepts — Comprehensive Study Guide

**Folder:** `Backend_Submission/02_MySQL_Database_Core_Concepts`  
**Total Planned Duration:** 8 Days

| File | Topic | Key Reference | Duration |
| :--- | :--- | :--- | :---: |
| `01_RdbmsFundamentals.sql` | RDBMS Fundamentals | https://dev.mysql.com/doc/refman/8.4/en/tutorial.html | 2 Days |
| `02_SqlFundamentals.sql` | SQL Fundamentals | https://dev.mysql.com/doc/refman/8.4/en/sql-statements.html | 2 Days |
| `03_DatabaseDesign.sql` | Database Design | https://dev.mysql.com/doc/refman/8.4/en/create-table.html | 1 Day |
| `04_IndexingAndQueryOptimization.sql` | Indexing & Query Optimization | https://dev.mysql.com/doc/refman/8.4/en/optimization.html | 1 Day |
| `05_TransactionsAndAcid.sql` | Transactions & ACID | https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-model.html | 1 Day |
| `06_MysqlAssignment.sql` | MySQL Assignment | https://dev.mysql.com/doc/refman/8.4/en/tutorial.html | 1 Day |

---

## 1. RDBMS Fundamentals (`01_RdbmsFundamentals.sql`)

### 1.1 How MySQL 8.4 Processes a Query
```text
  Client (CLI / Workbench / Spring Boot JDBC)
                 |
                 v
  Connection Layer (Auth, SSL, Thread Pool)
                 |
                 v
  Server Layer (Parser -> Preprocessor -> Optimizer -> Executor)
                 |
                 v
  Storage Engine Layer: InnoDB (ACID, Row Locks, Foreign Keys, Redo/Undo Logs)
```

### 1.2 Core Integrity Constraints Demonstrated
- **`PRIMARY KEY` (`BIGINT UNSIGNED AUTO_INCREMENT`):** uniquely identifies each row and defines InnoDB's **clustered index** (table data is physically ordered by PK).
- **`UNIQUE KEY`:** prevents duplicates on business identifiers (`departments.code`, `doctors_ref.email`, `doctor_licenses.license_number`).
- **`FOREIGN KEY`:** enforces parent-child integrity:
  - `ON UPDATE CASCADE`: if a parent ID changes, child rows follow automatically.
  - `ON DELETE RESTRICT`: blocks deleting a department that still has doctors (prevents orphan rows).
  - `ON DELETE CASCADE`: deleting a doctor automatically removes their license record.
- **`CHECK` constraints** (enforced in MySQL 8.0.16+ / 8.4): rejects `floor_number` outside `0..20`, negative fees, and `expiry_date <= issued_date`.
- **Creating a 1:1 Relationship:** putting a `UNIQUE KEY` directly on the child foreign key (`uq_license_doctor (doctor_id)`) guarantees at most one license per doctor.

### 1.3 Character Set & MySQL 8.4 Defaults
- Always use `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci` so full Unicode (names, symbols, emojis) is stored cleanly without truncation.
- Notice we do **not** use deprecated integer display widths like `INT(11)` (removed/deprecated in MySQL 8+).

---

## 2. SQL Fundamentals (`02_SqlFundamentals.sql`)

### 2.1 Logical Query Execution Order
SQL is *written* starting with `SELECT`, but MySQL *evaluates* it roughly in this order:
1. `FROM` / `JOIN` (gather rows)
2. `WHERE` (filter individual rows *before* grouping)
3. `GROUP BY` (form groups)
4. `HAVING` (filter groups *after* aggregation)
5. `SELECT` (compute expressions/aliases)
6. `ORDER BY` (sort results)
7. `LIMIT` / `OFFSET` (slice the requested page)

### 2.2 Modern MySQL 8.4 Upsert Syntax
```sql
INSERT INTO departments (code, department_name, floor_number)
VALUES ('CARD', 'Cardiology', 3)
AS new_dept
ON DUPLICATE KEY UPDATE
  department_name = new_dept.department_name,
  floor_number = new_dept.floor_number;
```
Using the row alias `AS new_dept` is the recommended **MySQL 8.4** style (the old `VALUES(col)` function inside `ON DUPLICATE KEY UPDATE` is deprecated).

### 2.3 Safe `UPDATE` and `DELETE`
Always double-check your `WHERE` clause before running `UPDATE` or `DELETE` — a quick habit is running a matching `SELECT` first with the exact same `WHERE` clause to verify how many rows will be affected.

### 2.4 Joins at a Glance
- **`INNER JOIN`:** returns only rows where the join condition matches in *both* tables.
- **`LEFT JOIN`:** keeps *every* row from the left table; unmatched columns on the right become `NULL` (ideal for optional relations like `doctor_licenses`).

### 2.5 `GROUP BY`, `HAVING`, and `ONLY_FULL_GROUP_BY`
MySQL 8.4 enforces `ONLY_FULL_GROUP_BY` by default, meaning every non-aggregated column in `SELECT` must appear in `GROUP BY` (so we group by both `dep.department_id, dep.department_name`). Use `HAVING COUNT(d.doctor_id) >= 1` for aggregate filters — `WHERE` cannot reference aggregate functions.

### 2.6 Subqueries: Scalar vs. Correlated `EXISTS`
- **Scalar subquery:** returns one value (e.g., clinic average fee) used in a comparison.
- **Correlated `EXISTS`:** checks whether at least one matching row exists in the child table and short-circuits on the first hit — often much cleaner and faster than `IN (SELECT ...)` when dealing with large datasets or `NULL` values.

---

## 3. Database Design & Normalization (`03_DatabaseDesign.sql`)

### 3.1 Walking From 0NF to 3NF
| Normal Form | Rule | Violation Example | Fixed Design in `03_DatabaseDesign.sql` |
| :--- | :--- | :--- | :--- |
| **1NF** | Atomic values, no repeating lists | `services = "ECG, BloodTest"` in one column | Separate row per item in `invoice_items` |
| **2NF** | No partial dependency on part of a composite PK | Storing `patient_name` on `(invoice_id, service_id)` | Header info lives in `invoices` |
| **3NF** | No transitive dependency between non-key columns | Storing `service_name` / `standard_fee` on every line item | Moved to `service_catalog` |

**Important real-world exception (historical snapshot):** `invoice_items` intentionally keeps `unit_price` alongside `service_id`. Why? Because if a service's catalog price rises next year, old invoices must still display the price actually billed on that day.

### 3.2 Modeling Relationships
- **1:1:** `doctors_ref` ↔ `doctor_licenses` (FK with `UNIQUE`).
- **1:N:** `invoices` → `invoice_items` (FK on the "many" side).
- **M:N:** `invoices` ↔ `care_tags` resolved via the junction table `invoice_tags` whose composite PK `(invoice_id, tag_id)` prevents duplicate tag assignments.

---

## 4. Indexing & Query Optimization (`04_IndexingAndQueryOptimization.sql`)

### 4.1 How Composite Indexes Work (Leftmost Prefix Rule)
Think of a composite index `KEY idx_visit_doctor_status_date (doctor_id, status, scheduled_at)` like a phonebook sorted by `(LastName, FirstName, MiddleName)`:
- ✅ `WHERE doctor_id = 10` — uses index
- ✅ `WHERE doctor_id = 10 AND status = 'BOOKED'` — uses index
- ✅ `WHERE doctor_id = 10 AND status = 'BOOKED' AND scheduled_at >= ...` — uses full index (equality first, range last!)
- ❌ `WHERE status = 'BOOKED'` — skips leftmost column; cannot use the index efficiently

### 4.2 Keep Predicates SARGable
- ❌ `WHERE DATE(scheduled_at) = '2026-12-22'` — wrapping the column in a function prevents index range scans.
- ✅ `WHERE scheduled_at >= '2026-12-22 00:00:00' AND scheduled_at < '2026-12-23 00:00:00'` — uses index range scan cleanly.

### 4.3 Reading `EXPLAIN` Output
Focus on these 4 columns first:
- **`type`:** `const` / `eq_ref` / `ref` / `range` are great; `ALL` means a full table scan (watch out on big tables!).
- **`key`:** the exact index MySQL chose (or `NULL` if none).
- **`rows`:** approximate rows scanned — smaller is better.
- **`Extra`:** `Using index` (covering index — awesome!), `Using filesort` / `Using temporary` (worth checking on hot queries).

### 4.4 Offset vs. Keyset (Cursor) Pagination
- **Offset (`LIMIT 20 OFFSET 40000`):** MySQL scans and throws away 40,000 rows before returning 20. Simple for small tables or page 1–5, slower as page depth grows.
- **Keyset (`WHERE scheduled_at > :lastDate OR (scheduled_at = :lastDate AND visit_id > :lastId) LIMIT 20`):** jumps straight into the B-tree at the last seen cursor — fast at page 1 or page 10,000!

### 4.5 Trade-off Reminder
Every extra index speeds up reads but slows down `INSERT`/`UPDATE`/`DELETE` and takes disk/memory. Index based on real `WHERE`/`JOIN`/`ORDER BY` patterns, not blindly on every column.

---

## 5. Transactions & ACID (`05_TransactionsAndAcid.sql`)

### 5.1 ACID Explained Practically
- **Atomicity:** reserving a seat and recording the booking either both succeed (`COMMIT`) or both vanish (`ROLLBACK`).
- **Consistency:** `CHECK (available_seats >= 0)` and foreign keys guarantee valid state before and after every transaction.
- **Isolation:** concurrent users checking the same slot don't see half-finished updates.
- **Durability:** once `COMMIT` returns, InnoDB persists changes via its redo log even if power drops a millisecond later.

### 5.2 Isolation Levels & InnoDB Default
- `READ UNCOMMITTED`: can see dirty reads (rarely used).
- `READ COMMITTED`: sees only committed data at each statement (common in Postgres/Oracle).
- **`REPEATABLE READ` (MySQL InnoDB default):** gives a consistent MVCC snapshot across the whole transaction and uses next-key locks to guard ranges.
- `SERIALIZABLE`: strictest isolation, lowest concurrency.

### 5.3 Row-Level Locking in MySQL 8.4
- **`SELECT ... FOR UPDATE`:** exclusive write lock on selected rows — prevents two users from reading `available_seats = 1` simultaneously and double-booking it.
- **`SELECT ... FOR SHARE`:** shared read lock allowing other readers while blocking writers until commit (replaces deprecated `LOCK IN SHARE MODE`).
- **Savepoints:** `SAVEPOINT after_seat_hold` + `ROLLBACK TO SAVEPOINT` lets you undo a partial step inside an open transaction without dropping earlier valid work.

---

## 6. MySQL Clinic Assignment (`06_MysqlAssignment.sql`)

### 6.1 Schema Design Highlights
- **3 normalized tables:** `patients`, `doctors`, `appointments`.
- **Database-level double-booking guard:** `UNIQUE KEY uq_doctor_timeslot (doctor_id, scheduled_at)` stops concurrent requests from scheduling the same doctor twice in the same slot.
- **Subquery seed inserts:** using `CROSS JOIN` filtered by unique email avoids brittle hardcoded IDs.

### 6.2 Key Query Patterns
1. **3-table `INNER JOIN`** for upcoming schedules ordered chronologically.
2. **Conditional aggregation** (`SUM(CASE WHEN a.status = 'COMPLETED' THEN d.consultation_fee ELSE 0 END)`) to compute completed revenue per doctor while keeping doctors with 0 visits via `LEFT JOIN`.
3. **Anti-join pattern** (`LEFT JOIN appointments a ... WHERE a.appointment_id IS NULL`) to find patients who registered but haven't booked yet.
4. **Targeted `UPDATE`** transitioning `SCHEDULED` → `COMPLETED`.

---

## Interview & Self-Review Checklist
- [ ] Why does `UNIQUE` on a foreign key enforce a 1:1 relationship?
- [ ] What is the difference between `WHERE` and `HAVING`?
- [ ] Why should `invoice_items` store `unit_price` instead of always reading `service_catalog.standard_fee`?
- [ ] Explain the leftmost prefix rule using `(doctor_id, status, scheduled_at)`.
- [ ] Why is `DATE(scheduled_at) = ...` slower than a `>=` / `<` date range?
- [ ] When would you use `FOR UPDATE` vs. `FOR SHARE`?
- [ ] What does `LEFT JOIN ... WHERE child.id IS NULL` return?
