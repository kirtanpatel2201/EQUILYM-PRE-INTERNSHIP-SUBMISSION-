# Testing, Tools & Engineering Practices — Comprehensive Study Guide

**Folder:** `Backend_Submission/06_Testing_Tools_and_Engineering_Practices`  
**Total Planned Duration:** 7 Days

| File | Topic | Key Reference | Duration |
| :--- | :--- | :--- | :---: |
| `GitAndGitHub.md` | Git & GitHub | https://git-scm.com/book/en/v2 | 1 Day |
| `Maven.xml` | Maven | https://maven.apache.org/guides/getting-started/ | 1 Day |
| `UnitTestingJUnit5Mockito.java` | Unit Testing | https://junit.org/junit5/docs/current/user-guide/ | 2 Days |
| `IntegrationAndApiTesting.java` | Integration & API Testing | https://docs.spring.io/spring-boot/reference/testing/ | 1 Day |
| `SpringSecurityBasics.java` | Spring Security Basics | https://spring.io/guides/gs/securing-web/ | 1 Day |
| `CleanCodeAndDebugging.java` | Clean Code & Debugging | https://google.github.io/styleguide/javaguide.html | 1 Day |

---

## 1. Git & GitHub (`GitAndGitHub.md`)
- Covers day-to-day branching (`feat/`, `fix/`, `refactor/`, `test/`), Conventional Commits (`feat: ...`, `fix: ...`), PR checklists, sensible Java/Maven `.gitignore` rules, and a ready-to-use **GitHub Actions CI workflow** (`actions/checkout@v4`, `actions/setup-java@v4` Temurin JDK 21, Maven cache, `mvn -B clean verify`).

---

## 2. Maven (`Maven.xml`)

