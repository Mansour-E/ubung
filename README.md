# Medipolis Integration Service — Interview-Trainingsprojekt

Dieses Projekt simuliert exakt den Tech-Stack und die Aufgaben der CONVALES-Stelle.
Ziel: Dich auf das zweite Interview vorzubereiten.

---

## Projektstruktur

medipolis-interview/
+-- pom.xml                                         <- Maven + alle Dependencies
+-- BUG_LISTE.md                                    <- HIER ANFANGEN
+-- src/
    +-- main/
    |   +-- java/de/medipolis/integration/
    |   |   +-- MedipolisIntegrationApplication.java
    |   |   +-- config/
    |   |   |   +-- RabbitMqConfig.java             <- BUG #4 (DLQ Routing Key fehlt)
    |   |   +-- controller/
    |   |   |   +-- MedicationOrderController.java  <- BUG #8, #9
    |   |   |   +-- GlobalExceptionHandler.java     <- BUG #10 (leer, implementieren!)
    |   |   +-- exception/
    |   |   |   +-- FhirValidationException.java
    |   |   |   +-- PharmacyUnavailableException.java
    |   |   +-- model/
    |   |   |   +-- Dtos.java                       <- Java Records (modern!)
    |   |   |   +-- PatientOrder.java               <- JPA Entity
    |   |   +-- repository/
    |   |   |   +-- PatientOrderRepository.java
    |   |   +-- service/
    |   |       +-- DosageCalculationService.java   <- BUG #2, #3
    |   |       +-- MedicationOrderService.java     <- BUG #5, #6, #7
    |   +-- resources/
    |       +-- application.yml                     <- BUG #1 (Passwort im Klartext)
    |       +-- application-test.yml                <- Test-Config (Testcontainers)
    |       +-- db/migration/
    |           +-- V1__init_schema.sql             <- Flyway Migration
    +-- test/
        +-- java/de/medipolis/integration/
            +-- service/
            |   +-- DosageCalculationServiceTest.java  <- Unit-Tests (2 schlagen fehl!)
            +-- integration/
                +-- MedicationOrderIntegrationTest.java <- Testcontainers + WireMock

---

## Tech-Stack (exakt wie CONVALES)

Java 21          : Virtual Threads, Records
Spring Boot 3.2  : REST, JPA, AMQP
HAPI FHIR 7.0    : FHIR R4 Datenmodelle (MedicationRequest)
PostgreSQL 15    : Produktions-Datenbank
Flyway           : DB-Migrationen (kein ddl-auto: create!)
RabbitMQ 3.12    : Message Queue fuer Apotheke + Dead Letter Queue
Testcontainers   : Echte PostgreSQL in Tests (KEIN H2!)
WireMock 3.5     : Externes Krankenhaus-System simulieren
AssertJ          : Lesbare Test-Assertions

---

## Projekt starten

Voraussetzung: Java 21, Maven, Docker

# PostgreSQL starten
docker run -d --name medipolis-pg \
  -e POSTGRES_DB=medipolis_integration \
  -e POSTGRES_USER=medipolis \
  -e POSTGRES_PASSWORD=SuperGeheim123! \
  -p 5432:5432 postgres:15-alpine

# RabbitMQ starten
docker run -d --name medipolis-rabbit \
  -p 5672:5672 -p 15672:15672 \
  rabbitmq:3.12-management-alpine

# Service starten
./mvnw spring-boot:run

# Test-Request (sollte 202 Accepted zurueckgeben)
curl -X POST http://localhost:8080/api/v1/medication-orders \
  -H "Content-Type: application/json" \
  -d '{
    "fhirPatientId": "Patient/jena-001",
    "patientName": "Max Mustermann",
    "medication": "Carboplatin",
    "dosageMg": 450.00,
    "weightKg": 75.0,
    "sourceHospital": "Universitaetsklinikum Jena"
  }'

---

## Tests ausfuehren

# Nur Unit-Tests (kein Docker noetig, schnell)
mvn test -Dtest=DosageCalculationServiceTest

# Alle Tests inkl. Integrationstests (Docker muss laufen)
mvn test

# Einen spezifischen Integrationstest
mvn test -Dtest=MedicationOrderIntegrationTest

---

## Das lernst du mit diesem Projekt

1. FHIR-Integration   : FHIR R4 MedicationRequest Struktur verstehen
2. Java Records       : DTOs ohne Boilerplate (modern Java 21)
3. Testcontainers     : Echte PostgreSQL in Tests statt H2
4. WireMock           : Externe Krankenhaus-APIs simulieren (500er, Timeout)
5. RabbitMQ + DLQ     : Garantierte Zustellung + Dead Letter Queue
6. MDC-Logging        : Correlation IDs korrekt verwalten (try-finally!)
7. DSGVO im Code      : Was darf NIEMALS in die Logs?
8. @Transactional     : Rollback-Verhalten verstehen und kontrollieren
9. @ControllerAdvice  : Globale Fehlerbehandlung ohne Stack-Trace-Leaks

---

## Links

HAPI FHIR Docs        : https://hapifhir.io/hapi-fhir/docs/
FHIR R4 MedicationRequest : https://www.hl7.org/fhir/medicationrequest.html
Testcontainers Docs   : https://testcontainers.com
WireMock Docs         : https://wiremock.org/docs/spring-boot/
MDC Logging           : https://www.baeldung.com/mdc-in-log4j-2-logback
