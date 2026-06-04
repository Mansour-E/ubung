package de.medipolis.integration.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "patient_orders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "correlation_id", nullable = false, unique = true)
    @NotBlank
    private String correlationId;

    @Column(name = "fhir_patient_id", nullable = false)
    @NotBlank
    private String fhirPatientId;

    @Column(name = "patient_name", nullable = false)
    @NotBlank
    private String patientName;

    @Column(name = "medication", nullable = false)
    @NotBlank
    private String medication;

    @Column(name = "dosage_mg", nullable = false)
    @NotNull
    @Positive
    private BigDecimal dosageMg;

    @Column(name = "weight_kg")
    private BigDecimal weightKg;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Column(name = "source_hospital")
    private String sourceHospital;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "error_message")
    private String errorMessage;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = OrderStatus.RECEIVED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum OrderStatus {
        RECEIVED, VALIDATED, SENT_TO_PHARMACY, FAILED, DEAD_LETTER
    }
}
