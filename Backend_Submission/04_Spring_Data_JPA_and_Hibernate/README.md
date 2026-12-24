# Spring Data JPA & Hibernate 6 — Comprehensive Study Guide

**Folder:** `Backend_Submission/04_Spring_Data_JPA_and_Hibernate`  
**Total Planned Duration:** 6 Days

| File | Topic | Key Reference | Duration |
| :--- | :--- | :--- | :---: |
| `OrmAndJpaFundamentals.java` | ORM & JPA Fundamentals | https://spring.io/guides/gs/accessing-data-jpa/ | 2 Days |
| `HibernateRelationships.java` | Hibernate Relationships | https://docs.jboss.org/hibernate/orm/ | 1 Day |
| `JpqlAndQueries.java` | JPQL & Queries | https://docs.spring.io/spring-data/jpa/reference/ | 1 Day |
| `TransactionsAndPerformance.java` | Transactions & Performance | https://docs.spring.io/spring-framework/reference/data-access/transaction.html | 1 Day |
| `JpaMysqlIntegrationAssignment.java` | JPA Assignment | https://spring.io/guides/gs/accessing-data-jpa/ | 1 Day |

---

## 1. ORM & JPA Fundamentals (`OrmAndJpaFundamentals.java`)

### 1.1 JPA vs. Hibernate vs. Spring Data JPA
```text
  Your Service / Controller
             |
             v
  Spring Data JPA   -> Repository interfaces, derived queries, Pageable, @EntityGraph
             |
             v
  JPA Specification -> Standard annotations & API (jakarta.persistence.*)
             |
             v
  Hibernate 6       -> Actual ORM engine generating SQL, managing Persistence Context & caching
             |
             v
  JDBC / HikariCP   -> Connection pool communicating with MySQL 8.4 LTS
```

### 1.2 Entity Lifecycle States (Persistence Context)
1. **Transient:** freshly constructed with `new PatientRecord(...)`; not tracked by Hibernate and has no DB row yet.
2. **Managed (Persistent):** attached to the active Persistence Context (after `persist()` or `find()`). Any setter change is detected automatically (**dirty checking**) and flushed as SQL `UPDATE` at commit time.
3. **Detached:** Persistence Context closed or `clear()` called; changes are no longer tracked unless re-merged.
4. **Removed:** scheduled for SQL `DELETE` on flush/commit.

### 1.3 Key Mapping Features Shown
- **`@Embeddable` / `@Embedded` (`Address`):** flattens `line1`, `city`, `postalCode` into columns of `patient_records` without needing an extra table/join; `@AttributeOverride` customizes column names cleanly. Implements `equals()`/`hashCode()` across all value fields.
- **`@Enumerated(EnumType.STRING)`:** *always* use `STRING` instead of default `ORDINAL` — reordering enum constants with `ORDINAL` silently corrupts existing database rows.
- **`@Version`:** enables optimistic locking (auto-incremented on every `UPDATE`).
- **`@PrePersist` / `@PreUpdate`:** fills `createdAt` and `updatedAt` timestamps automatically.
- **`@Transient getAgeYears()`:** computed property never persisted to SQL (safely returns `0` if `dateOfBirth == null`).
- **`IDENTITY` note:** with `GenerationType.IDENTITY`, Hibernate executes `INSERT` immediately on `persist()` to fetch the MySQL `AUTO_INCREMENT` key.

---

## 2. Hibernate Relationships (`HibernateRelationships.java`)

### 2.1 Relationship Types & Best-Practice Defaults
| Relationship | Owning Side (holds FK) | Default Fetch in JPA | Recommended Fetch | Cascade Guidance |
| :--- | :--- | :---: | :---: | :--- |
| **1:1** (`Patient` ↔ `MedicalProfile`) | `MedicalProfile` (`patient_id` UNIQUE) | `EAGER` | `LAZY` (caveat below!) | `ALL` + `orphanRemoval` if exclusive child |
| **1:N / N:1** (`Patient` ↔ `Appointment`) | `Appointment` (`patient_id`) | `@ManyToOne`: `EAGER`, `@OneToMany`: `LAZY` | **Always explicit `LAZY`** | `ALL` + `orphanRemoval` only for true aggregate children |
| **M:N** (`Appointment` ↔ `TreatmentTag`) | `Appointment` (`appointment_tags`) | `LAZY` | `LAZY` | **`PERSIST`, `MERGE` ONLY — never `ALL`/`REMOVE`!** |

