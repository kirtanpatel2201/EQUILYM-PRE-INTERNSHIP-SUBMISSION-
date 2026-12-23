# Spring Boot & REST APIs — Comprehensive Study Guide

**Folder:** `Backend_Submission/03_Spring_Boot_and_REST_APIs`  
**Total Planned Duration:** 12 Days

| File | Topic | Key Reference | Duration |
| :--- | :--- | :--- | :---: |
| `SpringFrameworkBasics.java` | Spring Framework Basics | https://docs.spring.io/spring-framework/reference/core/beans.html | 2 Days |
| `SpringBootFundamentals.java` | Spring Boot Fundamentals | https://spring.io/guides/gs/spring-boot/ | 2 Days |
| `RestApiDevelopment.java` | REST API Development | https://spring.io/guides/gs/rest-service/ | 3 Days |
| `LayeredArchitecture.java` | Layered Architecture | https://spring.io/guides/tutorials/rest/ | 2 Days |
| `ValidationAndExceptions.java` | Validation & Exceptions | https://docs.spring.io/spring-framework/reference/web/webmvc.html | 1 Day |
| `ApiDocumentationAndLogging.java` | API Documentation & Logging | https://docs.spring.io/spring-boot/reference/ | 1 Day |
| `PatientRegistrationCrudApi.java` | Spring Boot Assignment | https://spring.io/guides/tutorials/rest/ | 1 Day |

---

## 1. Spring Framework Basics (`SpringFrameworkBasics.java`)

### 1.1 IoC Container & Dependency Injection (DI)
- **Without Spring:** `RegistrationNotifier` would do `new EmailChannel()` directly — hard-coding the dependency and making unit testing or swapping implementations painful.
- **With Spring IoC (Inversion of Control):** the `ApplicationContext` creates beans, resolves their dependencies, injects them through constructors, and manages their entire lifecycle (creation → init → use → destroy).

### 1.2 Choosing Between Multiple Beans of the Same Interface
When two beans implement `GreetingChannel` (`EmailChannel` and `SmsChannel`), Spring throws `NoUniqueBeanDefinitionException` unless you disambiguate:
- **`@Primary`:** marks the default bean when no specific qualifier is given (`EmailChannel`).
- **`@Qualifier("smsChannel")`:** picks a specific bean explicitly (`backupChannel`).

