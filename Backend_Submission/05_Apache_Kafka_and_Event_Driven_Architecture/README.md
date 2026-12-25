# Apache Kafka & Event-Driven Architecture — Comprehensive Study Guide

**Folder:** `Backend_Submission/05_Apache_Kafka_and_Event_Driven_Architecture`  
**Total Planned Duration:** 5 Days

| File | Topic | Key Reference | Duration |
| :--- | :--- | :--- | :---: |
| `EventDrivenArchitecture.java` | Event-Driven Architecture | https://developer.confluent.io/courses/ | 1 Day |
| `KafkaFundamentals.java` | Kafka Fundamentals | https://kafka.apache.org/documentation/ | 1 Day |
| `SpringBootKafkaIntegration.java` | Spring Boot Kafka Integration | https://docs.spring.io/spring-kafka/reference/ | 1 Day |
| `KafkaReliability.java` | Kafka Reliability | https://developer.confluent.io/ | 1 Day |
| `KafkaPatientRegistrationAssignment.java` | Kafka Assignment | https://docs.spring.io/spring-kafka/reference/ | 1 Day |

---

## 1. Event-Driven Architecture (`EventDrivenArchitecture.java`)

### 1.1 Synchronous Request/Response vs. Event-Driven Async
```text
  SYNCHRONOUS (tightly coupled):
    POST /register -> Save DB -> Call Email API (wait) -> Call Billing API (wait) -> Respond
    (If Email is down, registration fails or times out!)

  EVENT-DRIVEN (decoupled fan-out):
    POST /register -> Save DB -> Emit PatientRegisteredEvent -> 202 Accepted
                                       |
                    +------------------+------------------+
                    v                  v                  v
              [Notification]       [Billing]         [Analytics]
             (own group/retry)  (own group/retry)  (own group/retry)
```

### 1.2 Key Concepts Shown in Code
- **Immutable Events (Past Tense):** events describe facts that *already happened* (`PatientRegisteredEvent`, `AppointmentScheduledEvent`, `LabResultReadyEvent`), never commands you hope someone runs.
- **Sealed Interface Hierarchy:** `sealed interface CareTrackEvent permits ...` paired with Java 21 pattern-matching `switch` guarantees every consumer handles every known event type.
- **`@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`:** ensures welcome emails and billing initialization only fire if the database transaction actually committed — never if it rolled back.
- **Per-Consumer Idempotency:** `ProcessedEventStore` tracks `record ProcessedKey(String consumerName, UUID eventId)` so every fan-out consumer (`Notification`, `Billing`, `Analytics`) deduplicates independently without blocking the others from processing the same event.

---

## 2. Kafka Fundamentals (`KafkaFundamentals.java`)

### 2.1 Core Building Blocks
```text
  Topic: "patient.events" (3 Partitions)
    Partition 0: [offset 0] [offset 1] [offset 2] ---> Consumer A (group: billing)
    Partition 1: [offset 0] [offset 1]            ---> Consumer B (group: billing)
    Partition 2: [offset 0] [offset 1] [offset 2] ---> Consumer B (group: billing)
```

- **Broker:** a Kafka server that stores partition logs on disk and serves producers/consumers.
- **Topic:** a logical named stream (like a folder/table of events).
- **Partition:** an ordered, append-only immutable log. **Ordering is guaranteed only within a single partition**, not across the whole topic.
- **Offset:** sequential integer ID assigned to each message within a partition. Consumers track their own committed offset.
- **Message Key (`mrnKey`):** Kafka hashes the key to choose the target partition — so every event for `MRN-000101` always lands on the same partition in strict order.
- **Consumer Group:** multiple consumers share a `groupId` to split partitions in parallel (at most 1 active consumer per partition per group). *Different* consumer groups each receive every message independently (fan-out!).

### 2.2 Idempotent Producer Configuration
- `acks=all` — leader waits for all in-sync replicas (ISRs) before confirming.
- `enable.idempotence=true` — broker detects and drops duplicate producer retries automatically (requires `retries=Integer.MAX_VALUE` and `max.in.flight.requests.per.connection <= 5`).
- Header propagation: `X-Correlation-Id` is attached only when non-null and non-blank.

### 2.3 Consumer Offset Commit & Clean Shutdown
- Commit `lastOffset + 1` (Kafka commits the **next offset to read**, not the last one processed!).
- Catch `WakeupException` during shutdown so the consumer exits its poll loop cleanly and calls `consumer.close()` to trigger immediate rebalance instead of waiting for session timeout.

---

## 3. Spring Boot Kafka Integration (`SpringBootKafkaIntegration.java`)

### 3.1 Spring Kafka 3.2+ API Check (`CompletableFuture` vs. `ListenableFuture`)
In **Spring Kafka 3.x (Spring Boot 3.x)**, `KafkaTemplate.send(...)` returns Java's standard **`CompletableFuture<SendResult<K, V>>`** — NOT the removed/deprecated `ListenableFuture`:
```java
kafkaTemplate.send(topic, key, payload)
    .whenComplete((result, ex) -> { ... });
```

### 3.2 JSON Serialization & Cross-Service Deserialization
- Producer uses `JsonSerializer`.
- Consumer uses `JsonDeserializer` configured with:
  - `addTrustedPackages("com.caretrack.kafka")` — explicitly allowlists packages (never leave `*` open in production!).
  - `setUseTypeHeaders(false)` — lets services deserialize into their own local DTO class even if producer and consumer live in different packages.
