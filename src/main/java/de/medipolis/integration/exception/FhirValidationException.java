package de.medipolis.integration.exception;

/**
 * Wird geworfen, wenn eine eingehende FHIR-Nachricht strukturell ungueltig ist.
 * Fuehrt zu einer 400 Bad Request Antwort.
 */
public class FhirValidationException extends RuntimeException {

    private final String correlationId;

    public FhirValidationException(String message, String correlationId) {
        super(message);
        this.correlationId = correlationId;
    }

    public String getCorrelationId() {
        return correlationId;
    }
}