### 2.1 Why Maven Matters
Maven standardizes project layout (`src/main/java`, `src/main/resources`, `src/test/java`), dependency resolution (transitive versions managed by Spring Boot's parent BOM), and the build lifecycle:

```text
  validate -> compile -> test -> package -> verify -> install -> deploy
```

### 2.2 Everyday Build Commands
- `mvn clean compile` — wipe `target/` and compile source code only.
- `mvn test` — compile and run unit tests (`*Test.java`).
- `mvn -B clean verify` — full non-interactive CI build + tests + verification plugins.
- `mvn spring-boot:run -Dspring-boot.run.profiles=dev` — start locally with the `dev` profile.
- `mvn dependency:tree` — diagnose conflicting or duplicate library versions.

### 2.3 Key Version Setup in `Maven.xml`
- Parent: `spring-boot-starter-parent` **`3.3.5`**
- Java version: **`21`** (`<parameters>true</parameters>` preserves method parameter names for Spring MVC/Validation)
- OpenAPI UI: `springdoc-openapi-starter-webmvc-ui` **`2.6.0`** (2.x matches Spring Boot 3.3; 3.x is reserved for Spring Boot 4!)
- *Note:* named `Maven.xml` for topic clarity; in a live project rename it to `pom.xml` (or invoke `mvn -f Maven.xml ...`).

---

## 3. Unit Testing with JUnit 5 & Mockito (`UnitTestingJUnit5Mockito.java`)

### 3.1 Core Philosophy: Fast, Isolated, Deterministic
Unit tests test **one class in isolation** without starting Spring, MySQL, or Kafka. External collaborators (repositories, clocks, notification clients) are replaced with Mockito mocks.

### 3.2 Key Annotations & Patterns Shown
- **`@ExtendWith(MockitoExtension.class)`** — initializes `@Mock`, `@InjectMocks`, and `@Captor` cleanly without booting Spring.
- **AAA Pattern (Arrange → Act → Assert):** keeps every test readable at a glance.
- **Argument verification (`@Captor`):** captures the exact object passed to `repository.save(...)` so assertions verify normalized email, MRN format, and status — not just "was called."
- **`@Nested` classes:** group related test scenarios (`RegistrationTests`, `RiskScoreTests`) into readable hierarchy.
- **`@ParameterizedTest` (`@ValueSource`, `@CsvSource`):** runs the same assertion across multiple boundary inputs without copy-pasting test methods.
- **AssertJ (`assertThat`, `assertThatThrownBy`):** produces far clearer failure diffs than raw `assertEquals`.

### 3.3 Notes
- Expected parameterized risk scores in `RiskScoreTests` are `1, 3, 2, 4, 3, 5`.
- *Surefire note:* Maven Surefire auto-discovers `*Test.java` by default — rename to `*Test.java` or pass `-Dtest=UnitTestingJUnit5Mockito` when running via Maven.

---

## 4. Integration & API Testing (`IntegrationAndApiTesting.java`)

### 4.1 Testing Pyramid: Slice vs. Full-Context
| Test Type | Annotation | Speed | What It Boots | Best For |
| :--- | :--- | :---: | :--- | :--- |
| Unit Test | `@ExtendWith(MockitoExtension.class)` | Milliseconds | Plain Java + mocks | Business rules, calculations, edge cases |
| Web Slice | `@WebMvcTest(Controller.class)` | Fast (~1–2s) | MVC controllers, JSON, `@Valid`, exception handlers (`@MockBean` services) | Routing, status codes, JSON shapes, validation |
| Full Integration | `@SpringBootTest(webEnvironment = RANDOM_PORT)` | Slower | Entire app + embedded HTTP server (`TestRestTemplate`) | Wiring, Actuator health, real HTTP serialization |
| Infra Integration | `@SpringBootTest` + Testcontainers | Slowest | Real MySQL 8.4 / Kafka containers in Docker | SQL queries, constraints, migrations, Kafka flows |

### 4.2 Important Details
1. **Spring Security in `@WebMvcTest`:** because `Maven.xml` includes `spring-boot-starter-security`, MVC slice tests without security setup fail with `401`/`403` instead of `201`/`400`/`404`. Using **`@AutoConfigureMockMvc(addFilters = false)`** lets the slice test focus on MVC routing and validation in isolation. *(When testing security rules themselves, keep filters enabled and use `@WithMockUser` + `.with(csrf())`!)*
2. **Typed response handling:** uses `restTemplate.exchange("/actuator/health", HttpMethod.GET, null, new ParameterizedTypeReference<>() {})` instead of a raw `Map`.

---

## 5. Spring Security 6 Basics (`SpringSecurityBasics.java`)

### 5.1 Modern Spring Security 6.3+ Lambda DSL
No deprecated `WebSecurityConfigurerAdapter` and no `.and()` chaining — everything is configured cleanly inside a `@Bean SecurityFilterChain`:
- **Stateless REST API:** `SessionCreationPolicy.STATELESS` (no server HTTP session).
- **Least-privilege authorization rules:** health/public endpoints open, sensitive endpoints restricted with `hasRole(...)` / `hasAnyRole(...)`.
- **Method-level security:** `@EnableMethodSecurity` unlocks `@PreAuthorize(...)` on individual service/controller methods.
- **Password hashing:** `new BCryptPasswordEncoder(12)` — intentionally slow, salted adaptive hashing (never store plain text or fast MD5/SHA-256 hashes!).
- **Consistent JSON error handlers:** custom `AuthenticationEntryPoint` (`401 Unauthorized`) and `AccessDeniedHandler` (`403 Forbidden`) return clean JSON instead of HTML login redirects.

### 5.2 Authentication vs. Authorization (Never Mix Them Up!)
- **Authentication (401):** *"Who are you?"* (missing/invalid credentials or token).
- **Authorization (403):** *"We know who you are, but you don't have permission for this action."*

*(Reminder: hardcoded in-memory demo users in `SpringSecurityBasics.java` are strictly for local learning — always load hashed credentials from a DB or OAuth2/OIDC provider in real apps.)*

---

## 6. Clean Code & Debugging (`CleanCodeAndDebugging.java`)

### 6.1 SOLID Principles Quick Reference
- **S — Single Responsibility:** one class/method has one clear reason to change (separate pricing calculation from logging or HTTP).
- **O — Open/Closed:** add new behavior via new subclasses/strategies (`BonusEligible`, `PermanentEmployee`) rather than giant `if/else` chains.
- **L — Liskov Substitution:** subclasses must honor their parent's contract without surprising callers.
- **I — Interface Segregation:** keep interfaces small and focused instead of forcing unused methods.
- **D — Dependency Inversion:** depend on abstractions (`GreetingChannel`), inject concrete classes via constructors.

### 6.2 Practical Clean Code Habits Shown
- Replace magic numbers (`0.15`, `0.20`) with named constants (`SENIOR_DISCOUNT_RATE`, `INSURED_DISCOUNT_RATE`).
- Guard inputs up front with clear exceptions (**fail fast**).
- Keep functions short, pure where possible, and easy to step through in a debugger with breakpoints.
- Always pass the original exception as the `cause` when wrapping exceptions so root-cause stack traces stay intact.

### 6.3 Edge Cases Handled
1. Checks `Objects.requireNonNull(input, "billing input must not be null")` before `try` so passing `null` never triggers a second `NullPointerException` inside `catch` that would mask the original failure.
2. Uses a `null`-safe check around `MDC.put("correlationId", correlationId)` (removes key when `null`) to stay safe across all SLF4J MDC adapters.

---

## Interview & Self-Review Checklist
- [ ] Explain the Maven lifecycle (`compile` → `test` → `package` → `verify` → `install`).
- [ ] Difference between `@Mock` (unit test) and `@MockBean` (Spring context slice test)?
- [ ] Why does `@WebMvcTest` fail with `401`/`403` when `spring-boot-starter-security` is on the classpath?
- [ ] Difference between `401 Unauthorized` and `403 Forbidden`?
- [ ] Why use `BCrypt` instead of `SHA-256` for password storage?
- [ ] Why should you always preserve `ex` as the `cause` when rethrowing an exception?
