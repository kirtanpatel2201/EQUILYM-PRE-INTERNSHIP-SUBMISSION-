package com.caretrack.jpa;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Topic: JPA + MySQL Integration Assignment
 * Sub-topics: End-to-end Spring Data JPA + MySQL 8 CRUD, entity relationships,
 *             @EntityGraph, pagination, @Transactional boundaries, REST integration
 * Stack: Java 21, Spring Boot 3.3+, Hibernate 6, Jakarta EE 10, MySQL 8
 */
public class JpaMysqlIntegrationAssignment {

    public enum AppointmentStatus {
        BOOKED,
        COMPLETED,
        CANCELLED
    }

    // 1. JPA ENTITIES
    @Entity
    @Table(
            name = "ct_patients",
            indexes = @Index(name = "idx_ct_patients_email", columnList = "email", unique = true))
    public static class Patient {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false, unique = true, length = 36, updatable = false)
        private String mrn;

        @Column(nullable = false, length = 100)
        private String fullName;

        // Uniqueness enforced by idx_ct_patients_email on @Table (avoids duplicate MySQL unique index)
        @Column(nullable = false, length = 120)
        private String email;

        @Column(nullable = false)
        private LocalDate dateOfBirth;

        @OneToMany(mappedBy = "patient", cascade = CascadeType.ALL, orphanRemoval = true)
        private List<Appointment> appointments = new ArrayList<>();

        @Version
        private Long version;

        @Column(nullable = false, updatable = false)
        private Instant createdAt;

        @Column(nullable = false)
        private Instant updatedAt;

        protected Patient() {
        }

        public Patient(String mrn, String fullName, String email, LocalDate dateOfBirth) {
            this.mrn = mrn;
            this.fullName = fullName;
            this.email = email;
            this.dateOfBirth = dateOfBirth;
        }

        @PrePersist
        void onCreate() {
            Instant now = Instant.now();
            this.createdAt = now;
            this.updatedAt = now;
        }

        @PreUpdate
        void onUpdate() {
            this.updatedAt = Instant.now();
        }

        public void addAppointment(Appointment appointment) {
            if (appointment == null) {
                return;
            }
            appointments.add(appointment);
            appointment.setPatient(this);
        }

        public Long getId() {
            return id;
        }

        public String getMrn() {
            return mrn;
        }

        public String getFullName() {
            return fullName;
        }

        public String getEmail() {
            return email;
        }

        public LocalDate getDateOfBirth() {
            return dateOfBirth;
        }

        public List<Appointment> getAppointments() {
            return Collections.unmodifiableList(appointments);
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        public Instant getUpdatedAt() {
            return updatedAt;
        }
    }

    @Entity
    @Table(
            name = "ct_appointments",
            indexes = @Index(name = "idx_ct_appointments_patient_date", columnList = "patient_id, scheduled_at"))
    public static class Appointment {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "patient_id", nullable = false)
        private Patient patient;

        @Column(nullable = false, length = 80)
        private String department;

