# Maiia Pro — Architecture

Practitioner appointment booking: a Spring Boot API (`src/`) and a Next.js client (`client/`).
How to run it: see the [README](../README.md).

## Contents

1. [Overview](#1-overview)
2. [Code organization](#2-code-organization)
3. [Domain model](#3-domain-model)
4. [API](#4-api)
5. [Business rules](#5-business-rules)
6. [Tests](#6-tests)
7. [Known limitations](#7-known-limitations)

---

## 1. Overview

A practitioner declares working hours (`TimeSlot`). The API splits them into bookable availabilities (`Availability`), leaving out existing appointments (`Appointment`). A patient books one of these availabilities.

```mermaid
flowchart LR
    A[Working hours<br/>TimeSlot] -->|split| B[Availability]
    B -->|booking removes it| C[Appointment]
    C -->|left out at generation| B
```

Stack: Java 21, Spring Boot 4.2 (Web MVC, Data JPA), in-memory H2, Lombok, springdoc-openapi; client in Next.js 10 (Node.js 16).

The delivered project ran on Java 11, Spring Boot 2.4 and Gradle 6.7, which no longer start on a current JDK. It was upgraded (Gradle 9.9.4, `javax` → `jakarta`, Springfox → springdoc, JavaFaker → Datafaker), with the same reference test results before and after.

At startup, `CommandLineStartupRunner` creates 5 patients and 5 practitioners with working hours in February 2021, then generates their availabilities. It also runs during integration tests.

---

## 2. Code organization

Root package `com.maiia.pro`. A controller only talks to a service; a service may use several repositories. Services return entities; controllers convert them to response DTOs, so JPA entities never reach the JSON.

| Package | Content |
|---|---|
| `controller` | REST controllers, all `@CrossOrigin` for the client; `ApiExceptionHandler` turns booking errors into HTTP responses |
| `service` | Business services; `AvailabilityCalculator`, the availability computation, with no Spring or database dependency |
| `repository` | Spring Data repositories (`ListCrudRepository<X, Integer>`), queries derived from method names |
| `entity` | JPA entities (Lombok `@Data`, `@Builder`) |
| `dto` | Records exchanged with the client: `AppointmentRequest` (validated body of `POST /appointments`); one `…Response` per resource (`Appointment`, `Availability`, `TimeSlot`, `Patient`, `Practitioner`), same fields as the entity, built with `from(entity)` |
| `configuration` | `CommandLineStartupRunner` (seed data), `AvailabilityConfiguration` (builds the calculator from the configuration) |
| `exception` | `OverlappingTimeSlotsException`, `InvalidPeriodException` (generation); `SlotUnavailableException`, `PatientNotFoundException` (booking) |

Configuration (`application.properties`): in-memory H2 database `jdbc:h2:mem:maiia`, recreated on every start; `maiia.availability.duration` (`PT15M`), the duration of an availability.

---

## 3. Domain model

```mermaid
erDiagram
    PRACTITIONER ||--o{ TIME_SLOT : "works during"
    PRACTITIONER ||--o{ AVAILABILITY : "offers"
    PRACTITIONER ||--o{ APPOINTMENT : "receives"
    PATIENT ||--o{ APPOINTMENT : "books"

    TIME_SLOT {
        Integer id PK
        Integer practitionerId
        LocalDateTime startDate "required"
        LocalDateTime endDate "required"
    }
    AVAILABILITY {
        Integer id PK
        Integer practitionerId
        LocalDateTime startDate
        LocalDateTime endDate
    }
    APPOINTMENT {
        Integer id PK
        Integer practitionerId
        Integer patientId
        LocalDateTime startDate "required"
        LocalDateTime endDate "required"
    }
```

- **Availabilities are derived data**: they are recomputed from working hours and appointments, never entered.
- Associations are plain identifiers (`practitionerId`, `patientId`), not JPA relations: the database does not check them.
- Dates are `LocalDateTime` without time zone. Periods are half-open: `[startDate, endDate)`.

---

## 4. API

JSON, dates in ISO 8601 (`2021-02-08T08:00:00`). Interactive documentation: `/swagger-ui/index.html`.

| Method | Route | Description | Status |
|---|---|---|---|
| `GET` | `/practitioners` | List practitioners | Available |
| `GET` | `/patients` | List patients | Available |
| `GET` | `/availabilities?practitionerId={id}` | Stored availabilities of a practitioner (no recomputation) | Available |
| `GET` | `/appointments` | List appointments | Available |
| `GET` | `/appointments/{practitionerId}` | Appointments of a practitioner | Available |
| `POST` | `/appointments` | Book an availability (see below) | Available |
| `GET` | `/timeslots` | List working hours; `?practitionerId={id}` keeps those of one practitioner | Available |

### Booking: `POST /appointments`

Body sent by the client (the dates of the chosen availability):

```json
{ "practitionerId": 2, "patientId": 1, "startDate": "2021-02-08T08:00:00", "endDate": "2021-02-08T08:15:00" }
```

`ProAppointmentService.book` runs in one transaction:

1. the patient must exist;
2. the dates must be exactly those of a stored availability of the practitioner (same start, same end);
3. that availability is deleted, and only that one: the other availabilities are not recomputed;
4. the appointment is stored and returned.

The delete returns the number of rows removed. If it is 0, another booking took the availability after it was read, and the request is refused. With two threads booking the same availability 50 times, this check gave 0 double bookings; without it, 47 of 50 were double-booked (temporary test, not kept).

| Case | Response |
|---|---|
| Booked | `201` with the appointment (`id`, `practitionerId`, `patientId`, `startDate`, `endDate`) |
| No availability with these exact dates (shifted start or end, other practitioner, already booked) | `409`, `ProblemDetail` |
| Unknown patient | `404`, `ProblemDetail` |
| Missing field, malformed JSON or date | `400`, Spring Boot default error body |

The `409` and `404` errors follow RFC 9457 (`ProblemDetail`): `{"title": "Conflict", "status": 409, "detail": "Practitioner 1 has no availability [2021-02-08T08:00, 2021-02-08T08:15)"}`.

---

## 5. Business rules

`ProAvailabilityService.generateAvailabilities(practitionerId)` reads the practitioner's working hours and appointments, has `AvailabilityCalculator` compute the availabilities, then replaces the stored ones. Everything is computed before the first write, so a rejected generation keeps the previous availabilities.

Algorithm: time slots are sorted by start, appointments are merged into busy periods. A single cursor, which never goes back, walks through each time slot: the candidate is `[cursor, cursor + duration)`; if a busy period overlaps it, the cursor jumps to the end of that period, otherwise the availability is kept and the cursor moves to its end. It always terminates: each step keeps an availability or consumes a busy period.

The subject states no rule: its instructions point to `ProAvailabilityServiceTest`, so the reference tests are the specification. *Design choice* marks what neither the subject nor these tests fix.

| Ref. | Rule | Source |
|---|---|---|
| BR-01 | Working hours are split into consecutive availabilities of the configured duration (15 minutes by default). | Reference test `generateAvailabilities` |
| BR-02 | An availability never overlaps an appointment of the practitioner. | Reference tests with appointments (an appointment ending at 11:15 leaves 11:15 free) |
| BR-03 | When an appointment interrupts the split, it resumes at the end of the appointment, not at the next quarter hour. | Reference tests `generateOptimalAvailabilities…` |
| BR-04 | An availability starts inside its working hours and always lasts the full duration, so the last one may end after them (up to 14 min). The next working hours start no earlier than the end of that availability. | The reference tests require a start at 11:50 and never read the end. *Design choice:* 11:50–12:05 rather than 11:50–12:00 |
| BR-05 | Generating again creates no duplicates: previous availabilities are deleted (one statement) and recomputed, in one transaction. | Reference test `checkAvailabilitiesAreNotDuplicated`. *Design choice:* delete then recompute |
| BR-06 | Overlapping working hours of a practitioner are rejected (`OverlappingTimeSlotsException`). Adjacent ones are accepted. | *Design choice* |
| BR-07 | Working hours or an appointment that do not end after they start are rejected (`InvalidPeriodException`). | *Design choice*: inconsistent data is reported rather than ignored |

Examples, for working hours from 11:00 to 12:00 (from the reference tests):

| Appointments | Availabilities | Rules |
|---|---|---|
| none | 11:00, 11:15, 11:30, 11:45 | BR-01 |
| 11:30–11:45 | 11:00, 11:15, 11:45 | BR-02 |
| 11:15–11:35 | 11:00, 11:35, 11:50 | BR-03, BR-04 |

---

## 6. Tests

`./gradlew test`. Each test creates its own practitioner, so tests stay independent despite the shared database.

| Class | Type | Scope |
|---|---|---|
| `service/ProAvailabilityServiceTest` | Integration (H2) | **Reference specification, never modified** |
| `service/AvailabilityCalculatorTest` | Unit (no Spring) | Computation rules and edge cases: several, overlapping or adjacent working hours, overflow, overlapping or consecutive appointments, invalid periods, duration |
| `service/ProAvailabilityServiceAdditionalTest` | Integration (H2) | What depends on the database: storage, regeneration, rejected generation keeps the previous availabilities, other practitioners, invalid appointment rejected end to end |
| `service/ProAvailabilityDurationConfigurationTest` | Integration (own H2 database) | The duration comes from the configuration |
| `repository/RequiredDatesTest` | Integration (H2) | Working hours and appointments without dates cannot be stored |
| `controller/ProAppointmentControllerTest` | HTTP (MockMvc, H2) | Booking: 201 and only the booked availability removed, 409 cases, 404 unknown patient, 400 missing field, JSON of the `GET /appointments` endpoints |
| `controller/ProTimeSlotControllerTest` | HTTP (MockMvc, H2) | `GET /timeslots`, with and without `practitionerId` |
| `controller/ProAvailabilityControllerTest` | HTTP (MockMvc, H2) | JSON of `GET /availabilities` |
| `controller/ProReferenceDataControllerTest` | HTTP (MockMvc, H2) | JSON of `GET /patients` and `GET /practitioners` |
| `service/ProReferenceDataServiceTest` | Integration (H2) | Lookup of practitioners and patients |
| `ProApplicationTests` | Integration | Spring context startup |

---

## 7. Known limitations

| Limitation | Impact |
|---|---|
| The client never loads existing appointments | Only appointments created during the session are shown |
| The last availability may end after its working hours (BR-04) | A booking may run into a break, by up to 14 min |
| Client: the availability buttons have no `type="button"` (`AvailabilityField.tsx`) | Clicking an availability submits the form |
| Client: `create` does not check the HTTP status (`store/generator.ts`) | A 409 or 404 body is added to the appointment list as if it were an appointment |
| Client: availabilities are not reloaded after a booking | The booked availability stays on screen until the practitioner is selected again |
| No integrity constraint between entities | Data written outside the API may reference a missing practitioner or patient; booking checks the patient, and an unknown practitioner has no availability (409) |
| Only the booking errors `409` and `404` are `ProblemDetail`s | Other errors (`400`, `415`, ...) use the Spring Boot default error body, which has another shape |
| Generation is not exposed over HTTP: it only runs at startup | Seed data rejected by BR-06 or BR-07 stops the application at startup (`Application run failed`) |
| Field injection, except in `ProAvailabilityService` and `ProAppointmentService` | Harder to unit test |
| `NotImplementedException` is unused | Dead code |
| `HELP.md` generated by Spring Initializr, mentions MongoDB | Misleading |
| Overlapping working hours are only detected at generation | Generation fails for that practitioner |
| Two simultaneous generations for one practitioner can store availabilities twice (measured) | No case today: generation only runs at startup |
| All working hours and appointments of a practitioner are loaded | Cost grows with history; a real gain needs a date window, which generation does not take |
| `AvailabilityCalculator` relies on the `NOT NULL` dates instead of checking them | Called directly with a missing date, it fails with `NullPointerException` |
