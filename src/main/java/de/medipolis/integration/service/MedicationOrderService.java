package de.medipolis.integration.service;

import de.medipolis.integration.exception.FhirValidationException;
import de.medipolis.integration.exception.PharmacyUnavailableException;
import de.medipolis.integration.model.Dtos.*;
import de.medipolis.integration.model.PatientOrder;
import de.medipolis.integration.repository.PatientOrderRepository;
import de.medipolis.integration.config.RabbitMqConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class MedicationOrderService {

    private static final Logger log = LoggerFactory.getLogger(MedicationOrderService.class);

    private final PatientOrderRepository repository;
    private final RabbitTemplate rabbitTemplate;
    private final DosageCalculationService dosageCalculationService;

    public MedicationOrderService(PatientOrderRepository repository,
                                   RabbitTemplate rabbitTemplate,
                                   DosageCalculationService dosageCalculationService) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
        this.dosageCalculationService = dosageCalculationService;
    }

    // ❌ BUG #7: @Transactional ohne noRollbackFor
    // WARUM: Wenn sendToPharmacy() eine PharmacyUnavailableException wirft,
    //        rollt @Transactional standardmaessig ALLES zurueck — auch den
    //        FAILED-Status den wir bewusst in der DB speichern wollen.
    //        Das Ergebnis: Die DB bleibt leer, der 2nd-Level-Support sieht nichts,
    //        der Fehler ist nicht nachvollziehbar. Im Gesundheitswesen kritisch!
    //
    // ✅ SOLUTION: Annotation ersetzen durch:
    //   @Transactional(noRollbackFor = PharmacyUnavailableException.class)
    //
    //   Damit wird der Rollback nur bei unerwarteten Exceptions ausgefuehrt.
    //   Bei PharmacyUnavailableException bleibt der FAILED-Status erhalten
    //   und der Support kann den Fall in Kibana nachvollziehen.
    @Transactional
    public OrderAcknowledgementDto processMedicationRequest(FhirMedicationRequestDto request) {
        String correlationId = UUID.randomUUID().toString();

        // ❌ BUG #5: MDC wird gesetzt aber NIEMALS gecleart!
        // WARUM: Spring verwendet einen Thread-Pool. Wenn dieser Thread fertig ist,
        //        kehrt er in den Pool zurueck und bearbeitet den naechsten Request.
        //        Die alte correlationId sitzt noch im MDC — der naechste Request
        //        bekommt also eine falsche ID in den Logs zugewiesen.
        //        Im Gesundheitswesen bedeutet das: Logs werden dem falschen
        //        Patienten-Vorgang zugeordnet. Compliance-Verstoss!
        //
        // ✅ SOLUTION: try-finally Block verwenden:
        //
        //   MDC.put("correlationId", correlationId);
        //   try {
        //       ... gesamte Logik hier drin ...
        //       return new OrderAcknowledgementDto(...);
        //   } finally {
        //       MDC.clear();  // wird IMMER ausgefuehrt, auch bei Exceptions
        //   }
        MDC.put("correlationId", correlationId);

        log.info("Neue Verordnung empfangen von Krankenhaus: {}", request.sourceHospital());

        validateRequest(request, correlationId);

        var adjustedDose = dosageCalculationService.calculateWeightBasedDose(
                request.dosageMg(), request.weightKg()
        );
        var priority = dosageCalculationService.determinePriority(adjustedDose);

        PatientOrder order = PatientOrder.builder()
                .correlationId(correlationId)
                .fhirPatientId(request.fhirPatientId())
                .patientName(request.patientName())
                .medication(request.medication())
                .dosageMg(adjustedDose)
                .weightKg(request.weightKg())
                .sourceHospital(request.sourceHospital())
                .status(PatientOrder.OrderStatus.VALIDATED)
                .build();

        repository.save(order);
        log.info("Verordnung gespeichert, correlationId={}", correlationId);

        sendToPharmacy(order, priority);

        return new OrderAcknowledgementDto(
                correlationId,
                "ACCEPTED",
                "Verordnung angenommen und an Apotheke weitergeleitet"
        );
    }

    private void validateRequest(FhirMedicationRequestDto request, String correlationId) {

        // ❌ BUG #6: Patientendaten werden ins Log geschrieben — DSGVO-Verstoss!
        // WARUM: Patientenname, FHIR-ID und Medikament sind personenbezogene Daten
        //        gemaess Art. 4 DSGVO und § 22 BDSG (Gesundheitsdaten = besondere
        //        Kategorie). Wenn diese Daten in Kibana/Graylog landen, haben
        //        potenziell alle Entwickler Zugriff darauf — das ist illegal.
        //        Im deutschen Gesundheitswesen kann das zu Bussgeldern fuehren.
        //
        // ✅ SOLUTION: Nur die correlationId ins Log schreiben, NIEMALS Patientendaten:
        //
        //   log.debug("Validiere Verordnung, correlationId={}", correlationId);
        //
        //   Die correlationId reicht um den Vorgang zu identifizieren.
        //   Wenn man mehr braucht, gibt es dafuer spezielle DSGVO-konforme
        //   Audit-Logs mit eingeschraenktem Zugriff — nicht den normalen App-Log.
        log.debug("Validiere Request: Patient={}, FHIR-ID={}, Medikament={}",
                request.patientName(),    // ← NIEMALS in Logs!
                request.fhirPatientId(),  // ← NIEMALS in Logs!
                request.medication());    // ← Kann Diagnose verraten!

        if (request.dosageMg().doubleValue() <= 0) {
            throw new FhirValidationException("Dosierung muss groesser als 0 sein", correlationId);
        }

        if (request.medication().trim().isEmpty()) {
            throw new FhirValidationException("Medikament darf nicht leer sein", correlationId);
        }
    }

    private void sendToPharmacy(PatientOrder order, String priority) {
        try {
            PharmacyProductionOrderDto pharmacyOrder = new PharmacyProductionOrderDto(
                    order.getCorrelationId(),
                    order.getFhirPatientId(),
                    order.getPatientName(),
                    order.getMedication(),
                    order.getDosageMg(),
                    priority,
                    order.getSourceHospital()
            );

            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.PHARMACY_EXCHANGE,
                    RabbitMqConfig.PHARMACY_QUEUE,
                    pharmacyOrder
            );

            order.setStatus(PatientOrder.OrderStatus.SENT_TO_PHARMACY);
            repository.save(order);
            log.info("Verordnung an Apotheke gesendet, correlationId={}", order.getCorrelationId());

        } catch (AmqpException e) {
            order.setStatus(PatientOrder.OrderStatus.FAILED);
            order.setErrorMessage(e.getMessage());
            repository.save(order);
            // Dieser save() wird wegen BUG #7 durch den Rollback rueckgaengig gemacht!
            // Nach dem Fix mit noRollbackFor bleibt der FAILED-Status erhalten.
            log.error("Fehler beim Senden an Apotheke, correlationId={}: {}",
                    order.getCorrelationId(), e.getMessage());
            throw new PharmacyUnavailableException(
                    "Apotheken-Queue nicht erreichbar", order.getCorrelationId(), e
            );
        }
    }

    public PatientOrder getOrderStatus(String correlationId) {
        return repository.findByCorrelationId(correlationId)
                .orElseThrow(() -> new RuntimeException("Verordnung nicht gefunden: " + correlationId));
    }
}
