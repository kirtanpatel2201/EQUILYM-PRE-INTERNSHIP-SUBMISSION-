package com.caretrack.springboot;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Topic: Patient Registration CRUD API (Assignment)
 * Sub-topics: Full CRUD REST endpoints, Jakarta Bean Validation, pagination & sorting,
 *             layered architecture, consistent error responses
 * Stack: Java 21, Spring Boot 3.3+, Jakarta EE 10
 */
public class PatientRegistrationCrudApi {

    // 1. DOMAIN MODEL & STATUS ENUM
    public enum PatientStatus {
        ACTIVE,
        INACTIVE,
        DISCHARGED
    }

    public record Patient(
            Long id,
            String mrn,
            String firstName,
            String lastName,
            String email,
            String phone,
            LocalDate dateOfBirth,
            PatientStatus status,
            Instant createdAt,
            Instant updatedAt) {
    }

    // 2. REQUEST & RESPONSE DTOs
    public record CreatePatientRequest(
            @NotBlank(message = "First name is required")
            @Size(min = 2, max = 50, message = "First name must be 2 to 50 characters")
            String firstName,

            @NotBlank(message = "Last name is required")
            @Size(min = 2, max = 50, message = "Last name must be 2 to 50 characters")
            String lastName,

            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Phone must contain 10 to 15 digits")
            String phone,

            @NotNull(message = "Date of birth is required")
            @Past(message = "Date of birth must be in the past")
            LocalDate dateOfBirth) {
    }

    public record UpdatePatientRequest(
            @NotBlank(message = "First name is required")
            @Size(min = 2, max = 50)
            String firstName,

            @NotBlank(message = "Last name is required")
            @Size(min = 2, max = 50)
            String lastName,

            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Phone must contain 10 to 15 digits")
            String phone,

            @NotNull(message = "Date of birth is required")
            @Past(message = "Date of birth must be in the past")
            LocalDate dateOfBirth,

            @NotNull(message = "Status is required")
            PatientStatus status) {
    }

    public record UpdateStatusRequest(
            @NotNull(message = "Status is required")
            PatientStatus status) {
    }

