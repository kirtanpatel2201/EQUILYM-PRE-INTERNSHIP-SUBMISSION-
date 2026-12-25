package com.caretrack.kafka;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Topic: Kafka Patient Registration Assignment
 * Sub-topics: End-to-end REST -> Service -> Kafka Producer (CompletableFuture) ->
 *             Independent Idempotent Consumers (Notification & Billing) with
 *             @RetryableTopic + @Backoff + @DltHandler
 * Stack: Java 21, Spring Boot 3.3+, Spring Kafka 3.2+, Jakarta EE 10
 */
public class KafkaPatientRegistrationAssignment {

    public static final String PATIENT_REGISTRATION_TOPIC = "caretrack.patient.registration.v1";

    // 1. API DTOs & KAFKA EVENT CONTRACT
    public record RegisterPatientCommand(
            @NotBlank @Size(min = 2, max = 100) String fullName,
            @NotBlank @Email String email,
            @NotNull @Past LocalDate dateOfBirth) {
    }

    public record RegistrationAcceptedResponse(
            String mrn,
            UUID eventId,
            String status,
            String correlationId,
            Instant acceptedAt) {
    }

    public record PatientRegistrationEvent(
            UUID eventId,
            String mrn,
            String fullName,
            String email,
            LocalDate dateOfBirth,
            String correlationId,
            Instant occurredAt) {
    }

    public static class InvalidRegistrationEventException extends RuntimeException {
        public InvalidRegistrationEventException(String message) {
            super(message);
        }
    }

    // 2. SERVICE: VALIDATES, PERSISTS (SIMULATED), AND PUBLISHES ASYNC TO KAFKA
    @Service
    public static class PatientRegistrationWorkflowService {

        private static final Logger log = LoggerFactory.getLogger(PatientRegistrationWorkflowService.class);

        private final Map<String, PatientRegistrationEvent> patientStore = new ConcurrentHashMap<>();
        private final KafkaTemplate<String, PatientRegistrationEvent> kafkaTemplate;

        public PatientRegistrationWorkflowService(KafkaTemplate<String, PatientRegistrationEvent> kafkaTemplate) {
            this.kafkaTemplate = kafkaTemplate;
        }

        public CompletableFuture<RegistrationAcceptedResponse> registerAndPublish(
                RegisterPatientCommand command,
                String incomingCorrelationId) {

            String correlationId = (incomingCorrelationId != null && !incomingCorrelationId.isBlank())
                    ? incomingCorrelationId
                    : UUID.randomUUID().toString();
            String mrn = "MRN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            UUID eventId = UUID.randomUUID();
            Instant now = Instant.now();

            PatientRegistrationEvent event = new PatientRegistrationEvent(
                    eventId,
                    mrn,
                    command.fullName().trim(),
                    command.email().trim().toLowerCase(Locale.ROOT),
                    command.dateOfBirth(),
                    correlationId,
                    now);

            // In production: write patient + outbox row atomically via JPA @Transactional
            patientStore.put(mrn, event);

            try {
                return kafkaTemplate.send(PATIENT_REGISTRATION_TOPIC, mrn, event)
                        .thenApply((SendResult<String, PatientRegistrationEvent> result) -> {
                            log.info("Published registration eventId={} mrn={} partition={} offset={} correlationId={}",
                                    eventId,
                                    mrn,
                                    result.getRecordMetadata().partition(),
                                    result.getRecordMetadata().offset(),
                                    correlationId);
                            return new RegistrationAcceptedResponse(mrn, eventId, "PUBLISHED", correlationId, now);
                        })
                        .exceptionally(ex -> {
                            log.error("Kafka publish failed for mrn={} correlationId={}", mrn, correlationId, ex);
                            return new RegistrationAcceptedResponse(mrn, eventId, "PUBLISH_PENDING_RETRY", correlationId, now);
                        });
            } catch (RuntimeException ex) {
                log.error("Synchronous Kafka publish error for mrn={} correlationId={}", mrn, correlationId, ex);
                return CompletableFuture.completedFuture(
                        new RegistrationAcceptedResponse(mrn, eventId, "PUBLISH_PENDING_RETRY", correlationId, now));
            }
        }
    }

