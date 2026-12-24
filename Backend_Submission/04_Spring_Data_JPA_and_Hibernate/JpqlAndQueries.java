package com.caretrack.jpa;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Topic: JPQL & Queries
 * Sub-topics: Derived query methods, JPQL, DTO constructor projections, interface projections,
 *             JOIN FETCH, native SQL queries with pagination, @Modifying bulk updates,
 *             dynamic queries with Specification (Criteria API)
 * Reference: https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html
 */
public class JpqlAndQueries {

    public enum VisitStatus {
        SCHEDULED,
        COMPLETED,
        CANCELLED
    }

    @Entity
    @Table(name = "clinic_departments")
    public static class ClinicDepartment {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false, unique = true, length = 20)
        private String code;

        @Column(nullable = false, length = 80)
        private String name;

        protected ClinicDepartment() {
        }

        public ClinicDepartment(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public Long getId() {
            return id;
        }

        public String getCode() {
            return code;
        }

        public String getName() {
            return name;
        }
    }

    @Entity
    @Table(name = "visits")
    public static class VisitRecord {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false, length = 32)
        private String patientMrn;

        @Column(nullable = false)
        private LocalDate visitDate;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 20)
        private VisitStatus status;

        @Column(nullable = false, precision = 10, scale = 2)
        private BigDecimal fee;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "department_id", nullable = false)
        private ClinicDepartment department;

        protected VisitRecord() {
        }

        public VisitRecord(String patientMrn, LocalDate visitDate, VisitStatus status, BigDecimal fee,
                ClinicDepartment department) {
            this.patientMrn = patientMrn;
            this.visitDate = visitDate;
            this.status = status;
            this.fee = fee;
            this.department = department;
        }

        public Long getId() {
            return id;
        }

        public String getPatientMrn() {
            return patientMrn;
        }

        public LocalDate getVisitDate() {
            return visitDate;
        }

        public VisitStatus getStatus() {
            return status;
        }

        public BigDecimal getFee() {
            return fee;
        }

        public ClinicDepartment getDepartment() {
            return department;
        }
    }

    // 1. DTO PROJECTION (record)
    public record VisitSummaryDto(
            Long id,
            String patientMrn,
            String departmentName,
            LocalDate visitDate,
            VisitStatus status,
            BigDecimal fee) {
    }

    // 2. INTERFACE-BASED CLOSED PROJECTION
    public interface VisitProjection {
        Long getId();
        String getPatientMrn();
        LocalDate getVisitDate();
        VisitStatus getStatus();
    }

    // 3. REPOSITORY SHOWCASING DERIVED, JPQL, NATIVE, MODIFYING & SPECIFICATION QUERIES
    public interface VisitRepository extends JpaRepository<VisitRecord, Long>, JpaSpecificationExecutor<VisitRecord> {

        // Derived query method
        List<VisitRecord> findByDepartment_CodeAndStatusOrderByVisitDateDesc(String code, VisitStatus status);

        // JPQL with JOIN FETCH to eagerly initialize department in a single SQL query
        @Query("""
                SELECT v FROM VisitRecord v
                JOIN FETCH v.department d
                WHERE d.code = :deptCode
                  AND v.visitDate BETWEEN :fromDate AND :toDate
                ORDER BY v.visitDate DESC
                """)
        List<VisitRecord> findWithDepartmentBetween(
                @Param("deptCode") String deptCode,
                @Param("fromDate") LocalDate fromDate,
                @Param("toDate") LocalDate toDate);

        // JPQL constructor expression (nested static types use binary '$' notation in JPQL)
        @Query("""
                SELECT new com.caretrack.jpa.JpqlAndQueries$VisitSummaryDto(
                    v.id, v.patientMrn, d.name, v.visitDate, v.status, v.fee)
                FROM VisitRecord v
                JOIN v.department d
                WHERE v.status = :status
                """)
        Page<VisitSummaryDto> findSummariesByStatus(@Param("status") VisitStatus status, Pageable pageable);

        // Interface projection query
        @Query("SELECT v.id AS id, v.patientMrn AS patientMrn, v.visitDate AS visitDate, v.status AS status "
                + "FROM VisitRecord v WHERE v.patientMrn = :mrn")
        List<VisitProjection> findProjectedByMrn(@Param("mrn") String mrn);

        // Native SQL query (MySQL 8) with explicit countQuery for pagination.
        // Pass an unsorted Pageable (or sort using snake_case SQL column names) to avoid duplicate ORDER BY clauses.
        @Query(
                value = """
                        SELECT v.* FROM visits v
                        INNER JOIN clinic_departments d ON d.id = v.department_id
                        WHERE d.code = :deptCode AND v.fee >= :minFee
                        """,
                countQuery = """
                        SELECT COUNT(*) FROM visits v
                        INNER JOIN clinic_departments d ON d.id = v.department_id
                        WHERE d.code = :deptCode AND v.fee >= :minFee
                        """,
                nativeQuery = true)
        Page<VisitRecord> findHighValueVisitsNative(
                @Param("deptCode") String deptCode,
                @Param("minFee") BigDecimal minFee,
                Pageable pageable);

        // Bulk JPQL update: clears Persistence Context so subsequent reads stay consistent
        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("""
                UPDATE VisitRecord v
                SET v.status = :newStatus
                WHERE v.status = :oldStatus AND v.visitDate < :cutoffDate
                """)
        int cancelStaleScheduledVisits(
                @Param("oldStatus") VisitStatus oldStatus,
                @Param("newStatus") VisitStatus newStatus,
                @Param("cutoffDate") LocalDate cutoffDate);
    }

    // 4. REUSABLE DYNAMIC FILTER SPECIFICATIONS (JPA Criteria API)
    public static final class VisitSpecifications {

        private VisitSpecifications() {
        }

        public static Specification<VisitRecord> buildFilter(
                String departmentCode,
                VisitStatus status,
                LocalDate fromDate,
                LocalDate toDate,
                BigDecimal minFee) {

            return (root, query, cb) -> {
                List<Predicate> predicates = new ArrayList<>();
                if (departmentCode != null && !departmentCode.isBlank()) {
                    predicates.add(cb.equal(root.get("department").get("code"), departmentCode));
                }
                if (status != null) {
                    predicates.add(cb.equal(root.get("status"), status));
                }
                if (fromDate != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("visitDate"), fromDate));
                }
                if (toDate != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("visitDate"), toDate));
                }
                if (minFee != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("fee"), minFee));
                }
                return cb.and(predicates.toArray(Predicate[]::new));
            };
        }
    }

    // 5. QUERY SERVICE
    @Service
    public static class VisitQueryService {

        private final VisitRepository visitRepository;

        public VisitQueryService(VisitRepository visitRepository) {
            this.visitRepository = visitRepository;
        }

        @Transactional(readOnly = true)
        public Page<VisitRecord> searchVisits(
                String departmentCode,
                VisitStatus status,
                LocalDate fromDate,
                LocalDate toDate,
                BigDecimal minFee,
                Pageable pageable) {
            Specification<VisitRecord> spec = VisitSpecifications.buildFilter(
                    departmentCode, status, fromDate, toDate, minFee);
            return visitRepository.findAll(spec, pageable);
        }

        @Transactional
        public int expireOldScheduledVisits(LocalDate cutoffDate) {
            return visitRepository.cancelStaleScheduledVisits(
                    VisitStatus.SCHEDULED, VisitStatus.CANCELLED, cutoffDate);
        }
    }
}
