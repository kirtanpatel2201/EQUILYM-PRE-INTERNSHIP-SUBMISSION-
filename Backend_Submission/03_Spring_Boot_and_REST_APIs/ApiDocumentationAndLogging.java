package com.caretrack.springboot;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Topic: API Documentation & Logging
 * Sub-topics: OpenAPI / Swagger (springdoc-openapi 2.x), SLF4J structured logging, MDC,
 *             Spring Boot application profiles (dev, staging, prod)
 * Reference: https://springdoc.org/
 *            https://docs.spring.io/spring-boot/reference/features/logging.html
 *            https://docs.spring.io/spring-boot/reference/features/profiles.html
 */
public class ApiDocumentationAndLogging {

    // 1. OPENAPI / SWAGGER GLOBAL CONFIGURATION
    @Configuration
    public static class OpenApiConfig {

        @Bean
        public OpenAPI careTrackOpenAPI(
                @Value("${caretrack.api.server-url:http://localhost:8080}") String serverUrl,
                @Value("${spring.profiles.active:dev}") String activeProfile) {
            return new OpenAPI()
                    .info(new Info()
                            .title("CareTrack Patient Service API (" + activeProfile + ")")
                            .version("1.0.0")
                            .description("REST API for patient registration, lookup, and operational diagnostics.")
                            .contact(new Contact().name("CareTrack Backend Team").email("backend@caretrack.local"))
                            .license(new License().name("Internal Use Only")))
                    .servers(List.of(new Server().url(serverUrl).description("Active environment: " + activeProfile)));
        }
    }

    // 2. ENVIRONMENT-SPECIFIC PROFILE BEANS
    public interface AuditSink {
        String mode();
        void record(String event, Map<String, Object> metadata);
    }

    @Configuration
    @Profile("!staging & !prod")
    public static class DevProfileConfig {
        private static final Logger log = LoggerFactory.getLogger(DevProfileConfig.class);

        @Bean
        public AuditSink devAuditSink() {
            return new AuditSink() {
                @Override
                public String mode() {
                    return "CONSOLE_VERBOSE";
                }

                @Override
                public void record(String event, Map<String, Object> metadata) {
                    log.debug("[DEV-AUDIT] event={} metadata={}", event, metadata);
                }
            };
        }
    }

    @Configuration
    @Profile("staging")
    public static class StagingProfileConfig {
        private static final Logger log = LoggerFactory.getLogger(StagingProfileConfig.class);

        @Bean
        public AuditSink stagingAuditSink() {
            return new AuditSink() {
                @Override
                public String mode() {
                    return "STRUCTURED_INFO";
                }

                @Override
                public void record(String event, Map<String, Object> metadata) {
                    log.info("[STAGING-AUDIT] event={} metadata={}", event, metadata);
                }
            };
        }
    }

    @Configuration
    @Profile("prod")
    public static class ProdProfileConfig {
        private static final Logger log = LoggerFactory.getLogger(ProdProfileConfig.class);

        @Bean
        public AuditSink prodAuditSink() {
            return new AuditSink() {
                @Override
                public String mode() {
                    return "REDACT_AND_ALERT";
                }

                @Override
                public void record(String event, Map<String, Object> metadata) {
                    // Never log raw PII or secrets in production logs
                    log.info("[PROD-AUDIT] event={} keys={}", event, metadata.keySet());
                }
            };
        }
    }

    // 3. DOCUMENTED DTOs
    @Schema(description = "Request payload to trigger a diagnostic audit entry")
    public record DiagnosticRequest(
            @Schema(description = "Short action identifier", example = "PATIENT_LOOKUP")
            @NotBlank(message = "Action is required")
            String action,

            @Schema(description = "Subsystem performing the action", example = "registration-api")
            @NotBlank(message = "Source is required")
            String source) {
    }

    @Schema(description = "Response describing runtime profile and correlation metadata")
    public record DiagnosticResponse(
            @Schema(example = "7b8f6d2e-94c1-4d5a-8a3b-1234567890ab")
            String correlationId,
            @Schema(example = "[\"dev\"]")
            List<String> activeProfiles,
            @Schema(example = "CONSOLE_VERBOSE")
            String auditMode,
            Instant timestamp) {
    }

    // 4. CONTROLLER WITH OPENAPI ANNOTATIONS + SLF4J & MDC LOGGING
    @RestController
    @RequestMapping("/api/v1/diagnostics")
    @Tag(name = "Diagnostics", description = "Endpoints demonstrating OpenAPI docs, profiles, and SLF4J logging")
    public static class DiagnosticsController {

        private static final Logger log = LoggerFactory.getLogger(DiagnosticsController.class);
        private static final String CORRELATION_HEADER = "X-Correlation-Id";
        private static final String MDC_CORRELATION_KEY = "correlationId";
        private static final Pattern SAFE_CORRELATION_ID = Pattern.compile("^[a-zA-Z0-9._-]{1,64}$");

        private final Environment environment;
        private final AuditSink auditSink;

        public DiagnosticsController(Environment environment, AuditSink auditSink) {
            this.environment = environment;
            this.auditSink = auditSink;
        }

