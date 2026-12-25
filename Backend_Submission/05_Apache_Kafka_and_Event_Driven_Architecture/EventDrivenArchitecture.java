package com.caretrack.kafka;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Topic: Event-Driven Architecture (EDA)
 * Sub-topics: Domain events, sealed event contracts, Event-Carried State Transfer,
 *             loose coupling & fan-out, eventual consistency, transactional outbox model,
 *             idempotent consumers for at-least-once delivery
 * Reference: https://microservices.io/patterns/data/transactional-outbox.html
 */
public class EventDrivenArchitecture {

    // 1. SEALED DOMAIN EVENT CONTRACT (Java 21)
    public sealed interface CareTrackEvent
            permits PatientRegisteredEvent, AppointmentScheduledEvent, LabResultReadyEvent {
        UUID eventId();
        String eventType();
        String aggregateId();
        Instant occurredAt();
        String correlationId();
        int schemaVersion();
    }

    public record PatientRegisteredEvent(
            UUID eventId,
            String eventType,
            String aggregateId,
            Instant occurredAt,
            String correlationId,
            int schemaVersion,
            String mrn,
            String email) implements CareTrackEvent {

        public static PatientRegisteredEvent of(String mrn, String email, String correlationId) {
            return new PatientRegisteredEvent(
                    UUID.randomUUID(), "patient.registered", mrn, Instant.now(), correlationId, 1, mrn, email);
        }
    }

    public record AppointmentScheduledEvent(
            UUID eventId,
            String eventType,
            String aggregateId,
            Instant occurredAt,
            String correlationId,
            int schemaVersion,
            Long appointmentId,
            String mrn,
            String department,
            LocalDateTime scheduledAt) implements CareTrackEvent {
    }

    public record LabResultReadyEvent(
            UUID eventId,
            String eventType,
            String aggregateId,
            Instant occurredAt,
            String correlationId,
            int schemaVersion,
            String labOrderId,
            String mrn,
            boolean critical) implements CareTrackEvent {
    }

    // 2. TRANSACTIONAL OUTBOX RECORD
    // Persisted in the same DB transaction as the domain write, then relayed to Kafka
    // by a background poller or CDC (e.g., Debezium) to guarantee no lost events.
    public record OutboxMessage(
            UUID id,
            String aggregateType,
            String aggregateId,
            String eventType,
            String topic,
            String payloadJson,
            Instant createdAt,
            boolean published) {
    }

    // 3. PRODUCER: emits domain events instead of calling every downstream service directly
    @Service
    public static class RegistrationEventProducer {

        private static final Logger log = LoggerFactory.getLogger(RegistrationEventProducer.class);
        private final ApplicationEventPublisher eventPublisher;

        public RegistrationEventProducer(ApplicationEventPublisher eventPublisher) {
            this.eventPublisher = eventPublisher;
        }

        public PatientRegisteredEvent publishPatientRegistered(String mrn, String email, String correlationId) {
            // In production: save Patient + OutboxMessage atomically inside one @Transactional method
            PatientRegisteredEvent event = PatientRegisteredEvent.of(mrn, email, correlationId);
            log.info("Publishing event type={} eventId={} mrn={}", event.eventType(), event.eventId(), mrn);
            eventPublisher.publishEvent(event);
            return event;
        }
    }

    // 4. IDEMPOTENT CONSUMER HELPER
    // Brokers guarantee at-least-once delivery; consumers must deduplicate per consumer + eventId
    // so one consumer marking an event seen never drops it for other downstream fan-out consumers.
    @Component
    public static class ProcessedEventStore {

        private record ProcessedKey(String consumerName, UUID eventId) {
        }

        private final Set<ProcessedKey> processedKeys = ConcurrentHashMap.newKeySet();

        public boolean markIfFirstTime(String consumerName, UUID eventId) {
            if (eventId == null) {
                throw new IllegalArgumentException("eventId must not be null");
            }
            return processedKeys.add(new ProcessedKey(consumerName, eventId));
        }
    }

    // 5. INDEPENDENT DOWNSTREAM CONSUMERS (FAN-OUT)
    @Component
    public static class NotificationConsumer {

        private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);
        private static final String CONSUMER_NAME = "notification";
        private final ProcessedEventStore processedEventStore;

        public NotificationConsumer(ProcessedEventStore processedEventStore) {
            this.processedEventStore = processedEventStore;
        }

        // AFTER_COMMIT ensures welcome email is only triggered if DB registration succeeds
        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
        public void onPatientRegistered(PatientRegisteredEvent event) {
            if (!processedEventStore.markIfFirstTime(CONSUMER_NAME, event.eventId())) {
                log.debug("Skipping duplicate eventId={}", event.eventId());
                return;
            }
            log.info("[Notification] Sending welcome email to mrn={} correlationId={}",
                    event.mrn(), event.correlationId());
        }

        @EventListener
        public void onLabResultReady(LabResultReadyEvent event) {
            if (!processedEventStore.markIfFirstTime(CONSUMER_NAME, event.eventId())) {
                log.debug("Skipping duplicate lab eventId={}", event.eventId());
                return;
            }
            if (event.critical()) {
                log.warn("[Notification] Sending urgent alert for labOrderId={} mrn={}",
                        event.labOrderId(), event.mrn());
            } else {
                log.info("[Notification] Sending routine lab alert for labOrderId={}", event.labOrderId());
            }
        }
    }

    @Component
    public static class BillingAccountConsumer {

        private static final Logger log = LoggerFactory.getLogger(BillingAccountConsumer.class);
        private static final String CONSUMER_NAME = "billing";
        private final ProcessedEventStore processedEventStore;

        public BillingAccountConsumer(ProcessedEventStore processedEventStore) {
            this.processedEventStore = processedEventStore;
        }

        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
        public void initializeAccount(PatientRegisteredEvent event) {
            if (!processedEventStore.markIfFirstTime(CONSUMER_NAME, event.eventId())) {
                log.debug("Skipping duplicate billing eventId={}", event.eventId());
                return;
            }
            log.info("[Billing] Initializing zero-balance billing account for mrn={}", event.mrn());
        }
    }

    @Component
    public static class AnalyticsConsumer {

        private static final Logger log = LoggerFactory.getLogger(AnalyticsConsumer.class);
        private static final String CONSUMER_NAME = "analytics";
        private final ProcessedEventStore processedEventStore;

        public AnalyticsConsumer(ProcessedEventStore processedEventStore) {
            this.processedEventStore = processedEventStore;
        }

        // Pattern matching switch over sealed event hierarchy guarantees exhaustive handling
        @EventListener
        public void track(CareTrackEvent event) {
            if (!processedEventStore.markIfFirstTime(CONSUMER_NAME, event.eventId())) {
                log.debug("Skipping duplicate analytics eventId={}", event.eventId());
                return;
            }
            String summary = switch (event) {
                case PatientRegisteredEvent e -> "patient_registered:" + e.mrn();
                case AppointmentScheduledEvent e -> "appointment_scheduled:" + e.department();
                case LabResultReadyEvent e -> "lab_result_ready:critical=" + e.critical();
            };
            log.info("[Analytics] Recording metric={} eventId={}", summary, event.eventId());
        }
    }
}
