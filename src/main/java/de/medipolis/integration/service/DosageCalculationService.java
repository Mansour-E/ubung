package de.medipolis.integration.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class DosageCalculationService {

    private static final Logger log = LoggerFactory.getLogger(DosageCalculationService.class);

    public BigDecimal calculateWeightBasedDose(BigDecimal baseDoseMg, BigDecimal weightKg) {
        if (baseDoseMg == null) {
            throw new IllegalArgumentException("Basis-Dosierung darf nicht null sein");
        }

        if (weightKg == null) {
            log.warn("Kein Koerpergewicht angegeben, nutze Basis-Dosierung ohne Anpassung");
            return baseDoseMg;
        }

        // ❌ BUG #2: Keine Pruefung ob weightKg gleich 0 ist!
        // WARUM: BigDecimal.divide() wirft eine ArithmeticException wenn der Divisor 0 ist.
        //        Das wuerde den gesamten Service zum Absturz bringen.
        //        Ein Patient mit Gewicht 0 ist zwar unrealistisch, aber defensiver Code
        //        muss jeden moeglichen Eingabewert behandeln koennen.
        //
        // ✅ SOLUTION: Pruefung direkt nach der null-Pruefung einfuegen:
        //
        //   if (weightKg.compareTo(BigDecimal.ZERO) <= 0) {
        //       throw new IllegalArgumentException(
        //           "Gewicht muss groesser als 0 sein, erhalten: " + weightKg);
        //   }
        //
        // Damit bekommt der Aufrufer eine saubere IllegalArgumentException
        // mit einer klaren Fehlermeldung statt einer kryptischen ArithmeticException.

        BigDecimal adjustmentFactor = baseDoseMg.divide(weightKg, 4, RoundingMode.HALF_UP);
        BigDecimal adjustedDose = adjustmentFactor.multiply(weightKg);

        log.info("Dosierungsberechnung: Basis={}mg, Gewicht={}kg, Angepasst={}mg",
                baseDoseMg, weightKg, adjustedDose);

        return adjustedDose.setScale(2, RoundingMode.HALF_UP);
    }

    public String determinePriority(BigDecimal dosageMg) {
        BigDecimal urgentThreshold = new BigDecimal("500");

        // ❌ BUG #3: compareTo() == 1 schliesst den Grenzwert (500.00) aus!
        // WARUM: compareTo() gibt drei moegliche Werte zurueck:
        //        -1 = kleiner als threshold
        //         0 = exakt gleich wie threshold  <-- dieser Fall wird hier ignoriert!
        //         1 = groesser als threshold
        //        Bei exakt 500mg gibt compareTo 0 zurueck.
        //        Die Bedingung (== 1) ist false → Ergebnis ist faelschlich NORMAL.
        //        Ein 500mg-Patient bekommt keine URGENT-Behandlung — gefaehrlich!
        //
        // ✅ SOLUTION: == 1 ersetzen durch >= 0
        //
        //   if (dosageMg.compareTo(urgentThreshold) >= 0) {
        //       return "URGENT";
        //   }
        //
        // >= 0 bedeutet: "groesser als ODER gleich" → 500mg und alles drueber = URGENT.

        if (dosageMg.compareTo(urgentThreshold) == 1) {
            return "URGENT";
        }
        return "NORMAL";
    }
}