- **Production Poison-Pill Tip:** wrap `JsonDeserializer` inside `ErrorHandlingDeserializer` so malformed JSON fails cleanly into `CommonErrorHandler` / DLT instead of stalling `poll()` in an infinite loop.

### 3.3 Manual Immediate Acknowledgment (`AckMode.MANUAL_IMMEDIATE`)
- Calling `acknowledgment.acknowledge()` **after** `handlePatientRegistered(payload)` finishes gives **at-least-once** processing.
- Includes a tombstone guard (`if (payload == null)`) that logs and acknowledges null-payload records instead of crashing with `NullPointerException`. *(Always pair at-least-once consumption with idempotency checks on `payload.eventId()`!)*

---

## 4. Kafka Reliability: Ordering, Retries, Idempotency & DLT (`KafkaReliability.java`)

### 4.1 Two Spring Kafka 3.2 Retry Strategies Compared

| Feature | Non-Blocking (`@RetryableTopic`) | Blocking (`DefaultErrorHandler`) |
| :--- | :--- | :--- |
| How it works | Forwards failed records to `.retry-0`, `.retry-1`, ... topics then `.dlt` | Retries in-place inside the consumer thread using `FixedBackOff` |
| Blocks healthy messages behind a slow failure? | **No** (great for high throughput!) | **Yes** (pauses partition until retries finish) |
| Strict per-key ordering preserved? | **No** (retried msg moves behind newer msgs) | **Yes** (preserves exact partition order) |
| Setup | `@RetryableTopic` + `org.springframework.retry.annotation.Backoff` + `@DltHandler` | `DefaultErrorHandler(new DeadLetterPublishingRecoverer(template), new FixedBackOff(ms, attempts))` |

> **Exact Spring Kafka 3.x import watch-out:** for Spring Boot 3.3 / Spring Kafka 3.2.x, `@Backoff` inside `@RetryableTopic` is **`org.springframework.retry.annotation.Backoff`**. (`org.springframework.kafka.annotation.BackOff` only exists in Spring Kafka 4.0+!)

### 4.2 Transient vs. Non-Retryable Exceptions
- **Transient (`TransientDownstreamException`):** temporary network/service blip → **retry with exponential backoff**.
- **Non-retryable (`NonRetryablePayloadException`, `IllegalArgumentException`):** invalid payload/missing MRN will *never* succeed on retry → list in `exclude = { ... }` so it jumps straight to the **Dead Letter Topic (`.dlt`)** for inspection/replay.

### 4.3 Important Edge Cases
- Guards against `event == null` and `event.eventId() == null` in `onLabOrder`, `handleDeadLetter`, and `onBillingEvent` so tombstone records never throw `NullPointerException`.
- Partition matching rule: when using `DeadLetterPublishingRecoverer` with default partition routing, ensure the `.dlt` topic has **at least as many partitions** as the source topic to avoid `InvalidPartitionException`.
- Bean typing: if both `SpringBootKafkaIntegration` and `KafkaReliability` are scanned into the *same* Spring Boot app, align generic `KafkaTemplate` / `ConsumerFactory` bean types.

---

## 5. End-to-End Kafka Assignment (`KafkaPatientRegistrationAssignment.java`)

### 5.1 Full Flow Walkthrough
```text
  Client
    |  POST /api/v1/registrations
    v
  PatientRegistrationController  (captures base URI on servlet thread via ServletUriComponentsBuilder)
    |
    v
  PatientRegistrationWorkflowService
    - Generates mrn & eventId
    - Saves patient record (in prod: JPA + Transactional Outbox row atomically!)
    - Publishes PatientRegistrationEvent keyed by mrn
    - Returns 202 Accepted (+ Location header if PUBLISHED) or 503 (no misleading Location)
    |
    v
  Kafka Topic: patient.registration.v1
    +--> Group 1: caretrack-welcome-email       (@RetryableTopic + @DltHandler + idempotent)
    +--> Group 2: caretrack-billing-onboarding  (independent fan-out + idempotent + catch release)
```

### 5.2 Reliability Details Handled
1. **Synchronous publish errors:** wraps `kafkaTemplate.send(...)` in `try/catch` so synchronous `SerializationException`s don't bypass `.exceptionally(...)`.
2. **Safe URI building:** uses `UriComponentsBuilder.fromUri(baseUri).path("/{mrn}").buildAndExpand(mrn).toUri()` to avoid double slashes or query-string corruption.
3. **No `Location` on `503`:** omits the `Location` header when returning `SERVICE_UNAVAILABLE`.
4. **Tombstone/null safety:** checks `event == null` and `event.eventId() == null` in all three listener methods.
5. **Failed-event recovery in Billing:** removes `eventId` from `processedEventIds` inside `catch` before rethrowing, so a retry isn't falsely treated as a duplicate.
6. **Locale safety:** normalizes emails with `Locale.ROOT`.

---

## Interview & Self-Review Checklist
- [ ] Why is ordering guaranteed only *within a partition*, and how does keying by `mrn` preserve per-patient order?
- [ ] Difference between consumer scaling (same `groupId`) and event fan-out (different `groupId`s)?
- [ ] Why does Kafka commit `lastOffset + 1`?
- [ ] When should you choose `@RetryableTopic` (non-blocking) vs. `DefaultErrorHandler` (blocking)?
- [ ] Why is `at-least-once` delivery harmless only when consumers are **idempotent**?
- [ ] What is the Transactional Outbox pattern, and what problem does it solve between MySQL and Kafka?
- [ ] What happens when a producer retries after a network timeout if `enable.idempotence` is `false`?
