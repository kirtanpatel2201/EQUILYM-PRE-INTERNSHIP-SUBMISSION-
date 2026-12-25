package com.caretrack.kafka;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;

/**
 * Topic: Apache Kafka Fundamentals
 * Sub-topics: Brokers, topics, partitions, offsets, consumer groups,
 *             idempotent producer (acks=all), key-based ordering, record headers,
 *             manual offset commits, graceful WakeupException shutdown
 * Reference: https://kafka.apache.org/documentation/
 */
public class KafkaFundamentals {

    private static final Logger log = LoggerFactory.getLogger(KafkaFundamentals.class);
    public static final String TOPIC_PATIENT_EVENTS = "caretrack.patient.events";

    // 1. PRODUCER CONFIGURATION (Durability + Throughput + Idempotence)
    public static Properties buildProducerProperties(String bootstrapServers) {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());

        // Safe durability defaults: all in-sync replicas confirm + no duplicate retries
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        props.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE);
        props.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 120_000);
        props.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);

        // Batching & compression for throughput
        props.put(ProducerConfig.LINGER_MS_CONFIG, 10);
        props.put(ProducerConfig.BATCH_SIZE_CONFIG, 32 * 1024);
        props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "lz4");
        return props;
    }

    // 2. CONSUMER CONFIGURATION (Consumer Group + Manual Offset Control)
    public static Properties buildConsumerProperties(String bootstrapServers, String groupId) {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());

        // Disable auto-commit so offsets advance only after processing succeeds
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 100);
        props.put(ConsumerConfig.SESSION_TIMEOUT_MS_CONFIG, 45_000);
        return props;
    }

    // 3. PUBLISH WITH MESSAGE KEY (guarantees strict ordering per MRN inside a partition)
    public static Future<RecordMetadata> publishPatientEvent(
            KafkaProducer<String, String> producer,
            String mrnKey,
            String jsonPayload,
            String correlationId) {

        ProducerRecord<String, String> record = new ProducerRecord<>(TOPIC_PATIENT_EVENTS, mrnKey, jsonPayload);
        if (correlationId != null && !correlationId.isBlank()) {
            record.headers().add(new RecordHeader("X-Correlation-Id", correlationId.getBytes(StandardCharsets.UTF_8)));
        }

        return producer.send(record, (metadata, exception) -> {
            if (exception != null) {
                log.error("Failed to publish record for mrn={}", mrnKey, exception);
            } else {
                log.info("Published topic={} partition={} offset={} key={}",
                        metadata.topic(), metadata.partition(), metadata.offset(), mrnKey);
            }
        });
    }

    // 4. POLL LOOP WITH MANUAL PER-PARTITION OFFSET COMMIT & CLEAN SHUTDOWN
    public static class ManualOffsetConsumerWorker implements Runnable {

        private final KafkaConsumer<String, String> consumer;
        private final AtomicBoolean running = new AtomicBoolean(true);

        public ManualOffsetConsumerWorker(KafkaConsumer<String, String> consumer) {
            this.consumer = consumer;
        }

        @Override
        public void run() {
            try {
                consumer.subscribe(List.of(TOPIC_PATIENT_EVENTS));
                while (running.get()) {
                    ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                    for (TopicPartition partition : records.partitions()) {
                        List<ConsumerRecord<String, String>> partitionRecords = records.records(partition);
                        for (ConsumerRecord<String, String> record : partitionRecords) {
                            processRecord(record);
                        }
                        // Kafka commits the NEXT offset to be read (last processed offset + 1)
                        long lastOffset = partitionRecords.getLast().offset();
                        consumer.commitSync(Map.of(partition, new OffsetAndMetadata(lastOffset + 1)));
                    }
                }
            } catch (WakeupException ex) {
                if (running.get()) {
                    throw ex;
                }
                log.info("Kafka consumer wakeup received for graceful shutdown");
            } finally {
                consumer.close();
                log.info("Kafka consumer closed cleanly");
            }
        }

        private void processRecord(ConsumerRecord<String, String> record) {
            log.info("Consumed partition={} offset={} key={} value={}",
                    record.partition(), record.offset(), record.key(), record.value());
        }

        public void shutdown() {
            running.set(false);
            consumer.wakeup();
        }
    }
}
