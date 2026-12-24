package com.caretrack.jpa;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Topic: ORM & JPA Fundamentals
 * Sub-topics: Object-Relational Mapping, Jakarta Persistence (JPA 3.1 / Hibernate 6),
 *             @Embeddable value objects, lifecycle callbacks, EntityManager states
 *             (Transient, Managed, Detached, Removed), Spring Data JpaRepository
 * Reference: https://docs.spring.io/spring-data/jpa/reference/
 */
public class OrmAndJpaFundamentals {

    public enum RecordStatus {
        ACTIVE,
        ARCHIVED
    }

    // 1. VALUE OBJECT (@Embeddable) stored inline in the owning entity's table
    @Embeddable
    public static class Address {

        @Column(length = 120, nullable = false)
        private String line1;

        @Column(length = 60, nullable = false)
        private String city;

        @Column(length = 12, nullable = false)
        private String postalCode;

        protected Address() {
            // Required by JPA specification
        }

        public Address(String line1, String city, String postalCode) {
            this.line1 = line1;
            this.city = city;
            this.postalCode = postalCode;
        }

        public String getLine1() {
            return line1;
        }

        public String getCity() {
            return city;
        }

        public String getPostalCode() {
            return postalCode;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Address other)) return false;
            return java.util.Objects.equals(line1, other.line1)
                    && java.util.Objects.equals(city, other.city)
                    && java.util.Objects.equals(postalCode, other.postalCode);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(line1, city, postalCode);
        }
    }

    // 2. ENTITY MAPPING WITH CONSTRAINTS, INDEXES, VERSIONING & LIFECYCLE CALLBACKS
    @Entity
    @Table(
            name = "patient_records",
            uniqueConstraints = @UniqueConstraint(name = "uk_patient_records_mrn", columnNames = "mrn"),
            indexes = @Index(name = "idx_patient_records_status_email", columnList = "status, email"))
    public static class PatientRecord {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "mrn", nullable = false, length = 32, updatable = false)
        private String mrn;

        @Column(name = "full_name", nullable = false, length = 100)
        private String fullName;

        @Column(name = "email", nullable = false, length = 120)
        private String email;

        @Column(name = "date_of_birth", nullable = false)
        private LocalDate dateOfBirth;

        @Enumerated(EnumType.STRING)
        @Column(name = "status", nullable = false, length = 20)
        private RecordStatus status = RecordStatus.ACTIVE;

        @Embedded
        @AttributeOverride(name = "line1", column = @Column(name = "address_line1", length = 120, nullable = false))
        private Address address;

        @Version
        private Long version;

        @Column(name = "created_at", nullable = false, updatable = false)
        private Instant createdAt;

        @Column(name = "updated_at", nullable = false)
        private Instant updatedAt;

        // Computed property: never persisted as a database column
        @Transient
        public int getAgeYears() {
            if (dateOfBirth == null) {
                return 0;
            }
            return Period.between(dateOfBirth, LocalDate.now()).getYears();
        }

        protected PatientRecord() {
            // Required by Hibernate for proxy/entity instantiation
        }

        public PatientRecord(String mrn, String fullName, String email, LocalDate dateOfBirth, Address address) {
            this.mrn = mrn;
            this.fullName = fullName;
            this.email = email;
            this.dateOfBirth = dateOfBirth;
            this.address = address;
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

        public Long getId() {
            return id;
        }

        public String getMrn() {
            return mrn;
        }

        public String getFullName() {
            return fullName;
        }

        public void setFullName(String fullName) {
            this.fullName = fullName;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public LocalDate getDateOfBirth() {
            return dateOfBirth;
        }

        public RecordStatus getStatus() {
            return status;
        }

        public void setStatus(RecordStatus status) {
            this.status = status;
        }

        public Address getAddress() {
            return address;
        }

        public void setAddress(Address address) {
            this.address = address;
        }

        public Long getVersion() {
            return version;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        public Instant getUpdatedAt() {
            return updatedAt;
        }
    }

    // 3. SPRING DATA JPA REPOSITORY
    public interface PatientRecordRepository extends JpaRepository<PatientRecord, Long> {
        Optional<PatientRecord> findByMrn(String mrn);
        boolean existsByEmailIgnoreCase(String email);
    }

    // 4. ENTITYMANAGER LIFECYCLE DEMONSTRATION SERVICE
    @Service
    public static class EntityLifecycleService {

        @PersistenceContext
        private EntityManager entityManager;

        @Transactional
        public Long createManagedEntity(String mrn, String fullName, String email, LocalDate dob, Address address) {
            // TRANSIENT: plain Java object, not tracked by Persistence Context
            PatientRecord record = new PatientRecord(mrn, fullName, email, dob, address);

            // MANAGED: scheduled for INSERT; ID assigned via IDENTITY strategy on persist/flush
            entityManager.persist(record);
            entityManager.flush();
            return record.getId();
        }

        @Transactional
        public void updateViaDirtyChecking(Long id, String newFullName) {
            // Loaded into the Persistence Context (MANAGED)
            PatientRecord managed = entityManager.find(PatientRecord.class, id);
            if (managed == null) {
                throw new IllegalArgumentException("PatientRecord not found: " + id);
            }
            // No explicit save/update call needed: Hibernate flushes UPDATE automatically on commit
            managed.setFullName(newFullName);
        }

        @Transactional
        public PatientRecord detachAndMerge(Long id, String updatedEmail) {
            PatientRecord managed = entityManager.find(PatientRecord.class, id);
            if (managed == null) {
                throw new IllegalArgumentException("PatientRecord not found: " + id);
            }
            // DETACHED: no longer synchronized with the database
            entityManager.detach(managed);
            managed.setEmail(updatedEmail);

            // MERGED: returns a new MANAGED instance carrying the detached changes
            return entityManager.merge(managed);
        }

        @Transactional
        public void removeEntity(Long id) {
            PatientRecord managed = entityManager.find(PatientRecord.class, id);
            if (managed != null) {
                // REMOVED: scheduled for DELETE on flush/commit
                entityManager.remove(managed);
            }
        }
    }
}
