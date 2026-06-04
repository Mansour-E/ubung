package de.medipolis.integration.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Alle DTOs als Java Records — modern, unveraenderlich, kein Boilerplate.
 */
public class Dtos {

    /**
     * REST-Eingang: Vom Krankenhaus Jena gesendete Verordnung (FHIR MedicationRequest).
     */
    public record FhirMedicationRequestDto(
            @NotBlank(message = "FHIR Patient-ID darf nicht leer sein")
            String fhirPatientId,

            @NotBlank(message = "Patientenname darf nicht leer sein")
            String patientName,

            @NotBlank(message = "Medikament darf nicht leer sein")
            String medication,

            @NotNull(message = "Dosierung in mg ist Pflichtfeld")
            @Positive(message = "Dosierung muss positiv sein")
            BigDecimal dosageMg,

            // Gewicht fuer gewichtsbasierte Dosierungsberechnung (z.B. mg/kg bei Chemo)
            BigDecimal weightKg,

            @NotBlank(message = "Quell-Krankenhaus muss angegeben werden")
            String sourceHospital
    ) {}

    /**
     * Ausgang: Produktionsauftrag fuer die Medipolis-Spezialapotheke.
     * Wird in die RabbitMQ Queue "pharmacy.production.orders" geschrieben.
     */
    public record PharmacyProductionOrderDto(
            String correlationId,
            String fhirPatientId,
            String patientName,
            String medication,
            BigDecimal adjustedDosageMg,
            String priority,              // NORMAL | URGENT
            String sourceHospital
    ) {}

    /**
     * API-Antwort an den anfragenden Partner (Krankenhaus).
     */
    public record OrderAcknowledgementDto(
            String correlationId,
            String status,
            String message
    ) {}

    /**
     * Fehlerpayload — niemals Stack Traces in der API!
     */
    public record ErrorResponseDto(
            String correlationId,
            String errorCode,
            String message,
            String timestamp
    ) {}
}
