package com.caretrack.kafka;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.retrytopic.DltStrategy;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Topic: Kafka Reliability & Error Handling
 * Sub-topics: Non-blocking retries with @RetryableTopic + org.springframework.retry.annotation.Backoff,
 *             @DltHandler, blocking retries with DefaultErrorHandler + DeadLetterPublishingRecoverer,
 *             non-retryable poison-pill handling, idempotent consumer deduplication
 * Reference: https://docs.spring.io/spring-kafka/reference/retrytopic.html
 */
public class KafkaReliability {

    public static final String ORDERS_TOPIC = "caretrack.lab.orders.v1";
    public static final String BILLING_TOPIC = "caretrack.billing.events.v1";

    public record LabOrderEvent(UUID eventId, String mrn, String testCode, Instant createdAt) {
    }

    // Thrown for invalid business payloads that should go straight to DLT without retrying
    public static class NonRetryablePayloadException extends RuntimeException {
        public NonRetryablePayloadException(String message) {
            super(message);
        }
    }

    // Thrown for transient failures (network blip, downstream timeout) that should be retried
    public static class TransientDownstreamException extends RuntimeException {
        public TransientDownstreamException(String message) {
            super(message);
        }
    }

    // 1. IDEMPOTENCY GUARD (use a DB unique table/constraint in multi-instance production)
    @Component
    public static class IdempotencyRegistry {

        private final Set<UUID> seenEventIds = ConcurrentHashMap.newKeySet();

        public boolean tryAcquire(UUID eventId) {
            return seenEventIds.add(eventId);
        }

        public void release(UUID eventId) {
            // Release on transient failure so the retry attempt is allowed to execute
            seenEventIds.remove(eventId);
        }
    }

    // 2. OPTION A: BLOCKING RETRIES VIA DefaultErrorHandler + DeadLetterPublishingRecoverer
    @Configuration
    public static class BlockingRetryErrorHandlerConfig {

        private static final Logger log = LoggerFactory.getLogger(BlockingRetryErrorHandlerConfig.class);

        @Bean
        public DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(
                KafkaTemplate<Object, Object> kafkaTemplate) {
            return new DeadLetterPublishingRecoverer(
                    kafkaTemplate,
                    (record, ex) -> {
                        log.error("Routing failed record topic={} partition={} offset={} to DLT: {}",
                                record.topic(), record.partition(), record.offset(), ex.getMessage());
                        return new TopicPartition(record.topic() + ".dlt", record.partition());
                    });
        }

        @Bean
        public DefaultErrorHandler defaultErrorHandler(DeadLetterPublishingRecoverer recoverer) {
            // Retry 3 times with 1-second fixed interval before publishing to <topic>.dlt
            DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1_000L, 3L));
            handler.addNotRetryableExceptions(
                    NonRetryablePayloadException.class,
                    IllegalArgumentException.class,
                    DeserializationException.class);
            handler.setRetryListeners((record, ex, deliveryAttempt) ->
                    log.warn("Retry attempt={} topic={} key={} error={}",
                            deliveryAttempt, record.topic(), record.key(), ex.getMessage()));
            return handler;
        }

        @Bean
        public ConcurrentKafkaListenerContainerFactory<String, LabOrderEvent> blockingRetryContainerFactory(
                ConsumerFactory<String, LabOrderEvent> consumerFactory,
                DefaultErrorHandler defaultErrorHandler) {
            ConcurrentKafkaListenerContainerFactory<String, LabOrderEvent> factory =
                    new ConcurrentKafkaListenerContainerFactory<>();
            factory.setConsumerFactory(consumerFactory);
            factory.setCommonErrorHandler(defaultErrorHandler);
            return factory;
        }
    }

    // 3. OPTION B: NON-BLOCKING RETRIES VIA @RetryableTopic + @Backoff + @DltHandler
    @Component
    public static class NonBlockingRetryLabConsumer {

        private static final Logger log = LoggerFactory.getLogger(NonBlockingRetryLabConsumer.class);
        private final IdempotencyRegistry idempotencyRegistry;

        public NonBlockingRetryLabConsumer(IdempotencyRegistry idempotencyRegistry) {
            this.idempotencyRegistry = idempotencyRegistry;
        }

        @RetryableTopic(
                attempts = "4", // 1 initial attempt + 3 retries with exponential backoff
                backoff = @Backoff(delay = 1_000, multiplier = 2.0, maxDelay = 10_000),
                autoCreateTopics = "true",
                dltTopicSuffix = ".dlt",
                topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
                dltStrategy = DltStrategy.FAIL_ON_ERROR,
                exclude = {NonRetryablePayloadException.class, IllegalArgumentException.class})
        @KafkaListener(topics = ORDERS_TOPIC, groupId = "caretrack-lab-processor")
        public void onLabOrder(
                LabOrderEvent event,
                @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {

            if (event == null || event.eventId() == null || event.mrn() == null || event.mrn().isBlank()) {
                throw new NonRetryablePayloadException("Invalid lab order payload: " + event);
            }
            if (!idempotencyRegistry.tryAcquire(event.eventId())) {
                log.debug("Ignoring duplicate eventId={} on topic={}", event.eventId(), topic);
                return;
            }
            try {
                log.info("Processing lab order eventId={} mrn={} test={} topic={}",
                        event.eventId(), event.mrn(), event.testCode(), topic);
                if ("SIMULATE_TRANSIENT".equalsIgnoreCase(event.testCode())) {
                    throw new TransientDownstreamException("Lab analyzer temporarily unavailable");
                }
            } catch (RuntimeException ex) {
                idempotencyRegistry.release(event.eventId());
                throw ex;
            }
        }

        // Executed after all retries are exhausted or when an excluded exception is thrown
        @DltHandler
        public void handleDeadLetter(
                LabOrderEvent event,
                @Header(KafkaHeaders.RECEIVED_TOPIC) String dltTopic,
                @Header(value = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String errorMessage) {
            log.error("DLT received eventId={} mrn={} topic={} reason={}",
                    event != null ? event.eventId() : null,
                    event != null ? event.mrn() : null,
                    dltTopic,
                    errorMessage);
            // Persist to a failed_events table or emit an operational alert for replay
        }
    }

    // 4. LISTENER USING THE BLOCKING DefaultErrorHandler FACTORY
    @Component
    public static class BillingRetryConsumer {

        private static final Logger log = LoggerFactory.getLogger(BillingRetryConsumer.class);

        @KafkaListener(
                topics = BILLING_TOPIC,
                groupId = "caretrack-billing-processor",
                containerFactory = "blockingRetryContainerFactory")
        public void onBillingEvent(LabOrderEvent event) {
            if (event == null || event.eventId() == null) {
                log.warn("Skipping null/invalid billing event");
                return;
            }
            log.info("Processing billing eventId={} mrn={}", event.eventId(), event.mrn());
        }
    }
}