    // 3. REST CONTROLLER (returns 202 Accepted because downstream consumers run asynchronously)
    @RestController
    @RequestMapping("/api/v1/registrations")
    public static class PatientRegistrationController {

        private final PatientRegistrationWorkflowService workflowService;

        public PatientRegistrationController(PatientRegistrationWorkflowService workflowService) {
            this.workflowService = workflowService;
        }

        @PostMapping
        public CompletableFuture<ResponseEntity<RegistrationAcceptedResponse>> register(
                @Valid @RequestBody RegisterPatientCommand command,
                @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {

            // Capture base URI on the servlet request thread before crossing into the async callback
            UriComponents baseUri = ServletUriComponentsBuilder.fromCurrentRequestUri().build();

            return workflowService.registerAndPublish(command, correlationId)
                    .thenApply(response -> {
                        if (!"PUBLISHED".equals(response.status())) {
                            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                                    .header("X-Correlation-Id", response.correlationId())
                                    .body(response);
                        }
                        URI statusUri = UriComponentsBuilder.fromUri(baseUri)
                                .path("/{mrn}")
                                .buildAndExpand(response.mrn())
                                .toUri();
                        return ResponseEntity.status(HttpStatus.ACCEPTED)
                                .location(statusUri)
                                .header("X-Correlation-Id", response.correlationId())
                                .body(response);
                    });
        }
    }

    // 4. CONSUMER GROUP 1: WELCOME NOTIFICATION SERVICE (idempotent + non-blocking retry + DLT)
    @Component
    public static class WelcomeNotificationListener {

        private static final Logger log = LoggerFactory.getLogger(WelcomeNotificationListener.class);
        private final Set<UUID> processedEventIds = ConcurrentHashMap.newKeySet();

        @RetryableTopic(
                attempts = "4",
                backoff = @Backoff(delay = 1_000, multiplier = 2.0, maxDelay = 8_000),
                topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
                dltTopicSuffix = ".dlt",
                exclude = InvalidRegistrationEventException.class)
        @KafkaListener(topics = PATIENT_REGISTRATION_TOPIC, groupId = "caretrack-welcome-email")
        public void onPatientRegistered(PatientRegistrationEvent event) {
            if (event == null || event.eventId() == null) {
                throw new InvalidRegistrationEventException("Null or missing eventId on registration event");
            }
            if (event.email() == null || !event.email().contains("@")) {
                throw new InvalidRegistrationEventException("Invalid email for mrn=" + event.mrn());
            }
            if (!processedEventIds.add(event.eventId())) {
                log.debug("[WelcomeEmail] Duplicate ignored eventId={}", event.eventId());
                return;
            }
            log.info("[WelcomeEmail] Sent welcome email to {} (mrn={}, correlationId={})",
                    event.email(), event.mrn(), event.correlationId());
        }

        @DltHandler
        public void onDeadLetter(
                PatientRegistrationEvent event,
                @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                @Header(value = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String reason) {
            log.error("[WelcomeEmail-DLT] topic={} mrn={} eventId={} reason={}",
                    topic,
                    event != null ? event.mrn() : null,
                    event != null ? event.eventId() : null,
                    reason);
        }
    }

    // 5. CONSUMER GROUP 2: BILLING ONBOARDING SERVICE (independent fan-out)
    @Component
    public static class BillingOnboardingListener {

        private static final Logger log = LoggerFactory.getLogger(BillingOnboardingListener.class);
        private final Set<UUID> processedEventIds = ConcurrentHashMap.newKeySet();

        @KafkaListener(topics = PATIENT_REGISTRATION_TOPIC, groupId = "caretrack-billing-onboarding")
        public void onPatientRegistered(PatientRegistrationEvent event) {
            if (event == null || event.eventId() == null) {
                log.warn("[BillingOnboarding] Ignoring null/missing eventId event");
                return;
            }
            if (!processedEventIds.add(event.eventId())) {
                log.debug("[BillingOnboarding] Duplicate ignored eventId={}", event.eventId());
                return;
            }
            try {
                log.info("[BillingOnboarding] Provisioned billing profile for mrn={} correlationId={}",
                        event.mrn(), event.correlationId());
            } catch (RuntimeException ex) {
                processedEventIds.remove(event.eventId());
                throw ex;
            }
        }
    }
}
