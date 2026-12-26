package com.caretrack.testing;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Topic: Integration & API Testing
 * Sub-topics: Web slice testing (@WebMvcTest + MockMvc + @MockBean),
 *             full-stack API testing (@SpringBootTest RANDOM_PORT + TestRestTemplate),
 *             JSON path assertions, HTTP status/header verification
 * Reference: https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html
 */
public class IntegrationAndApiTesting {

    // 1. DTOs, SERVICE & CONTROLLER UNDER TEST
    public record CreatePatientRequest(
            @NotBlank(message = "Full name is required") String fullName,
            @NotBlank(message = "Email is required") @Email String email) {
    }

    public record PatientView(Long id, String fullName, String email) {
    }

    public interface PatientDirectoryService {
        PatientView create(CreatePatientRequest request);
        Optional<PatientView> findById(Long id);
    }

    @RestController
    @RequestMapping("/api/v1/directory/patients")
    public static class PatientDirectoryController {

        private final PatientDirectoryService service;

        public PatientDirectoryController(PatientDirectoryService service) {
            this.service = service;
        }

        @PostMapping
        public ResponseEntity<PatientView> create(@Valid @RequestBody CreatePatientRequest request) {
            PatientView created = service.create(request);
            URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                    .path("/{id}")
                    .buildAndExpand(created.id())
                    .toUri();
            return ResponseEntity.created(location).body(created);
        }

        @GetMapping("/{id}")
        public ResponseEntity<PatientView> getById(@PathVariable Long id) {
            return service.findById(id)
                    .map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        }
    }

    // 2. WEB SLICE TEST (@WebMvcTest loads ONLY MVC components — very fast)
    // addFilters = false disables Spring Security filters so this slice tests MVC routing/validation in isolation
    @WebMvcTest(PatientDirectoryController.class)
    @AutoConfigureMockMvc(addFilters = false)
    public static class PatientDirectoryControllerSliceTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockBean
        private PatientDirectoryService service;

        @Test
        @DisplayName("POST /api/v1/directory/patients returns 201 Created with Location header")
        void shouldCreatePatient() throws Exception {
            CreatePatientRequest request = new CreatePatientRequest("Kiran Patel", "kiran@caretrack.local");
            PatientView created = new PatientView(101L, "Kiran Patel", "kiran@caretrack.local");
            when(service.create(any(CreatePatientRequest.class))).thenReturn(created);

            mockMvc.perform(post("/api/v1/directory/patients")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "http://localhost/api/v1/directory/patients/101"))
                    .andExpect(jsonPath("$.id").value(101))
                    .andExpect(jsonPath("$.fullName").value("Kiran Patel"))
                    .andExpect(jsonPath("$.email").value("kiran@caretrack.local"));
        }

        @Test
        @DisplayName("POST /api/v1/directory/patients returns 400 Bad Request for invalid payload")
        void shouldRejectInvalidPayload() throws Exception {
            CreatePatientRequest invalid = new CreatePatientRequest("", "not-an-email");

            mockMvc.perform(post("/api/v1/directory/patients")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("GET /api/v1/directory/patients/{id} returns 404 when missing")
        void shouldReturnNotFoundWhenMissing() throws Exception {
            when(service.findById(999L)).thenReturn(Optional.empty());

            mockMvc.perform(get("/api/v1/directory/patients/999"))
                    .andExpect(status().isNotFound());
        }
    }

    // 3. FULL-CONTEXT INTEGRATION TEST (boots embedded server on a random port)
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
    @ActiveProfiles("test")
    public static class PatientApiIntegrationTest {

        @Autowired
        private TestRestTemplate restTemplate;

        @Test
        @DisplayName("Actuator health endpoint responds UP over real HTTP")
        void healthEndpointIsUp() {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    "/actuator/health",
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {});
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().get("status")).isEqualTo("UP");
        }
    }

    /*
     * Real-infrastructure integration testing tip (Testcontainers):
     *
     * @Testcontainers
     * @SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
     * class MySqlKafkaIntegrationTest {
     *     @Container
     *     static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");
     *
     *     @DynamicPropertySource
     *     static void registerProps(DynamicPropertyRegistry registry) {
     *         registry.add("spring.datasource.url", mysql::getJdbcUrl);
     *         registry.add("spring.datasource.username", mysql::getUsername);
     *         registry.add("spring.datasource.password", mysql::getPassword);
     *     }
     * }
     */
}