        @Operation(
                summary = "Get active profile diagnostics",
                description = "Returns the active Spring profiles and configured audit sink mode.")
        @ApiResponses({
                @ApiResponse(
                        responseCode = "200",
                        description = "Diagnostics retrieved successfully",
                        content = @Content(schema = @Schema(implementation = DiagnosticResponse.class))),
                @ApiResponse(responseCode = "500", description = "Unexpected server error")
        })
        @GetMapping("/profile")
        public ResponseEntity<DiagnosticResponse> getProfileInfo(
                @Parameter(description = "Optional client-supplied correlation ID")
                @RequestHeader(value = CORRELATION_HEADER, required = false) String incomingId) {
            String correlationId = resolveCorrelationId(incomingId);
            MDC.put(MDC_CORRELATION_KEY, correlationId);
            try {
                List<String> profiles = List.of(environment.getActiveProfiles());
                log.info("Fetched profile diagnostics: profiles={} auditMode={}", profiles, auditSink.mode());
                auditSink.record("PROFILE_READ", Map.of("auditMode", auditSink.mode()));

                DiagnosticResponse response = new DiagnosticResponse(
                        correlationId, profiles, auditSink.mode(), Instant.now());
                return ResponseEntity.ok()
                        .header(CORRELATION_HEADER, correlationId)
                        .body(response);
            } finally {
                // Always clear MDC to prevent context leaks across pooled servlet threads
                MDC.remove(MDC_CORRELATION_KEY);
            }
        }

        @Operation(
                summary = "Record a diagnostic event",
                description = "Demonstrates log levels (TRACE/DEBUG/INFO/WARN/ERROR) with parameterized SLF4J calls.")
        @ApiResponses({
                @ApiResponse(responseCode = "201", description = "Event logged successfully"),
                @ApiResponse(responseCode = "400", description = "Invalid request payload")
        })
        @PostMapping("/events")
        public ResponseEntity<Map<String, Object>> recordEvent(
                @Valid @RequestBody DiagnosticRequest request,
                @RequestHeader(value = CORRELATION_HEADER, required = false) String incomingId) {
            String correlationId = resolveCorrelationId(incomingId);
            MDC.put(MDC_CORRELATION_KEY, correlationId);
            try {
                // Parameterized placeholders avoid unnecessary string concatenation when level is disabled
                log.debug("Processing diagnostic event: action={} source={}", request.action(), request.source());
                if ("SIMULATE_WARN".equalsIgnoreCase(request.action())) {
                    log.warn("Simulated warning triggered by source={}", request.source());
                }
                auditSink.record(request.action(), Map.of("source", request.source()));
                return ResponseEntity.status(HttpStatus.CREATED)
                        .header(CORRELATION_HEADER, correlationId)
                        .body(Map.of(
                                "correlationId", correlationId,
                                "action", request.action(),
                                "recordedAt", Instant.now()));
            } finally {
                MDC.remove(MDC_CORRELATION_KEY);
            }
        }

        @Operation(summary = "Inspect log level behavior by code")
        @GetMapping("/levels/{level}")
        public ResponseEntity<String> demoLogLevel(
                @Parameter(description = "Log level name", example = "INFO")
                @PathVariable String level) {
            String normalizedLevel = level.toUpperCase(Locale.ROOT);
            switch (normalizedLevel) {
                case "TRACE" -> log.trace("TRACE: fine-grained diagnostic message");
                case "DEBUG" -> log.debug("DEBUG: developer troubleshooting context");
                case "INFO" -> log.info("INFO: normal application lifecycle milestone");
                case "WARN" -> log.warn("WARN: recoverable anomaly worth investigating");
                case "ERROR" -> log.error("ERROR: failure requiring immediate attention");
                default -> {
                    log.warn("Unsupported log level requested: {}", normalizedLevel);
                    return ResponseEntity.badRequest().body("Unsupported level: " + normalizedLevel);
                }
            }
            return ResponseEntity.ok("Logged message at level " + normalizedLevel);
        }

        private String resolveCorrelationId(String incomingId) {
            if (incomingId != null) {
                String trimmed = incomingId.trim();
                if (SAFE_CORRELATION_ID.matcher(trimmed).matches()) {
                    return trimmed;
                }
            }
            return UUID.randomUUID().toString();
        }
    }

    /*
     * Sample multi-profile configuration (src/main/resources/application.yml):
     *
     * spring:
     *   application:
     *     name: caretrack-service
     *   profiles:
     *     active: dev
     *
     * springdoc:
     *   api-docs:
     *     path: /v3/api-docs
     *   swagger-ui:
     *     path: /swagger-ui.html
     *
     * logging:
     *   pattern:
     *     console: "%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level [%X{correlationId}] %logger{36} - %msg%n"
     *
     * ---
     * spring:
     *   config:
     *     activate:
     *       on-profile: dev
     * logging:
     *   level:
     *     root: INFO
     *     com.caretrack: DEBUG
     * caretrack:
     *   api:
     *     server-url: http://localhost:8080
     *
     * ---
     * spring:
     *   config:
     *     activate:
     *       on-profile: prod
     * springdoc:
     *   swagger-ui:
     *     enabled: false
     * logging:
     *   level:
     *     root: WARN
     *     com.caretrack: INFO
     * caretrack:
     *   api:
     *     server-url: https://api.caretrack.example.com
     */
}
