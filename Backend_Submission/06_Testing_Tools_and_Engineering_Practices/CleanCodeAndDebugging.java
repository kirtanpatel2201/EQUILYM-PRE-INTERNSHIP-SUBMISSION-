package com.caretrack.engineering;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

/**
 * Topic: Clean Code & Debugging Practices
 * Sub-topics: Guard clauses, SRP, avoiding magic numbers, immutable records,
 *             strategy/policy dispatch, contextual exceptions, SLF4J + MDC debugging
 *
 * Debugging Checklist:
 *  1. Read the ROOT CAUSE ("Caused by:") at the bottom of a stack trace first.
 *  2. Reproduce deterministically with a minimal failing unit test before fixing.
 *  3. Use conditional breakpoints and Evaluate Expression instead of ad-hoc printlns.
 *  4. Propagate a correlationId in MDC across HTTP requests and Kafka messages.
 *  5. Inspect /actuator/health, /actuator/metrics, and thread dumps for stalls/leaks.
 */
public class CleanCodeAndDebugging {

    private static final Logger log = LoggerFactory.getLogger(CleanCodeAndDebugging.class);

    private static final BigDecimal SENIOR_DISCOUNT_RATE = new BigDecimal("0.15");
    private static final BigDecimal INSURED_DISCOUNT_RATE = new BigDecimal("0.20");
    private static final int SENIOR_AGE_THRESHOLD = 65;

    // 1. IMMUTABLE DOMAIN TYPES
    public enum VisitPriority {
        EMERGENCY,
        URGENT,
        ROUTINE
    }

    public record BillingInput(
            String mrn,
            BigDecimal baseFee,
            int patientAge,
            boolean insured,
            VisitPriority priority) {

        public BillingInput {
            Objects.requireNonNull(mrn, "mrn must not be null");
            Objects.requireNonNull(baseFee, "baseFee must not be null");
            Objects.requireNonNull(priority, "priority must not be null");
            if (mrn.isBlank()) {
                throw new IllegalArgumentException("mrn must not be blank");
            }
            if (baseFee.signum() < 0) {
                throw new IllegalArgumentException("baseFee must not be negative");
            }
            if (patientAge < 0 || patientAge > 130) {
                throw new IllegalArgumentException("patientAge out of valid range: " + patientAge);
            }
        }
    }

    public record TriageInstruction(VisitPriority priority, int maxWaitMinutes, String assignedZone) {
    }

    // 2. CLEAN POLICY LOOKUP (replaces long, error-prone if/else chains)
    private static final Map<VisitPriority, TriageInstruction> TRIAGE_POLICIES = Map.of(
            VisitPriority.EMERGENCY, new TriageInstruction(VisitPriority.EMERGENCY, 0, "RESUSCITATION_BAY"),
            VisitPriority.URGENT, new TriageInstruction(VisitPriority.URGENT, 30, "ACUTE_CARE"),
            VisitPriority.ROUTINE, new TriageInstruction(VisitPriority.ROUTINE, 120, "GENERAL_OPD"));

    public TriageInstruction resolveTriage(VisitPriority priority) {
        Objects.requireNonNull(priority, "priority must not be null");
        TriageInstruction instruction = TRIAGE_POLICIES.get(priority);
        if (instruction == null) {
            throw new IllegalStateException("No triage policy configured for priority: " + priority);
        }
        return instruction;
    }

    // 3. COHESIVE, READABLE BILLING CALCULATION (flat logic, clear helper names)
    public BigDecimal calculateFinalFee(BillingInput input) {
        Objects.requireNonNull(input, "billing input must not be null");

        BigDecimal discountRate = determineDiscountRate(input.patientAge(), input.insured());
        BigDecimal discountAmount = input.baseFee().multiply(discountRate);
        BigDecimal finalFee = input.baseFee().subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);

        // Guard against subtle negative rounding edge cases
        return finalFee.signum() < 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : finalFee;
    }

    private BigDecimal determineDiscountRate(int age, boolean insured) {
        BigDecimal rate = BigDecimal.ZERO;
        if (age >= SENIOR_AGE_THRESHOLD) {
            rate = rate.add(SENIOR_DISCOUNT_RATE);
        }
        if (insured) {
            rate = rate.add(INSURED_DISCOUNT_RATE);
        }
        return rate;
    }

    // 4. CONTEXTUAL ERROR HANDLING + CORRELATED DEBUG LOGGING
    public BigDecimal calculateWithDiagnostics(BillingInput input, String correlationId) {
        java.util.Objects.requireNonNull(input, "billing input must not be null");
        String previous = MDC.get("correlationId");
        if (correlationId != null) {
            MDC.put("correlationId", correlationId);
        } else {
            MDC.remove("correlationId");
        }
        try {
            log.debug("Calculating fee for mrn={} baseFee={} age={} insured={}",
                    input.mrn(), input.baseFee(), input.patientAge(), input.insured());

            BigDecimal result = calculateFinalFee(input);
            log.info("Calculated final fee mrn={} finalFee={}", input.mrn(), result);
            return result;
        } catch (RuntimeException ex) {
            // Preserve the original exception as the cause so root-cause debugging works
            throw new IllegalStateException("Failed to calculate billing fee for mrn=" + input.mrn(), ex);
        } finally {
            if (previous == null) {
                MDC.remove("correlationId");
            } else {
                MDC.put("correlationId", previous);
            }
        }
    }
}