### 1.3 Common Stereotype Annotations
- `@Component` — generic Spring-managed bean.
- `@Service` — marks business-logic layer (semantic clarity).
- `@Repository` — marks data-access layer (also translates low-level persistence exceptions into Spring's `DataAccessException` hierarchy).
- `@RestController` — `@Controller` + `@ResponseBody` (serializes return values straight to JSON).
- `@Configuration` + `@Bean` — Java-based bean definition for third-party classes or explicit wiring.

### 1.4 Why Always Prefer Constructor Injection?
1. Dependencies can be `final` (immutable after construction).
2. The object is never created in a half-initialized invalid state.
3. Missing dependencies fail fast at startup instead of throwing `NullPointerException` at runtime.
4. Plain unit tests can pass mocks via `new MyService(mockRepo)` without booting Spring.

---

## 2. Spring Boot Fundamentals (`SpringBootFundamentals.java`)

### 2.1 What `@SpringBootApplication` Actually Combines
1. **`@Configuration`** — marks the class as a source of bean definitions.
2. **`@EnableAutoConfiguration`** — inspects jars on the classpath and configures sensible defaults automatically (e.g., sees `spring-webmvc` + `tomcat` → starts embedded Tomcat and Jackson JSON serialization).
3. **`@ComponentScan`** — scans the current package and sub-packages for `@Component`, `@Service`, `@Repository`, `@RestController`, etc.

### 2.2 Starters You'll Use Every Day
- `spring-boot-starter-web` — Spring MVC, embedded Tomcat, Jackson.
- `spring-boot-starter-validation` — Jakarta Bean Validation + Hibernate Validator.
- `spring-boot-starter-data-jpa` — Spring Data JPA, Hibernate 6, HikariCP pool.
- `spring-boot-starter-security` — Spring Security 6 filter chain.
- `spring-boot-starter-test` — JUnit 5, Mockito, AssertJ, MockMvc.

### 2.3 Externalized Configuration: `@Value` vs. `@ConfigurationProperties`
- **`@Value("${server.port:8080}")`**: convenient for a single simple property (notice `:8080` fallback default).
- **`@ConfigurationProperties(prefix = "app")`**: strongly recommended for grouped settings (`app.name`, `app.max-page-size`, `app.support-contact`) because it supports relaxed binding (`max-page-size` → `maxPageSize`), validation, and clean reuse across beans.
- **`ApplicationRunner`:** runs once after the context finishes starting — useful for startup smoke checks or seeding local dev data.

---

## 3. REST API Development (`RestApiDevelopment.java`)

### 3.1 HTTP Method & Status Code Cheat Sheet
| Operation | Endpoint | Idempotent? | Typical Success | Typical Failure |
| :--- | :--- | :---: | :--- | :--- |
| List / filter | `GET /api/v1/notes?department=...` | Yes | `200 OK` | `400 Bad Request` |
| Get one | `GET /api/v1/notes/{id}` | Yes | `200 OK` | `404 Not Found` |
| Create | `POST /api/v1/notes` | No | `201 Created` + `Location` | `400` / `409 Conflict` |
| Replace | `PUT /api/v1/notes/{id}` | Yes | `200 OK` | `400` / `404` |
| Partial update | `PATCH /api/v1/notes/{id}/status` | Usually | `200 OK` | `400` / `404` |
| Delete | `DELETE /api/v1/notes/{id}` | Yes | `204 No Content` | `404` |

### 3.2 Building Proper `Location` Headers on `201 Created`
`ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(id).toUri()` dynamically builds the resource URL using the active scheme, host, port, and context path — never hardcode `http://localhost:8080`.

### 3.3 Why Use `ConcurrentHashMap` + `AtomicLong` in In-Memory Demos?
Servlet containers handle multiple HTTP requests concurrently on separate threads. A plain `HashMap` or `long++` causes race conditions and corrupted state; `ConcurrentHashMap` and `AtomicLong` keep basic operations thread-safe.

---

## 4. Layered Architecture (`LayeredArchitecture.java`)

```text
  HTTP JSON Request
         |
         v
  [Controller]  DoctorController   -> Routing, status codes, @Valid, DTOs only
         |
         v
  [Service]     DoctorService      -> Business rules, transactions, Entity <-> DTO mapping
         |
         v
  [Repository]  DoctorRepository   -> Pure data access (no HTTP, no business rules)
         |
         v
  [Database / Storage]
```

### Why DTOs Matter (Never Expose Entities Directly)
- Prevents leaking internal columns (password hashes, audit tokens, internal IDs).
- Shields API consumers from database schema refactors.
- Avoids Jackson infinite recursion on bidirectional JPA relationships (`Patient → Appointment → Patient`).
- Lets create, update, and response shapes carry different validation annotations.

---

## 5. Validation & Global Exception Handling (`ValidationAndExceptions.java`)

### 5.1 Jakarta Bean Validation (Spring Boot 3+ uses `jakarta.*`, NOT `javax.*`)
- `@NotBlank` — rejects `null`, `""`, and whitespace-only strings (`@NotNull` allows `""`).
- `@Size(min = 2, max = 80)` — length boundaries.
- `@Email` — format check.
- `@Min(1)` / `@Max(100)` — numeric bounds.
- Triggered automatically when `@Valid` is placed before `@RequestBody` (or `@Validated` on the controller class for `@RequestParam` / `@PathVariable`).

### 5.2 Consistent Error Contract (`@RestControllerAdvice`)
Every error returns one predictable `ApiError` JSON shape (`timestamp`, `status`, `error`, `message`, `fieldErrors`):
- `MethodArgumentNotValidException` → **`400 Bad Request`** with per-field validation messages.
- `ResourceNotFoundException` → **`404 Not Found`**.
- Fallback `Exception` → **`500 Internal Server Error`** with a generic message (never leak raw stack traces or SQL errors to clients!).

---

## 6. API Documentation, SLF4J Logging & Profiles (`ApiDocumentationAndLogging.java`)

### 6.1 OpenAPI 3 / Swagger (`springdoc-openapi` 2.x for Spring Boot 3.3)
- Use `springdoc-openapi-starter-webmvc-ui` **2.x** (3.x is for Spring Boot 4).
- Configure metadata in **one single place** (`@Bean OpenAPI` with `Info`, `Contact`, `License`, `Server`) — combining `@OpenAPIDefinition` with `.info(...)` inside `@Bean` causes the bean's `Info` to silently overwrite the annotation's `Contact`.
- Document endpoints with `@Tag`, `@Operation`, `@ApiResponses`, `@Parameter`, and DTOs with `@Schema`.
- Note: list fields like `List<String> activeProfiles` work cleanly inside Java `record`s (whereas `String[]` uses reference identity for `equals`/`hashCode`/`toString`).

### 6.2 SLF4J Best Practices & MDC Correlation IDs
- Use parameterized placeholders (`log.info("action={} source={}", a, b)`) instead of string concatenation so disabled `DEBUG`/`TRACE` logs allocate zero extra strings.
- **MDC (Mapped Diagnostic Context)** attaches `correlationId` to every log line within the current request thread.
- **Two security/reliability rules to always follow:**
  1. Validate incoming `X-Correlation-Id` against `^[a-zA-Z0-9._-]{1,64}$` to block newline/log-injection attacks.
  2. Always run `MDC.remove(MDC_CORRELATION_KEY)` inside a `finally` block because Tomcat reuses worker threads across requests.
- Use `level.toUpperCase(Locale.ROOT)` so case conversion never breaks in Turkish/special locales.

### 6.3 Spring Profiles
- `@Profile("!staging & !prod")` guarantees a default `AuditSink` bean exists even if someone starts the app with no active profile or with `test` — preventing `NoSuchBeanDefinitionException` at startup.
- In production (`prod`), log metadata **keys**, never raw PII or secrets.

---

## 7. Patient Registration CRUD Assignment (`PatientRegistrationCrudApi.java`)

### 7.1 Features Demonstrated
- Full CRUD (`POST`, `GET` list, `GET/{id}`, `PUT`, `PATCH /status`, `DELETE`) with realistic validation (`@Past`, `@Pattern`, `@Email`, `@Min`/`@Max`).
- Server-side **pagination** (`page`, `size`, `totalElements`, `totalPages`, `first`, `last`), **whitelisted sorting** (prevents passing arbitrary field names), and **search filtering**.
- Deterministic sort tie-breaker: `Comparator.comparing(Patient::createdAt).thenComparing(Patient::id)` stops rows with identical timestamps from jumping across pages.

### 7.2 Edge Cases Handled
1. **Race conditions:** `register`, `update`, `updateStatus`, and `delete` synchronize on `writeLock` so concurrent requests can't insert duplicate emails or resurrect deleted records.
2. **Integer overflow in pagination:** computes `long fromIndexLong = (long) page * size` so huge `page` values never wrap negative and crash `subList`.
3. **Scoped advice:** uses `@RestControllerAdvice(assignableTypes = PatientController.class)` so this handler doesn't hijack other controllers in the same package.
4. **Multiple errors on one field:** uses `fieldErrors.merge(field, msg, (a, b) -> a + "; " + b)` instead of overwriting earlier constraint messages.
5. **Locale safety:** uses `.toLowerCase(Locale.ROOT)` for consistent email and search normalization.

---

## Interview & Self-Review Checklist
- [ ] What happens inside `@SpringBootApplication` at startup?
- [ ] Why is constructor injection preferred over `@Autowired` field injection?
- [ ] Difference between `PUT` and `PATCH`, and between `400`, `401`, `403`, `404`, and `409`?
- [ ] Why must `MDC.remove()` always sit inside `finally`?
- [ ] Why shouldn't an `@RestControllerAdvice` catch-all be left unscoped in a multi-controller project?
- [ ] How do you prevent `page * size` overflow and unstable sort ordering in pagination?
