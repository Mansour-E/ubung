# MEDIPOLIS INTERVIEW-PROJEKT — BUG-LISTE & AUFGABEN

Du hast ein reales Medipolis-Integrationsprojekt vor dir.
Es simuliert den echten Workflow: Krankenhaus → FHIR-Verordnung → Java-Service → Apotheke.

Das Projekt enthaelt 10 absichtliche Bugs / Probleme.
Deine Aufgabe ist es, sie zu finden, zu erklaeren UND zu fixen.

---

## ARCHITEKTUR DES PROJEKTS

Krankenhaus Jena
    | (POST FHIR MedicationRequest via mTLS REST)
    v
MedicationOrderController          <- REST-Eingang
    |
    v
MedicationOrderService             <- Kernlogik
    +-- DosageCalculationService   <- Gewichtsbasierte Dosierung
    +-- PatientOrderRepository     <- PostgreSQL (Testcontainers in Tests)
    +-- RabbitTemplate             <- Apotheken-Queue (RabbitMQ)
                                        |
                                        v
                                   pharmacy.production.orders  (Queue)
                                        | (bei Fehler)
                                        v
                                   pharmacy.production.orders.dlq (Dead Letter Queue)

---

## DIE 10 BUGS — FINDE SIE ALLE

### BUG #1 — Passwort im Klartext [KRITISCH - SECURITY]
Datei: src/main/resources/application.yml
Problem: ?
Fix: ?

---

### BUG #2 — Division durch Null moeglich [KRITISCH - CRASH]
Datei: DosageCalculationService.java, Methode calculateWeightBasedDose()
Problem: ?
Test der schlaegt fehl: DosageCalculationServiceTest -> shouldThrowWhenWeightIsZero
Fix: ?

---

### BUG #3 — Falsche Vergleichslogik (Grenzwert) [LOGIK]
Datei: DosageCalculationService.java, Methode determinePriority()
Problem: ?
Test der schlaegt fehl: DosageCalculationServiceTest -> shouldReturnUrgentForExactThreshold
Fix: ?

---

### BUG #4 — Dead Letter Queue funktioniert nicht [KRITISCH - DATENVERLUST]
Datei: RabbitMqConfig.java
Problem: ?
Fix: ?

---

### BUG #5 — MDC wird nicht gecleart [KRITISCH - FALSCHE LOGS]
Datei: MedicationOrderService.java, Methode processMedicationRequest()
Problem: ?
Fix: ?

---

### BUG #6 — Patientendaten im Log [KRITISCH - DSGVO-VERSTOSS]
Datei: MedicationOrderService.java, Methode validateRequest()
Problem: ?
Fix: ?

---

### BUG #7 — @Transactional rollt FAILED-Status zurueck [KRITISCH - DATEN-INKONSISTENZ]
Datei: MedicationOrderService.java, Annotation auf processMedicationRequest()
Problem: ?
Test: MedicationOrderIntegrationTest -> shouldExplainTransactionalBug
Fix: ?

---

### BUG #8 — Kein globaler Exception Handler [SECURITY]
Datei: MedicationOrderController.java (kein @ControllerAdvice vorhanden)
Problem: ?
Fix: ?

---

### BUG #9 — Interne Fehlermeldung in API-Antwort [SECURITY]
Datei: MedicationOrderController.java, Methode getOrderStatus()
Problem: ?
Fix: ?

---

### BUG #10 — FEHLENDE IMPLEMENTIERUNG [ARCHITEKTUR]
Datei: GlobalExceptionHandler.java ist leer!
Problem: Ohne globalen Handler gibt Spring Boot bei unbekannten Exceptions
         den kompletten Stack-Trace zurueck — inkl. interner Systeminfos.
Aufgabe: Implementiere die Klasse vollstaendig!

---

## DEINE AUFGABEN (In dieser Reihenfolge)

### Phase 1: Code Review (15 Min.)
Lies alle Java-Dateien. Identifiziere alle 10 Bugs.
Schreibe fuer jeden Bug:
- Was ist das Problem?
- Was ist der Fix?
- Kategorie: Security / Logik / Performance / DSGVO / Architektur

### Phase 2: Tests ausfuehren (10 Min.)
  mvn test -Dtest=DosageCalculationServiceTest

Welche Tests schlagen fehl? Warum?
Ist der Test falsch — oder der Produktionscode?

### Phase 3: Bugs fixen (20 Min.)
Prioritaet:
1. BUG #1  — Passwort (Security)
2. BUG #6  — DSGVO Logging
3. BUG #2  — Division by Zero (Crash)
4. BUG #3  — Grenzwert Logik
5. BUG #4  — DLQ Routing Key
6. BUG #5  — MDC nicht gecleart
7. BUG #7  — @Transactional Fix
8. BUG #8 + #10 — GlobalExceptionHandler implementieren

### Phase 4: Neuen Test schreiben (15 Min.)
Schreibe einen Test der beweist dass BUG #3 gefixt ist.
Schreibe einen Test der beweist dass BUG #7 gefixt ist.

---

## INTERVIEW-TIPPS

Wenn der Tech-Lead fragt:
"Welchen Bug haeltst du fuer den kritischsten?"
-> BUG #6 (DSGVO): Patientendaten in Logs sind im deutschen Gesundheitswesen
   ein sofortiger Compliance-Verstoss nach Art. 4 DSGVO / § 22 BDSG.

"Wie haettest du das im Code-Review erkannt?"
-> SonarQube-Plugin + manuelle Pruefung jedes log.*()-Calls.
   Regel: Nur correlationId im Log, niemals Patientendaten.

"Was ist der Unterschied zwischen BUG #5 (MDC) und BUG #6 (DSGVO-Log)?"
-> BUG #5: Falsche correlationId im Log (technische Korrektheit)
-> BUG #6: Echte Patientendaten im Log (Compliance/Datenschutz)