> **Why never `CascadeType.REMOVE` on `@ManyToMany`?** Deleting one appointment would try to delete shared tags (`FOLLOW_UP`, `URGENT`) used by thousands of other appointments!

> **Inverse `@OneToOne(LAZY)` gotcha:** without Hibernate bytecode enhancement, Hibernate ignores `FetchType.LAZY` on the inverse (`mappedBy`) side of a 1:1 because it must run an extra query to know whether to assign `null` or a proxy. If this matters on hot paths, use `@MapsId`, bytecode enhancement, or DTO projections.

### 2.2 Bidirectional Synchronization & Proxy-Safe `equals`/`hashCode`
When Java holds both sides (`patient.appointments` and `appointment.patient`), **you** must keep them in sync in memory — Hibernate only reads the owning side when writing SQL. Helper methods used here:
- `attachMedicalProfile(profile)` detaches the old profile and any prior owner cleanly.
- `addAppointment(appt)` guards `null` and detaches from any previous patient.
- `removeAppointment(appt)` / `removeTag(tag)` only clear the reverse link if removal actually succeeded.

**Classic Hibernate `equals`/`hashCode` traps avoided here:**
1. Accessing `other.mrn` / `other.id` directly bypasses lazy proxies (reads `null` instead of initializing). Always call `other.getMrn()`, `other.getId()`, `other.getCode()`.
2. `Objects.equals(null, null)` returns `true`, causing two brand-new transient entities to collapse into one inside a `HashSet`. Always require `mrn != null && Objects.equals(mrn, other.getMrn())`.
3. `getClass().hashCode()` differs between `AppointmentEntity` and its Hibernate proxy subclass — return `AppointmentEntity.class.hashCode()` so bucket hashes match consistently.

---

## 3. JPQL, Native SQL, Projections & Pagination (`JpqlAndQueries.java`)

### 3.1 Choosing the Right Query Tool
- **Derived method names:** crisp for simple lookups (`findByPatientMrn`).
- **JPQL (`@Query`):** queries entity names and Java field names, stays database-portable.
- **DTO constructor expression:** `SELECT new com.caretrack.jpa.JpqlAndQueries$VisitSummaryDto(...)` fetches *only* required columns directly into an immutable record (no managed entity overhead). Note the binary `$` notation for nested static classes.
- **Interface projection:** minimal read-only projection (`VisitProjection`) with alias-matched getters.
- **Native SQL (`nativeQuery = true`):** useful for MySQL-specific features or complex reporting — always supply an explicit `countQuery` when paginating.
- **Bulk `@Modifying` queries:** bypass the Persistence Context, so always set `@Modifying(clearAutomatically = true, flushAutomatically = true)` so subsequent reads don't see stale cached entities.

### 3.2 Native Query + `Pageable` Trap
Hardcoding `ORDER BY v.visit_date DESC` inside a native `@Query` that also takes a `Pageable` causes duplicate `ORDER BY` SQL errors when a caller passes a `Sort`. Also, Spring Data doesn't translate camelCase Java sort properties (`visitDate`) to snake_case SQL columns (`visit_date`) for native queries, so the hardcoded `ORDER BY` is intentionally left out here.

---

## 4. Transactions & Performance (`TransactionsAndPerformance.java`)

