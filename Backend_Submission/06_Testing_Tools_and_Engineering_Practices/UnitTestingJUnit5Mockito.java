package com.caretrack.testing;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Topic: Unit Testing with JUnit 5, Mockito & AssertJ
 * Sub-topics: @ExtendWith(MockitoExtension.class), @Mock, @InjectMocks, @Captor,
 *             @Nested, @DisplayName, @ParameterizedTest, Arrange-Act-Assert (AAA)
 * Reference: https://junit.org/junit5/docs/current/user-guide/
 *            https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html
 */
public class UnitTestingJUnit5Mockito {

    // 1. PRODUCTION CODE UNDER TEST
    public record PatientAccount(Long id, String fullName, String email, boolean active) {
    }

    public interface PatientAccountRepository {
        boolean existsByEmailIgnoreCase(String email);
        Optional<PatientAccount> findById(Long id);
        PatientAccount save(PatientAccount account);
    }

    public static class DuplicateEmailException extends RuntimeException {
        public DuplicateEmailException(String email) {
            super("Email already registered: " + email);
        }
    }

    public static class PatientAccountService {

        private final PatientAccountRepository repository;

        public PatientAccountService(PatientAccountRepository repository) {
            this.repository = repository;
        }

        public PatientAccount register(String fullName, String rawEmail) {
            if (fullName == null || fullName.isBlank()) {
                throw new IllegalArgumentException("Full name must not be blank");
            }
            if (rawEmail == null || !rawEmail.contains("@")) {
                throw new IllegalArgumentException("Valid email is required");
            }
            String normalizedEmail = rawEmail.trim().toLowerCase();
            if (repository.existsByEmailIgnoreCase(normalizedEmail)) {
                throw new DuplicateEmailException(normalizedEmail);
            }
            return repository.save(new PatientAccount(null, fullName.trim(), normalizedEmail, true));
        }

        public int calculateRiskScore(int age, boolean smoker) {
            int base = age >= 60 ? 3 : (age >= 40 ? 2 : 1);
            return smoker ? base + 2 : base;
        }
    }

    // 2. UNIT TEST SUITE
    @ExtendWith(MockitoExtension.class)
    public static class PatientAccountServiceTest {

        @Mock
        private PatientAccountRepository repository;

        @InjectMocks
        private PatientAccountService service;

        @Captor
        private ArgumentCaptor<PatientAccount> accountCaptor;

        @BeforeEach
        void setUp() {
            // MockitoExtension initializes @Mock, @InjectMocks, and @Captor automatically
        }

        @Nested
        @DisplayName("register()")
        class RegisterTests {

            @Test
            @DisplayName("should normalize email, mark active, and save patient")
            void shouldRegisterNewPatient() {
                // Arrange
                when(repository.existsByEmailIgnoreCase("anita.rao@caretrack.local")).thenReturn(false);
                when(repository.save(any(PatientAccount.class)))
                        .thenAnswer(inv -> {
                            PatientAccount incoming = inv.getArgument(0);
                            return new PatientAccount(42L, incoming.fullName(), incoming.email(), incoming.active());
                        });

                // Act
                PatientAccount result = service.register("  Anita Rao  ", "  ANITA.RAO@CareTrack.local ");

                // Assert
                assertThat(result.id()).isEqualTo(42L);
                assertThat(result.fullName()).isEqualTo("Anita Rao");
                assertThat(result.email()).isEqualTo("anita.rao@caretrack.local");
                assertThat(result.active()).isTrue();

                verify(repository, times(1)).save(accountCaptor.capture());
                PatientAccount persisted = accountCaptor.getValue();
                assertThat(persisted.email()).isEqualTo("anita.rao@caretrack.local");
                assertThat(persisted.fullName()).isEqualTo("Anita Rao");
            }

            @Test
            @DisplayName("should throw DuplicateEmailException and skip save when email exists")
            void shouldRejectDuplicateEmail() {
                // Arrange
                when(repository.existsByEmailIgnoreCase("dup@caretrack.local")).thenReturn(true);

                // Act & Assert
                assertThatThrownBy(() -> service.register("Ravi Kumar", "dup@caretrack.local"))
                        .isInstanceOf(DuplicateEmailException.class)
                        .hasMessageContaining("dup@caretrack.local");

                verify(repository, never()).save(any());
            }

            @ParameterizedTest
            @ValueSource(strings = {"", "   ", "invalid-email"})
            @DisplayName("should reject invalid email values")
            void shouldRejectInvalidEmail(String invalidEmail) {
                assertThatThrownBy(() -> service.register("Meera Nair", invalidEmail))
                        .isInstanceOf(IllegalArgumentException.class);

                verify(repository, never()).existsByEmailIgnoreCase(any());
                verify(repository, never()).save(any());
            }
        }

        @Nested
        @DisplayName("calculateRiskScore()")
        class RiskScoreTests {

            @ParameterizedTest(name = "age={0}, smoker={1} -> expectedScore={2}")
            @CsvSource({
                    "25, false, 1",
                    "25, true,  3",
                    "45, false, 2",
                    "45, true,  4",
                    "65, false, 3",
                    "65, true,  5"
            })
            void shouldCalculateExpectedRiskScore(int age, boolean smoker, int expectedScore) {
                assertThat(service.calculateRiskScore(age, smoker)).isEqualTo(expectedScore);
            }
        }
    }
}
