package com.caretrack.jpa;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.LockModeType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.QueryHint;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Topic: Transactions & Performance
 * Sub-topics: @Transactional (readOnly, propagation, isolation, rollbackFor, timeout),
 *             optimistic locking (@Version), pessimistic locking (@Lock),
 *             N+1 mitigation (@EntityGraph), batch processing, Hibernate readOnly hints
 * Reference: https://docs.spring.io/spring-framework/reference/data-access/transaction.html
 */
public class TransactionsAndPerformance {

    @Entity
    @Table(name = "billing_accounts")
    public static class BillingAccount {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false, unique = true, length = 32)
        private String patientMrn;

        @Column(nullable = false, precision = 12, scale = 2)
        private BigDecimal balance;

        // Optimistic lock column automatically checked & incremented on every UPDATE
        @Version
        private Long version;

        protected BillingAccount() {
        }

        public BillingAccount(String patientMrn, BigDecimal balance) {
            this.patientMrn = patientMrn;
            this.balance = balance;
        }

        public void charge(BigDecimal amount) {
            Objects.requireNonNull(amount, "Charge amount must not be null");
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Charge amount must be positive");
            }
            this.balance = this.balance.add(amount);
        }

        public void applyPayment(BigDecimal amount) {
            Objects.requireNonNull(amount, "Payment amount must not be null");
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Payment amount must be positive");
            }
            if (this.balance.compareTo(amount) < 0) {
                throw new IllegalStateException("Payment exceeds outstanding balance");
            }
            this.balance = this.balance.subtract(amount);
        }

        public Long getId() {
            return id;
        }

        public String getPatientMrn() {
            return patientMrn;
        }

        public BigDecimal getBalance() {
            return balance;
        }

        public Long getVersion() {
            return version;
        }
    }

    @Entity
    @Table(name = "billing_ledger_entries")
    public static class LedgerEntry {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "account_id", nullable = false)
        private BillingAccount account;

        @Column(nullable = false, precision = 12, scale = 2)
        private BigDecimal amount;

        @Column(nullable = false, length = 30)
        private String entryType;

        @Column(nullable = false)
        private Instant createdAt;

        protected LedgerEntry() {
        }

        public LedgerEntry(BillingAccount account, BigDecimal amount, String entryType) {
            this.account = account;
            this.amount = amount;
            this.entryType = entryType;
            this.createdAt = Instant.now();
        }

        public Long getId() {
            return id;
        }

        public BillingAccount getAccount() {
            return account;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public String getEntryType() {
            return entryType;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }
    }

    @Entity
    @Table(name = "tx_audit_log")
    public static class AuditLogEntry {

        // Application-assigned UUID allows Hibernate 6 to batch JDBC INSERTs on MySQL 8
        // (GenerationType.IDENTITY disables JDBC batching).
        @Id
        @Column(nullable = false, updatable = false, length = 36)
        private String id;

        @Column(nullable = false, length = 60)
        private String action;

        @Column(nullable = false, length = 250)
        private String detail;

        @Column(nullable = false)
        private Instant occurredAt;

        protected AuditLogEntry() {
        }

        public AuditLogEntry(String action, String detail) {
            this.id = UUID.randomUUID().toString();
            this.action = action;
            this.detail = detail;
            this.occurredAt = Instant.now();
        }

        public String getId() {
            return id;
        }

        public String getAction() {
            return action;
        }

        public String getDetail() {
            return detail;
        }

        public Instant getOccurredAt() {
            return occurredAt;
        }
    }

    // REPOSITORIES
    public interface BillingAccountRepository extends JpaRepository<BillingAccount, Long> {

        Optional<BillingAccount> findByPatientMrn(String patientMrn);

        // Pessimistic write lock (SELECT ... FOR UPDATE) for high-contention balance updates
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
        @Query("SELECT a FROM BillingAccount a WHERE a.patientMrn = :mrn")
        Optional<BillingAccount> findByMrnForUpdate(@Param("mrn") String mrn);
    }

    public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

        // @EntityGraph loads account in the same SELECT, eliminating N+1 queries
        @EntityGraph(attributePaths = "account")
        @QueryHints(@QueryHint(name = "org.hibernate.readOnly", value = "true"))
        List<LedgerEntry> findTop50ByEntryTypeOrderByCreatedAtDesc(String entryType);
    }

    public interface AuditLogRepository extends JpaRepository<AuditLogEntry, Long> {
    }

    // 1. REQUIRES_NEW AUDIT WRITER (commits independently even if caller rolls back)
    @Service
    public static class AuditTransactionService {

        private final AuditLogRepository auditLogRepository;

        public AuditTransactionService(AuditLogRepository auditLogRepository) {
            this.auditLogRepository = auditLogRepository;
        }

        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public void recordAttempt(String action, String detail) {
            auditLogRepository.save(new AuditLogEntry(action, detail));
        }
    }

    // 2. TRANSACTIONAL BILLING & PERFORMANCE SERVICE
    @Service
    public static class BillingTransactionService {

        private static final int BATCH_SIZE = 50;

        private final BillingAccountRepository accountRepository;
        private final LedgerEntryRepository ledgerRepository;
        private final AuditTransactionService auditService;

        @PersistenceContext
        private EntityManager entityManager;

        public BillingTransactionService(
                BillingAccountRepository accountRepository,
                LedgerEntryRepository ledgerRepository,
                AuditTransactionService auditService) {
            this.accountRepository = accountRepository;
            this.ledgerRepository = ledgerRepository;
            this.auditService = auditService;
        }

        // Read-only transaction skips dirty-checking snapshots and enables DB read optimizations
        @Transactional(readOnly = true)
        public List<LedgerEntry> getRecentPaymentsReadOnly() {
            return ledgerRepository.findTop50ByEntryTypeOrderByCreatedAtDesc("PAYMENT");
        }

        // Optimistic locking flow: fast under low contention; retries or returns 409 on conflict
        @Transactional(
                isolation = Isolation.READ_COMMITTED,
                timeout = 5,
                rollbackFor = Exception.class)
        public BillingAccount chargeOptimistic(String mrn, BigDecimal amount) {
            auditService.recordAttempt("CHARGE_ATTEMPT", "mrn=" + mrn + ", amount=" + amount);
            BillingAccount account = accountRepository.findByPatientMrn(mrn)
                    .orElseThrow(() -> new IllegalArgumentException("Account not found: " + mrn));
            account.charge(amount);
            ledgerRepository.save(new LedgerEntry(account, amount, "CHARGE"));
            try {
                // Force flush inside try/catch if you want to translate version conflict immediately
                return accountRepository.saveAndFlush(account);
            } catch (ObjectOptimisticLockingFailureException ex) {
                throw new IllegalStateException("Concurrent update detected for MRN: " + mrn, ex);
            }
        }

        // Pessimistic locking flow: acquires row lock via SELECT ... FOR UPDATE
        @Transactional(isolation = Isolation.READ_COMMITTED, timeout = 5)
        public BillingAccount applyPaymentPessimistic(String mrn, BigDecimal amount) {
            BillingAccount locked = accountRepository.findByMrnForUpdate(mrn)
                    .orElseThrow(() -> new IllegalArgumentException("Account not found: " + mrn));
            locked.applyPayment(amount);
            ledgerRepository.save(new LedgerEntry(locked, amount, "PAYMENT"));
            return locked;
        }

        // Memory-safe batch insert: flush & clear Persistence Context every BATCH_SIZE rows
        @Transactional
        public void batchInsertAuditEntries(List<AuditLogEntry> entries) {
            for (int i = 0; i < entries.size(); i++) {
                entityManager.persist(entries.get(i));
                if ((i + 1) % BATCH_SIZE == 0) {
                    entityManager.flush();
                    entityManager.clear();
                }
            }
            if (entries.size() % BATCH_SIZE != 0) {
                entityManager.flush();
                entityManager.clear();
            }
        }
    }

    /*
     * Recommended Hibernate 6 / MySQL 8 performance settings (application.yml):
     *
     * spring:
     *   datasource:
     *     url: jdbc:mysql://localhost:3306/caretrack?rewriteBatchedStatements=true
     *   jpa:
     *     open-in-view: false          # Avoid holding DB connections during JSON serialization
     *     properties:
     *       hibernate:
     *         jdbc.batch_size: 50
     *         order_inserts: true
     *         order_updates: true
     *         default_batch_fetch_size: 25
     */
}