### 4.1 Optimistic vs. Pessimistic Locking
- **Optimistic (`@Version`):** assumes conflicts are rare; checks `WHERE id = ? AND version = ?` on `UPDATE`. If another transaction changed the row first, Hibernate throws `ObjectOptimisticLockingFailureException`.
- **Pessimistic (`@Lock(LockModeType.PESSIMISTIC_WRITE)`):** runs `SELECT ... FOR UPDATE` to block concurrent writers immediately — great for hot balance/inventory rows. *(Note: Hibernate 6's `MySQLDialect` uses MySQL's `innodb_lock_wait_timeout` rather than arbitrary ms hint values; `0` maps to `NOWAIT`, `-2` maps to `SKIP LOCKED`.)*

### 4.2 The N+1 Query Problem & Fixes
If you load 20 visits in **1 query** and then access `visit.getDepartment().getName()` in a loop, lazy loading fires **20 extra `SELECT` queries** (1 + N).
Fixes:
- `JOIN FETCH` in JPQL (avoid pairing collection `JOIN FETCH` with `Pageable`, which triggers in-memory pagination `HHH90003004`).
- `@EntityGraph(attributePaths = {"department"})`.
- `hibernate.default_batch_fetch_size: 25` (batches lazy loads into `WHERE id IN (?, ?, ...)`).
- DTO projections selecting only the columns you need.

### 4.3 JDBC Batching Gotcha with `IDENTITY`
In MySQL 8 + Hibernate 6, `GenerationType.IDENTITY` **completely disables JDBC batch inserts** because Hibernate must execute each `INSERT` one-by-one to fetch the generated PK. Using an application-assigned `UUID` (`length = 36`) for `AuditLogEntry.id` enables true batching alongside:
- `jdbc:mysql://localhost:3306/caretrack?rewriteBatchedStatements=true`
- `hibernate.jdbc.batch_size: 50`
- `hibernate.order_inserts: true`
- Periodic `entityManager.flush()` + `entityManager.clear()` inside the loop to keep heap memory flat (guarding the trailing flush with `entries.size() % BATCH_SIZE != 0`).

### 4.4 `REQUIRES_NEW` Pool Starvation Warning
Calling a `Propagation.REQUIRES_NEW` method inside an outer `@Transactional` method checks out **two** HikariCP connections simultaneously for the same thread. If `maximum-pool-size` equals the number of concurrent requests, threads can deadlock waiting for a second connection. Keep pool sizing above nested usage or publish audit events asynchronously after commit.

### 4.5 Always Disable Open-In-View in APIs
Set `spring.jpa.open-in-view: false` so database connections are returned to the pool as soon as the service transaction finishes — never held open during slow JSON rendering or client streaming.

---

## 5. MySQL 8.4 JPA Integration Assignment (`JpaMysqlIntegrationAssignment.java`)

End-to-end integration of `Patient` and `Appointment` entities, repositories, service, controller, validation, pagination, HikariCP config, and error handling.

### Key Implementation Details
1. Scopes `@RestControllerAdvice(assignableTypes = ClinicController.class)` so it doesn't interfere with other controllers.
2. Maps `MethodArgumentNotValidException` to **400 Bad Request** and `DataIntegrityViolationException` to **409 Conflict** so validation and unique-constraint errors never turn into generic `500` responses.
3. Enforces email uniqueness once via `@Index(..., unique = true)` without duplicating `unique = true` on `@Column`.
4. Returns `Collections.unmodifiableList(appointments)` to protect bidirectional sync.
5. Matches `@Size(max = 120)` on `RegisterPatientRequest.email` to the database column length and exposes `getUpdatedAt()`.

---

## Interview & Self-Review Checklist
- [ ] Explain the 4 entity lifecycle states and how dirty checking works.
- [ ] Why must `equals()`/`hashCode()` in Hibernate use getters and a fixed class hash?
- [ ] Why does `GenerationType.IDENTITY` disable JDBC batch inserts in MySQL?
- [ ] How do you solve the N+1 problem without causing `HHH90003004`?
- [ ] Difference between optimistic (`@Version`) and pessimistic (`FOR UPDATE`) locking?
- [ ] Why should `spring.jpa.open-in-view` be `false` in production REST services?
- [ ] What happens when `REQUIRES_NEW` runs inside an outer transaction under high load?
