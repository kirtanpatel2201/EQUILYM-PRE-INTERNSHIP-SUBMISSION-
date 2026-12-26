# Internship Training Submission

My full-stack internship training notes and practice code organized across three main tracks: **Backend**, **Frontend**, and **Soft Skills (HR)**. Each folder contains one focused file per topic along with a `README.md` summarizing the concepts, gotchas, and key takeaways from the official references.

## Folders

| Track | Folder | Files | Notes |
| :--- | :--- | :---: | :--- |
| **Backend** (Core Java, MySQL 8.4, Spring Boot 3, JPA/Hibernate 6, Kafka, Testing & Security) | [Backend_Submission](Backend_Submission) | 35 source files + 6 guides | See section READMEs below |
| **Frontend** (HTML, CSS, TypeScript, Angular 17, PrimeNG 17, Vitest v2, DevTools, Git) | [Frontend_Submission/Frontend](Frontend_Submission/Frontend) | 19 topic files + 1 guide | [Frontend/README.md](Frontend_Submission/Frontend/README.md) |
| **Soft Skills (HR)** (Self Awareness, Effective Communications, Decision Making) | [SoftSkills_HR](SoftSkills_HR) | 1 detailed summary | [Soft_Skills_Summary.md](SoftSkills_HR/Soft_Skills_Summary.md) |

## Backend Sections

1. [01_Core_Java_and_OOP](Backend_Submission/01_Core_Java_and_OOP/README.md) — Java fundamentals, OOP concepts, console Employee Management System, Collections, Exceptions, and Java 8–21 features (6 files)
2. [02_MySQL_Database_Core_Concepts](Backend_Submission/02_MySQL_Database_Core_Concepts/README.md) — RDBMS basics, SQL queries, normalization/design, indexing & `EXPLAIN`, transactions/ACID, and Patient/Doctor/Appointment assignment (6 files)
3. [03_Spring_Boot_and_REST_APIs](Backend_Submission/03_Spring_Boot_and_REST_APIs/README.md) — Spring IoC/DI, Spring Boot setup, REST endpoints, layered architecture, validation & exceptions, OpenAPI/SLF4J/profiles, and Patient Registration CRUD (7 files)
4. [04_Spring_Data_JPA_and_Hibernate](Backend_Submission/04_Spring_Data_JPA_and_Hibernate/README.md) — ORM & entity lifecycle, relationships, JPQL & native queries, transactions/locking/batching, and MySQL 8.4 integration (5 files)
5. [05_Apache_Kafka_and_Event_Driven_Architecture](Backend_Submission/05_Apache_Kafka_and_Event_Driven_Architecture/README.md) — Event-driven design, Kafka core concepts, Spring Kafka 3.2 integration, retries/idempotency/DLT, and patient registration notification flow (5 files)
6. [06_Testing_Tools_and_Engineering_Practices](Backend_Submission/06_Testing_Tools_and_Engineering_Practices/README.md) — Git & GitHub, Maven, JUnit 5 & Mockito, MockMvc/integration testing, Spring Security 6, and clean code/debugging (6 files)

## Notes on Organization

- Each topic is kept in a **single self-contained file** so it is easy to read and submit without jumping across dozens of tiny packages.
- Code targets modern versions throughout: **Java 21**, **MySQL 8.4 LTS**, **Spring Boot 3.3 / Jakarta EE 10**, **Spring Kafka 3.2+**, **Spring Security 6**, **Angular 17**, **PrimeNG 17**, and **Vitest v2**.
- `Maven.xml` is named for the topic (rename to `pom.xml` or run with `mvn -f Maven.xml` if building with Maven), and test files can be renamed to `*Test.java` for Surefire auto-discovery.

