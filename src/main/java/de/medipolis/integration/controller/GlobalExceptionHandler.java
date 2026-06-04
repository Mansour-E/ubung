package de.medipolis.integration.controller;

// ❌ BUG #10: Diese Klasse ist leer und hat keine Annotationen!
// WARUM: Ohne @RestControllerAdvice gibt Spring Boot bei unbekannten Exceptions
//        den kompletten Stack-Trace als JSON zurueck. Das ist ein Sicherheitsproblem
//        und ein DSGVO-Problem (interne Systeminformationen nach aussen sichtbar).
//
// ✅ SOLUTION: Die Klasse so implementieren:
//
// import de.medipolis.integration.exception.FhirValidationException;
// import de.medipolis.integration.exception.PharmacyUnavailableException;
// import de.medipolis.integration.model.Dtos.ErrorResponseDto;
// import org.slf4j.Logger;
// import org.slf4j.LoggerFactory;
// import org.springframework.http.HttpStatus;
// import org.springframework.http.ResponseEntity;
// import org.springframework.web.bind.MethodArgumentNotValidException;
// import org.springframework.web.bind.annotation.ExceptionHandler;
// import org.springframework.web.bind.annotation.RestControllerAdvice;
// import java.time.LocalDateTime;
// import java.time.format.DateTimeFormatter;
//
// @RestControllerAdvice
// public class GlobalExceptionHandler {
//
//     private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
//
//     // Fall 1: @Valid schlaegt fehl (fehlende Pflichtfelder, falsche Formate)
//     @ExceptionHandler(MethodArgumentNotValidException.class)
//     public ResponseEntity<ErrorResponseDto> handleValidationException(
//             MethodArgumentNotValidException ex) {
//
//         // Alle Validierungsfehler sammeln und als eine Nachricht zusammenfassen
//         String message = ex.getBindingResult().getFieldErrors().stream()
//                 .map(err -> err.getField() + ": " + err.getDefaultMessage())
//                 .collect(Collectors.joining(", "));
//
//         log.warn("Validierungsfehler: {}", message);
//
//         return ResponseEntity.badRequest().body(new ErrorResponseDto(
//                 null, "VALIDATION_ERROR", message, timestamp()
//         ));
//     }
//
//     // Fall 2: FHIR-Daten ungueltig
//     @ExceptionHandler(FhirValidationException.class)
//     public ResponseEntity<ErrorResponseDto> handleFhirValidation(FhirValidationException ex) {
//         log.warn("FHIR Validierungsfehler, correlationId={}: {}", ex.getCorrelationId(), ex.getMessage());
//         return ResponseEntity.badRequest().body(new ErrorResponseDto(
//                 ex.getCorrelationId(), "FHIR_VALIDATION_ERROR", ex.getMessage(), timestamp()
//         ));
//     }
//
//     // Fall 3: Apotheke nicht erreichbar
//     @ExceptionHandler(PharmacyUnavailableException.class)
//     public ResponseEntity<ErrorResponseDto> handlePharmacyUnavailable(PharmacyUnavailableException ex) {
//         log.error("Apotheke nicht erreichbar, correlationId={}", ex.getCorrelationId());
//         return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ErrorResponseDto(
//                 ex.getCorrelationId(), "PHARMACY_UNAVAILABLE",
//                 "Apotheke voruebergehend nicht erreichbar.", timestamp()
//         ));
//     }
//
//     // Fall 4: Alle anderen unbekannten Exceptions (catch-all)
//     // WICHTIG: Nach aussen immer eine generische Nachricht!
//     //          Den echten Fehler nur intern loggen.
//     @ExceptionHandler(Exception.class)
//     public ResponseEntity<ErrorResponseDto> handleUnexpected(Exception ex) {
//         log.error("Unerwarteter Fehler: ", ex);  // Stack-Trace nur im Log, nicht in der API!
//         return ResponseEntity.internalServerError().body(new ErrorResponseDto(
//                 null, "INTERNAL_ERROR",
//                 "Ein interner Fehler ist aufgetreten. Bitte den Support kontaktieren.",
//                 timestamp()
//         ));
//     }
//
//     private String timestamp() {
//         return LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
//     }
// }

public class GlobalExceptionHandler {
    // TODO: Implementiere mich mit dem Code aus den Kommentaren oben!
}
