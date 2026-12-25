package com.caretrack.kafka;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

/**
 * Topic: Spring Boot + Kafka Integration
 * Sub-topics: Spring Kafka 3.2+, TopicBuilder, KafkaTemplate returning CompletableFuture,
 *             JsonSerializer / JsonDeserializer with trusted packages,
 *             @KafkaListener with manual acknowledgment
 * Reference: https://docs.spring.io/spring-kafka/reference/
 */
public class SpringBootKafkaIntegration {

    public static final String PATIENT_REGISTERED_TOPIC = "caretrack.patient.registered.v1";

    // 1. EVENT PAYLOAD (JSON serialized/deserialized via Jackson)
    public record PatientRegisteredPayload(
            UUID eventId,
            String mrn,
            String fullName,
            String email,
            Instant registeredAt) {
    }

    // 2. KAFKA PRODUCER, CONSUMER & TOPIC CONFIGURATION
    @Configuration
    @EnableKafka
    public static class KafkaConfig {

        @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
        private String bootstrapServers;

        @Bean
        public NewTopic patientRegisteredTopic() {
            return TopicBuilder.name(PATIENT_REGISTERED_TOPIC)
                    .partitions(3)
                    .replicas(1) // Use 3 in multi-broker production clusters
                    .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(7L * 24 * 60 * 60 * 1000))
                    .build();
        }

        @Bean
        public ProducerFactory<String, PatientRegisteredPayload> producerFactory() {
            Map<String, Object> config = new HashMap<>();
            config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
            config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
            config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
            config.put(ProducerConfig.ACKS_CONFIG, "all");
            config.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
            config.put(JsonSerializer.ADD_TYPE_INFO_HEADERS, false);
            return new DefaultKafkaProducerFactory<>(config);
        }

        @Bean
        public KafkaTemplate<String, PatientRegisteredPayload> kafkaTemplate(
                ProducerFactory<String, PatientRegisteredPayload> producerFactory) {
            return new KafkaTemplate<>(producerFactory);
        }

        @Bean
        public ConsumerFactory<String, PatientRegisteredPayload> consumerFactory() {
            JsonDeserializer<PatientRegisteredPayload> deserializer =
                    new JsonDeserializer<>(PatientRegisteredPayload.class);
            deserializer.addTrustedPackages("com.caretrack.kafka");
            deserializer.setUseTypeHeaders(false);

            Map<String, Object> config = new HashMap<>();
            config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
            config.put(ConsumerConfig.GROUP_ID_CONFIG, "caretrack-registration-consumers");
            config.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
            config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
            return new DefaultKafkaConsumerFactory<>(config, new StringDeserializer(), deserializer);
        }

        @Bean
        public ConcurrentKafkaListenerContainerFactory<String, PatientRegisteredPayload> kafkaListenerContainerFactory(
                ConsumerFactory<String, PatientRegisteredPayload> consumerFactory) {
            ConcurrentKafkaListenerContainerFactory<String, PatientRegisteredPayload> factory =
                    new ConcurrentKafkaListenerContainerFactory<>();
            factory.setConsumerFactory(consumerFactory);
            factory.setConcurrency(3); // Matches partition count for parallel consumption
            factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
            return factory;
        }
    }

    // 3. PRODUCER SERVICE (Spring Kafka 3.2+ uses CompletableFuture, NOT ListenableFuture)
    @Service
    public static class PatientEventProducer {

        private static final Logger log = LoggerFactory.getLogger(PatientEventProducer.class);
        private final KafkaTemplate<String, PatientRegisteredPayload> kafkaTemplate;

        public PatientEventProducer(KafkaTemplate<String, PatientRegisteredPayload> kafkaTemplate) {
            this.kafkaTemplate = kafkaTemplate;
        }

        public CompletableFuture<SendResult<String, PatientRegisteredPayload>> sendRegistrationEvent(
                PatientRegisteredPayload payload) {

            // MRN is used as the Kafka key so events for the same patient stay ordered
            CompletableFuture<SendResult<String, PatientRegisteredPayload>> future =
                    kafkaTemplate.send(PATIENT_REGISTERED_TOPIC, payload.mrn(), payload);

            return future.whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to send eventId={} mrn={}", payload.eventId(), payload.mrn(), ex);
                } else {
                    log.info("Sent eventId={} topic={} partition={} offset={}",
                            payload.eventId(),
                            result.getRecordMetadata().topic(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                }
            });
        }
    }

    // 4. CONSUMER COMPONENT WITH MANUAL ACKNOWLEDGMENT
    @Component
    public static class PatientEventConsumer {

        private static final Logger log = LoggerFactory.getLogger(PatientEventConsumer.class);

        @KafkaListener(
                topics = PATIENT_REGISTERED_TOPIC,
                groupId = "caretrack-notification-group",
                containerFactory = "kafkaListenerContainerFactory")
        public void consume(
                ConsumerRecord<String, PatientRegisteredPayload> record,
                @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                @Header(KafkaHeaders.OFFSET) long offset,
                Acknowledgment acknowledgment) {

            PatientRegisteredPayload payload = record.value();
            if (payload == null) {
                log.warn("Ignoring tombstone record partition={} offset={}", partition, offset);
                acknowledgment.acknowledge();
                return;
            }
            log.info("Received mrn={} eventId={} partition={} offset={}",
                    payload.mrn(), payload.eventId(), partition, offset);

            // Execute business logic (e.g., send welcome notification, create billing profile)
            handlePatientRegistered(payload);

            // Acknowledge only after processing succeeds
            acknowledgment.acknowledge();
        }

        private void handlePatientRegistered(PatientRegisteredPayload payload) {
            log.debug("Handled registration notification for {}", payload.email());
        }
    }
}