        @Column(name = "scheduled_at", nullable = false)
        private LocalDateTime scheduledAt;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 20)
        private AppointmentStatus status = AppointmentStatus.BOOKED;

        protected Appointment() {
        }

        public Appointment(String department, LocalDateTime scheduledAt) {
            this.department = department;
            this.scheduledAt = scheduledAt;
        }

        public Long getId() {
            return id;
        }

        public Patient getPatient() {
            return patient;
        }

        void setPatient(Patient patient) {
            this.patient = patient;
        }

        public String getDepartment() {
            return department;
        }

        public LocalDateTime getScheduledAt() {
            return scheduledAt;
        }

        public AppointmentStatus getStatus() {
            return status;
        }
    }

    // 2. REPOSITORIES
    public interface PatientRepository extends JpaRepository<Patient, Long> {

        Optional<Patient> findByEmailIgnoreCase(String email);

        boolean existsByEmailIgnoreCase(String email);

        @EntityGraph(attributePaths = "appointments")
        Optional<Patient> findWithAppointmentsById(Long id);

        @Query("""
                SELECT p FROM Patient p
                WHERE (:keyword IS NULL OR :keyword = ''
                       OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                       OR LOWER(p.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                       OR LOWER(p.mrn) LIKE LOWER(CONCAT('%', :keyword, '%')))
                """)
        Page<Patient> search(@Param("keyword") String keyword, Pageable pageable);
    }

    public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
        List<Appointment> findByPatientIdOrderByScheduledAtDesc(Long patientId);
    }

    // 3. DTOs & EXCEPTIONS
    public record RegisterPatientRequest(
            @NotBlank @Size(min = 2, max = 100) String fullName,
            @NotBlank @Email @Size(max = 120) String email,
            @NotNull @Past LocalDate dateOfBirth) {
    }

    public record ScheduleAppointmentRequest(
            @NotBlank @Size(max = 80) String department,
            @NotNull @Future LocalDateTime scheduledAt) {
    }

    public record AppointmentDto(Long id, String department, LocalDateTime scheduledAt, AppointmentStatus status) {
        static AppointmentDto from(Appointment a) {
            return new AppointmentDto(a.getId(), a.getDepartment(), a.getScheduledAt(), a.getStatus());
        }
    }

    public record PatientDto(
            Long id,
            String mrn,
            String fullName,
            String email,
            LocalDate dateOfBirth,
            Instant createdAt,
            List<AppointmentDto> appointments) {

        static PatientDto summary(Patient p) {
            return new PatientDto(
                    p.getId(), p.getMrn(), p.getFullName(), p.getEmail(),
                    p.getDateOfBirth(), p.getCreatedAt(), List.of());
        }

        static PatientDto withAppointments(Patient p) {
            List<AppointmentDto> items = p.getAppointments().stream().map(AppointmentDto::from).toList();
            return new PatientDto(
                    p.getId(), p.getMrn(), p.getFullName(), p.getEmail(),
                    p.getDateOfBirth(), p.getCreatedAt(), items);
        }
    }

    public record ApiError(Instant timestamp, int status, String error, String message) {
    }

    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String message) {
            super(message);
        }
    }

    public static class DuplicatePatientException extends RuntimeException {
        public DuplicatePatientException(String message) {
            super(message);
        }
    }

    // 4. SERVICE LAYER
    @Service
    public static class ClinicService {

        private final PatientRepository patientRepository;
        private final AppointmentRepository appointmentRepository;

        public ClinicService(PatientRepository patientRepository, AppointmentRepository appointmentRepository) {
            this.patientRepository = patientRepository;
            this.appointmentRepository = appointmentRepository;
        }

        @Transactional
        public PatientDto registerPatient(RegisterPatientRequest request) {
            String email = request.email().trim().toLowerCase();
            if (patientRepository.existsByEmailIgnoreCase(email)) {
                throw new DuplicatePatientException("Patient already exists with email: " + email);
            }
            String mrn = "MRN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            Patient saved = patientRepository.save(
                    new Patient(mrn, request.fullName().trim(), email, request.dateOfBirth()));
            return PatientDto.summary(saved);
        }

        @Transactional(readOnly = true)
        public Page<PatientDto> listPatients(String keyword, Pageable pageable) {
            return patientRepository.search(keyword, pageable).map(PatientDto::summary);
        }

        @Transactional(readOnly = true)
        public PatientDto getPatientWithAppointments(Long id) {
            Patient patient = patientRepository.findWithAppointmentsById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + id));
            return PatientDto.withAppointments(patient);
        }

        @Transactional
        public AppointmentDto scheduleAppointment(Long patientId, ScheduleAppointmentRequest request) {
            Patient patient = patientRepository.findById(patientId)
                    .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));
            Appointment appointment = new Appointment(request.department().trim(), request.scheduledAt());
            patient.addAppointment(appointment);
            Appointment saved = appointmentRepository.save(appointment);
            return AppointmentDto.from(saved);
        }

        @Transactional
        public void deletePatient(Long id) {
            if (!patientRepository.existsById(id)) {
                throw new ResourceNotFoundException("Patient not found: " + id);
            }
            patientRepository.deleteById(id);
        }
    }

    // 5. REST CONTROLLER
    @RestController
    @RequestMapping("/api/v1/clinic/patients")
    public static class ClinicController {

        private final ClinicService clinicService;

        public ClinicController(ClinicService clinicService) {
            this.clinicService = clinicService;
        }

        @PostMapping
        public ResponseEntity<PatientDto> register(@Valid @RequestBody RegisterPatientRequest request) {
            PatientDto created = clinicService.registerPatient(request);
            URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                    .path("/{id}")
                    .buildAndExpand(created.id())
                    .toUri();
            return ResponseEntity.created(location).body(created);
        }

        @GetMapping
        public ResponseEntity<Page<PatientDto>> list(
                @RequestParam(required = false) String keyword,
                @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
            return ResponseEntity.ok(clinicService.listPatients(keyword, pageable));
        }

        @GetMapping("/{id}")
        public ResponseEntity<PatientDto> getById(@PathVariable Long id) {
            return ResponseEntity.ok(clinicService.getPatientWithAppointments(id));
        }

        @PostMapping("/{id}/appointments")
        public ResponseEntity<AppointmentDto> schedule(
                @PathVariable Long id,
                @Valid @RequestBody ScheduleAppointmentRequest request) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(clinicService.scheduleAppointment(id, request));
        }

        @DeleteMapping("/{id}")
        public ResponseEntity<Void> delete(@PathVariable Long id) {
            clinicService.deletePatient(id);
            return ResponseEntity.noContent().build();
        }
    }

    // 6. EXCEPTION HANDLER (scoped to ClinicController so it does not swallow other controllers' errors)
    @RestControllerAdvice(assignableTypes = ClinicController.class)
    public static class ClinicExceptionHandler {

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
            String details = ex.getBindingResult().getFieldErrors().stream()
                    .map(err -> err.getField() + ": " + err.getDefaultMessage())
                    .reduce((a, b) -> a + "; " + b)
                    .orElse("Invalid request payload");
            return ResponseEntity.badRequest()
                    .body(new ApiError(Instant.now(), 400, "Validation Failed", details));
        }

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiError(Instant.now(), 404, "Not Found", ex.getMessage()));
        }

        @ExceptionHandler({DuplicatePatientException.class, DataIntegrityViolationException.class})
        public ResponseEntity<ApiError> handleConflict(RuntimeException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiError(Instant.now(), 409, "Conflict", ex.getMessage()));
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiError> handleUnexpected(Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiError(Instant.now(), 500, "Internal Server Error",
                            "Unexpected error (" + ex.getClass().getSimpleName() + ")"));
        }
    }

    /*
     * Sample MySQL 8 + HikariCP configuration (application.yml):
     *
     * spring:
     *   datasource:
     *     url: jdbc:mysql://${DB_HOST:localhost}:3306/caretrack?useSSL=true&serverTimezone=UTC
     *     username: ${DB_USER:caretrack_app}
     *     password: ${DB_PASSWORD}
     *     hikari:
     *       maximum-pool-size: 10
     *       minimum-idle: 2
     *       connection-timeout: 5000
     *   jpa:
     *     open-in-view: false
     *     hibernate:
     *       ddl-auto: validate          # Manage schema via Flyway / Liquibase migrations
     *     properties:
     *       hibernate:
     *         dialect: org.hibernate.dialect.MySQLDialect
     *         format_sql: true
     */
}
