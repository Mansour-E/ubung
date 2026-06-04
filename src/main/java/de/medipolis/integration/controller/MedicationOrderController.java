package de.medipolis.integration.controller;

import de.medipolis.integration.exception.FhirValidationException;
import de.medipolis.integration.exception.PharmacyUnavailableException;
import de.medipolis.integration.model.Dtos.*;
import de.medipolis.integration.service.MedicationOrderService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/v1/medication-orders")
public class MedicationOrderController {

    private static final Logger log = LoggerFactory.getLogger(MedicationOrderController.class);

    private final MedicationOrderService medicationOrderService;

    public MedicationOrderController(MedicationOrderService medicationOrderService) {
        this.medicationOrderService = medicationOrderService;
    }

    @PostMapping
    public ResponseEntity<?> receiveMedicationOrder(
            @Valid @RequestBody FhirMedicationRequestDto request) {

        log.info("POST /api/v1/medication-orders von Krankenhaus: {}", request.sourceHospital());

        try {
            OrderAcknowledgementDto response = medicationOrderService.processMedicationRequest(request);
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);

        } catch (FhirValidationException e) {
            log.warn("Validierungsfehler, correlationId={}: {}", e.getCorrelationId(), e.getMessage());
            var error = new ErrorResponseDto(
                    e.getCorrelationId(),
                    "VALIDATION_ERROR",
                    e.getMessage(),
                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            );
            return ResponseEntity.badRequest().body(error);

        } catch (PharmacyUnavailableException e) {
            log.error("Apotheke nicht erreichbar, correlationId={}", e.getCorrelationId());
            var error = new ErrorResponseDto(
                    e.getCorrelationId(),
                    "PHARMACY_UNAVAILABLE",
                    "Apotheke voruebergehend nicht erreichbar. Bitte in 5 Minuten erneut versuchen.",
                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            );
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
        }

        // ❌ BUG #8: Kein globaler Exception Handler vorhanden!
        // WARUM: Wenn eine unerwartete Exception auftritt (z.B. NullPointerException,
        //        DataIntegrityViolationException aus der DB, oder eine neue Exception
        //        die hier nicht abgefangen wird), gibt Spring Boot automatisch den
        //        kompletten Java Stack-Trace als JSON zurueck.
        //        Das sieht so aus:
        //        { "trace": "java.lang.NullPointerException at de.medipolis.service..." }
        //        Das ist ein Sicherheitsproblem (interne Struktur sichtbar) UND
        //        ein DSGVO-Problem (Stack-Trace kann Patientendaten enthalten).
        //
        // ✅ SOLUTION: Eine separate Klasse GlobalExceptionHandler.java erstellen
        //   mit der Annotation @RestControllerAdvice.
        //   Diese Klasse faengt alle nicht behandelten Exceptions ab und gibt
        //   immer eine saubere, generische ErrorResponseDto zurueck.
        //   Den echten Stack-Trace nur intern per log.error() loggen.
        //   Siehe GlobalExceptionHandler.java — dort steht deine Aufgabe!
    }

    @GetMapping("/{correlationId}/status")
    public ResponseEntity<?> getOrderStatus(@PathVariable String correlationId) {
        try {
            var order = medicationOrderService.getOrderStatus(correlationId);
            return ResponseEntity.ok(new OrderAcknowledgementDto(
                    order.getCorrelationId(),
                    order.getStatus().name(),
                    "Status abgerufen"
            ));
        } catch (RuntimeException e) {

            // ❌ BUG #9: Das Muster hier ist gefaehrlich!
            // WARUM: In getOrderStatus() wird e.getMessage() zwar nicht direkt
            //        zurueckgegeben, aber das Muster "catch RuntimeException ohne
            //        spezifische Behandlung" ist gefaehrlich.
            //        Wenn der Service eine andere RuntimeException wirft
            //        (z.B. mit einer SQL-Fehlermeldung oder internen Systempfaden),
            //        und jemand spaeter e.getMessage() hinzufuegt, geht Information raus.
            //
            // ✅ SOLUTION: Nur spezifische Exceptions fangen, nie generische RuntimeException.
            //   Ausserdem immer mit correlationId loggen damit der Support den Fall findet:
            //
            //   } catch (EntityNotFoundException e) {
            //       log.warn("Verordnung nicht gefunden, correlationId={}", correlationId);
            //       return ResponseEntity.notFound().build();
            //   }
            return ResponseEntity.notFound().build();
        }
    }
}
