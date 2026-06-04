-- V1__init_schema.sql
-- Medipolis Integration Service - Initiales Schema

CREATE TABLE IF NOT EXISTS patient_orders (
    id            BIGSERIAL PRIMARY KEY,
    correlation_id VARCHAR(36) NOT NULL UNIQUE,
    fhir_patient_id VARCHAR(100) NOT NULL,
    patient_name  VARCHAR(255) NOT NULL,
    medication    VARCHAR(500) NOT NULL,
    dosage_mg     DECIMAL(10,2) NOT NULL,
    weight_kg     DECIMAL(5,2),
    status        VARCHAR(50) NOT NULL DEFAULT 'RECEIVED',
    source_hospital VARCHAR(255),
    created_at    TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP NOT NULL DEFAULT NOW(),
    error_message TEXT
);

CREATE INDEX idx_patient_orders_correlation_id ON patient_orders(correlation_id);
CREATE INDEX idx_patient_orders_status ON patient_orders(status);
CREATE INDEX idx_patient_orders_fhir_patient_id ON patient_orders(fhir_patient_id);

COMMENT ON TABLE patient_orders IS 'Verarbeitete Medikamenten-Bestellungen aus FHIR-Integrationen';
COMMENT ON COLUMN patient_orders.correlation_id IS 'UUID fuer Log-Tracing ueber alle Microservices';
