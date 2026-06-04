package de.medipolis.integration.exception;

/**
 * Wird geworfen, wenn die Apotheken-Queue nicht erreichbar ist.
 * Loest den Dead-Letter-Queue Mechanismus aus.
 */
public class PharmacyUnavailableException extends RuntimeException {

    private final String correlationId;

    public PharmacyUnavailableException(String message, String correlationId, Throwable cause) {
        super(message, cause);
        this.correlationId = correlationId;
    }

    public String getCorrelationId() {
        return correlationId;
    }
}
