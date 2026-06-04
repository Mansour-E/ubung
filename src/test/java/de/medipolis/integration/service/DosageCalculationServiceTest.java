package de.medipolis.integration.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit-Tests fuer DosageCalculationService.
 *
 * AUFGABE FUER DEN KANDIDATEN:
 * Fuehre diese Tests aus:
 *   mvn test -Dtest=DosageCalculationServiceTest
 *
 * Zwei Tests schlagen fehl!
 * Entscheide jeweils: Ist der TEST falsch — oder der PRODUKTIONSCODE?
 * Begruende deine Antwort und fixe das richtige.
 */
class DosageCalculationServiceTest {

    private DosageCalculationService service;

    @BeforeEach
    void setUp() {
        service = new DosageCalculationService();
    }

    @Nested
    @DisplayName("calculateWeightBasedDose()")
    class WeightBasedDoseTests {

        @Test
        @DisplayName("PASS: 250mg Basis bei 70kg Koerpergewicht")
        void shouldCalculateNormalDose() {
            BigDecimal result = service.calculateWeightBasedDose(
                    new BigDecimal("250.00"),
                    new BigDecimal("70.0")
            );
            assertThat(result).isEqualByComparingTo(new BigDecimal("250.00"));
        }

        @Test
        @DisplayName("PASS: Kein Gewicht angegeben -> Basis-Dosierung unveraendert")
        void shouldReturnBaseDoseWhenWeightIsNull() {
            BigDecimal result = service.calculateWeightBasedDose(
                    new BigDecimal("300.00"), null
            );
            assertThat(result).isEqualByComparingTo(new BigDecimal("300.00"));
        }

        @Test
        @DisplayName("FAIL erwartet: Gewicht = 0kg -> IllegalArgumentException (BUG #2)")
        void shouldThrowWhenWeightIsZero() {
            // Dieser Test schlaegt fehl, weil der Code keine Pruefung fuer weightKg == 0 hat.
            // Es wird eine ArithmeticException geworfen statt einer IllegalArgumentException.
            // DEINE AUFGABE: Fixe DosageCalculationService so dass dieser Test BESTEHT.
            assertThatThrownBy(() ->
                    service.calculateWeightBasedDose(
                            new BigDecimal("200.00"),
                            BigDecimal.ZERO
                    ))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Gewicht");
        }

        @Test
        @DisplayName("PASS: Basis-Dosierung null -> IllegalArgumentException")
        void shouldThrowWhenBaseDoseIsNull() {
            assertThatThrownBy(() ->
                    service.calculateWeightBasedDose(null, new BigDecimal("70")))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("determinePriority()")
    class PriorityTests {

        @Test
        @DisplayName("PASS: 600mg -> URGENT")
        void shouldReturnUrgentForHighDose() {
            assertThat(service.determinePriority(new BigDecimal("600.00")))
                    .isEqualTo("URGENT");
        }

        @Test
        @DisplayName("PASS: 250mg -> NORMAL")
        void shouldReturnNormalForLowDose() {
            assertThat(service.determinePriority(new BigDecimal("250.00")))
                    .isEqualTo("NORMAL");
        }

        @Test
        @DisplayName("FAIL erwartet: Genau 500mg muss URGENT sein (BUG #3 - Grenzwert)")
        void shouldReturnUrgentForExactThreshold() {
            // Dieser Test schlaegt fehl wegen BUG #3:
            // compareTo() == 1 schliesst den Grenzwert 500 aus.
            // Bei 500mg gibt compareTo 0 zurueck -> Bedingung false -> faelschlich NORMAL.
            // DEINE AUFGABE: Fixe determinePriority() so dass dieser Test BESTEHT.
            assertThat(service.determinePriority(new BigDecimal("500.00")))
                    .as("Bei genau 500mg muss die Prioritaet URGENT sein (>= 500)")
                    .isEqualTo("URGENT");
        }

        @Test
        @DisplayName("PASS: 499.99mg -> NORMAL (direkt unter Schwelle)")
        void shouldReturnNormalJustBelowThreshold() {
            assertThat(service.determinePriority(new BigDecimal("499.99")))
                    .isEqualTo("NORMAL");
        }
    }
}