    public record PatientResponse(
            Long id,
            String mrn,
            String fullName,
            String email,
            String phone,
            LocalDate dateOfBirth,
            PatientStatus status,
            Instant createdAt,
            Instant updatedAt) {

        public static PatientResponse from(Patient p) {
            return new PatientResponse(
                    p.id(),
                    p.mrn(),
                    p.firstName() + " " + p.lastName(),
                    p.email(),
                    p.phone(),
                    p.dateOfBirth(),
                    p.status(),
                    p.createdAt(),
                    p.updatedAt());
        }
    }

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            String sortBy,
            String direction) {
    }

    public record ApiError(
            Instant timestamp,
            int status,
            String error,
            String message,
            Map<String, String> details) {
    }

    // 3. DOMAIN EXCEPTIONS
    public static class PatientNotFoundException extends RuntimeException {
        public PatientNotFoundException(Long id) {
            super("Patient not found with id: " + id);
        }
    }

    public static class DuplicateEmailException extends RuntimeException {
        public DuplicateEmailException(String email) {
            super("A patient is already registered with email: " + email);
        }
    }

    // 4. REPOSITORY LAYER (In-Memory Thread-Safe Store)
    @Repository
    public static class InMemoryPatientRepository {

        private final Map<Long, Patient> storage = new ConcurrentHashMap<>();
        private final AtomicLong idSequence = new AtomicLong(1);

        public Patient save(Patient patient) {
            storage.put(patient.id(), patient);
            return patient;
        }

        public Long nextId() {
            return idSequence.getAndIncrement();
        }

        public Optional<Patient> findById(Long id) {
            return Optional.ofNullable(storage.get(id));
        }

        public Optional<Patient> findByEmailIgnoreCase(String email) {
            return storage.values().stream()
                    .filter(p -> p.email().equalsIgnoreCase(email))
                    .findFirst();
        }

        public List<Patient> findAll() {
            return List.copyOf(storage.values());
        }

        public boolean deleteById(Long id) {
            return storage.remove(id) != null;
        }
    }

    // 5. SERVICE LAYER (Business Rules, Pagination & Sorting)
    @Service
    public static class PatientService {

        private static final Map<String, Comparator<Patient>> SORT_COMPARATORS = Map.of(
                "id", Comparator.comparing(Patient::id),
                "firstName", Comparator.comparing(Patient::firstName, String.CASE_INSENSITIVE_ORDER),
                "lastName", Comparator.comparing(Patient::lastName, String.CASE_INSENSITIVE_ORDER),
                "email", Comparator.comparing(Patient::email, String.CASE_INSENSITIVE_ORDER),
                "createdAt", Comparator.comparing(Patient::createdAt).thenComparing(Patient::id));

        private final Object writeLock = new Object();
        private final InMemoryPatientRepository repository;

        public PatientService(InMemoryPatientRepository repository) {
            this.repository = repository;
        }

        public PatientResponse register(CreatePatientRequest request) {
            synchronized (writeLock) {
                String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
                if (repository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
                    throw new DuplicateEmailException(normalizedEmail);
                }

                Long id = repository.nextId();
                Instant now = Instant.now();
                String mrn = String.format("MRN-%06d", id);

                Patient patient = new Patient(
                        id,
                        mrn,
                        request.firstName().trim(),
                        request.lastName().trim(),
                        normalizedEmail,
                        request.phone().trim(),
                        request.dateOfBirth(),
                        PatientStatus.ACTIVE,
                        now,
                        now);

                return PatientResponse.from(repository.save(patient));
            }
        }

        public PatientResponse getById(Long id) {
            Patient patient = repository.findById(id)
                    .orElseThrow(() -> new PatientNotFoundException(id));
            return PatientResponse.from(patient);
        }

        public PageResponse<PatientResponse> search(
                String query,
                PatientStatus status,
                int page,
                int size,
                String sortBy,
                String direction) {

            String safeSortKey = SORT_COMPARATORS.containsKey(sortBy) ? sortBy : "id";
            Comparator<Patient> comparator = SORT_COMPARATORS.get(safeSortKey);
            boolean descending = "desc".equalsIgnoreCase(direction);
            if (descending) {
                comparator = comparator.reversed();
            }

            if (size <= 0 || page < 0) {
                throw new IllegalArgumentException("Page must be >= 0 and size must be >= 1");
            }
            String loweredQuery = (query == null || query.isBlank()) ? null : query.trim().toLowerCase(Locale.ROOT);

            List<Patient> filtered = repository.findAll().stream()
                    .filter(p -> status == null || p.status() == status)
                    .filter(p -> matchesQuery(p, loweredQuery))
                    .sorted(comparator)
                    .toList();

            long totalElements = filtered.size();
            int totalPages = (int) Math.ceil((double) totalElements / size);
            long fromIndexLong = (long) page * size;
            List<PatientResponse> content;
            if (fromIndexLong >= filtered.size()) {
                content = List.of();
            } else {
                int fromIndex = (int) fromIndexLong;
                int toIndex = (int) Math.min(fromIndexLong + size, filtered.size());
                content = filtered.subList(fromIndex, toIndex).stream()
                        .map(PatientResponse::from)
                        .toList();
            }

            return new PageResponse<>(
                    content,
                    page,
                    size,
                    totalElements,
                    totalPages,
                    page == 0,
                    totalPages == 0 || page >= totalPages - 1,
                    safeSortKey,
                    descending ? "desc" : "asc");
        }

        public PatientResponse update(Long id, UpdatePatientRequest request) {
            synchronized (writeLock) {
                Patient existing = repository.findById(id)
                        .orElseThrow(() -> new PatientNotFoundException(id));

                String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
                repository.findByEmailIgnoreCase(normalizedEmail)
                        .filter(other -> !other.id().equals(id))
                        .ifPresent(other -> {
                            throw new DuplicateEmailException(normalizedEmail);
                        });

                Patient updated = new Patient(
                        existing.id(),
                        existing.mrn(),
                        request.firstName().trim(),
                        request.lastName().trim(),
                        normalizedEmail,
                        request.phone().trim(),
                        request.dateOfBirth(),
                        request.status(),
                        existing.createdAt(),
                        Instant.now());

                return PatientResponse.from(repository.save(updated));
            }
        }

        public PatientResponse updateStatus(Long id, PatientStatus newStatus) {
            synchronized (writeLock) {
                Patient existing = repository.findById(id)
                        .orElseThrow(() -> new PatientNotFoundException(id));

                Patient updated = new Patient(
                        existing.id(),
                        existing.mrn(),
                        existing.firstName(),
                        existing.lastName(),
                        existing.email(),
                        existing.phone(),
                        existing.dateOfBirth(),
                        newStatus,
                        existing.createdAt(),
                        Instant.now());

                return PatientResponse.from(repository.save(updated));
            }
        }

        public void delete(Long id) {
            synchronized (writeLock) {
                if (!repository.deleteById(id)) {
                    throw new PatientNotFoundException(id);
                }
            }
        }

        private boolean matchesQuery(Patient p, String loweredQuery) {
            if (loweredQuery == null) {
                return true;
            }
            return p.firstName().toLowerCase(Locale.ROOT).contains(loweredQuery)
                    || p.lastName().toLowerCase(Locale.ROOT).contains(loweredQuery)
                    || p.email().toLowerCase(Locale.ROOT).contains(loweredQuery)
                    || p.mrn().toLowerCase(Locale.ROOT).contains(loweredQuery);
        }
    }

    // 6. REST CONTROLLER
    @RestController
    @Validated
    @RequestMapping("/api/v1/patients")
    public static class PatientController {

        private final PatientService patientService;

        public PatientController(PatientService patientService) {
            this.patientService = patientService;
        }

        // POST /api/v1/patients -> 201 Created + Location header
        @PostMapping
        public ResponseEntity<PatientResponse> registerPatient(
                @Valid @RequestBody CreatePatientRequest request) {
            PatientResponse created = patientService.register(request);
            URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                    .path("/{id}")
                    .buildAndExpand(created.id())
                    .toUri();
            return ResponseEntity.created(location).body(created);
        }

        // GET /api/v1/patients?query=sharma&status=ACTIVE&page=0&size=10&sortBy=lastName&direction=asc
        @GetMapping
        public ResponseEntity<PageResponse<PatientResponse>> listPatients(
                @RequestParam(required = false) String query,
                @RequestParam(required = false) PatientStatus status,
                @RequestParam(defaultValue = "0") @Min(0) int page,
                @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
                @RequestParam(defaultValue = "id") String sortBy,
                @RequestParam(defaultValue = "asc") String direction) {
            return ResponseEntity.ok(patientService.search(query, status, page, size, sortBy, direction));
        }

        // GET /api/v1/patients/{id} -> 200 OK or 404 Not Found
        @GetMapping("/{id}")
        public ResponseEntity<PatientResponse> getPatient(@PathVariable @Min(1) Long id) {
            return ResponseEntity.ok(patientService.getById(id));
        }

        // PUT /api/v1/patients/{id} -> 200 OK (full replacement)
        @PutMapping("/{id}")
        public ResponseEntity<PatientResponse> updatePatient(
                @PathVariable @Min(1) Long id,
                @Valid @RequestBody UpdatePatientRequest request) {
            return ResponseEntity.ok(patientService.update(id, request));
        }

        // PATCH /api/v1/patients/{id}/status -> 200 OK (partial status update)
        @PatchMapping("/{id}/status")
        public ResponseEntity<PatientResponse> updatePatientStatus(
                @PathVariable @Min(1) Long id,
                @Valid @RequestBody UpdateStatusRequest request) {
            return ResponseEntity.ok(patientService.updateStatus(id, request.status()));
        }

        // DELETE /api/v1/patients/{id} -> 204 No Content
        @DeleteMapping("/{id}")
        public ResponseEntity<Void> deletePatient(@PathVariable @Min(1) Long id) {
            patientService.delete(id);
            return ResponseEntity.noContent().build();
        }
    }

    // 7. GLOBAL EXCEPTION HANDLER
    @RestControllerAdvice(assignableTypes = PatientController.class)
    public static class PatientApiExceptionHandler {

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiError> handleBodyValidation(MethodArgumentNotValidException ex) {
            Map<String, String> fieldErrors = new LinkedHashMap<>();
            for (FieldError error : ex.getBindingResult().getFieldErrors()) {
                String msg = error.getDefaultMessage() != null ? error.getDefaultMessage() : "Invalid value";
                fieldErrors.merge(error.getField(), msg, (existing, added) -> existing + "; " + added);
            }
            return ResponseEntity.badRequest().body(new ApiError(
                    Instant.now(),
                    HttpStatus.BAD_REQUEST.value(),
                    "Validation Failed",
                    "Request body contains invalid fields",
                    fieldErrors));
        }

        @ExceptionHandler(ConstraintViolationException.class)
        public ResponseEntity<ApiError> handleParamValidation(ConstraintViolationException ex) {
            Map<String, String> violations = new LinkedHashMap<>();
            ex.getConstraintViolations().forEach(v ->
                    violations.put(v.getPropertyPath().toString(), v.getMessage()));
            return ResponseEntity.badRequest().body(new ApiError(
                    Instant.now(),
                    HttpStatus.BAD_REQUEST.value(),
                    "Invalid Parameters",
                    "One or more query/path parameters are invalid",
                    violations));
        }

        @ExceptionHandler(PatientNotFoundException.class)
        public ResponseEntity<ApiError> handleNotFound(PatientNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
                    Instant.now(),
                    HttpStatus.NOT_FOUND.value(),
                    "Not Found",
                    ex.getMessage(),
                    Map.of()));
        }

        @ExceptionHandler(DuplicateEmailException.class)
        public ResponseEntity<ApiError> handleDuplicate(DuplicateEmailException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
                    Instant.now(),
                    HttpStatus.CONFLICT.value(),
                    "Conflict",
                    ex.getMessage(),
                    Map.of()));
        }
    }
}
