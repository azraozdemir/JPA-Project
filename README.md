# GymFlow – Fitnessstudio-Verwaltung

GymFlow ist eine Webanwendung zur Verwaltung eines Fitnessstudios. Mitglieder schließen Verträge zu einem Tarif ab, zahlen Beiträge und buchen Kurstermine. Trainer leiten Kurse in den Räumen des Studios. Das Projekt entsteht im Rahmen der DBI-Aufgabe **JPA.05 – JPA Project**.

> **Projektstatus:** Planungsphase. Das Datenmodell und die Architektur stehen fest, Code gibt es im Repository noch nicht. Mit *(geplant)* markierte Abschnitte beschreiben den Zielzustand. Die offenen Aufgaben stehen in den GitHub-Issues.

---

## Inhalt

1. [Funktionen](#funktionen)
2. [Datenmodell](#datenmodell)
3. [Verwendete JPA-Features](#verwendete-jpa-features)
4. [Architektur](#architektur)
5. [REST-API](#rest-api-geplant)
6. [Frontend](#frontend-geplant)
7. [Tech Stack](#tech-stack)
8. [Projekt starten](#projekt-starten)
9. [Tests](#tests)
10. [Anforderungen der Aufgabenstellung](#anforderungen-der-aufgabenstellung)
11. [Team](#team)

---

## Funktionen

| Use Case | Beschreibung |
|---|---|
| Mitglied registrieren | Mitglied anlegen und gleich einen Vertrag zu einem Tarif abschließen |
| Kursplan ansehen | Alle Kurstermine einer Woche mit freien Plätzen anzeigen |
| Kurs buchen / stornieren | Mitglied meldet sich zu einem Kurstermin an, die Kapazität wird geprüft |
| Vertrag verwalten | Tarif wechseln oder Vertrag kündigen (Update-Use-Case) |
| Zahlungen erfassen | Zahlungen zu einem Vertrag hinzufügen und ansehen |
| Kurstermin planen | Trainer und freien Raum für einen Termin wählen |
| Statistiken | Kursauslastung, Umsatz pro Tarif, Mitglieder mit offenen Zahlungen |

---

## Datenmodell

Das Modell umfasst **10 Entities**:

| Entity | Beschreibung | Wichtige Beziehungen |
|---|---|---|
| `Person` | Abstrakte Basisklasse für Mitglieder und Trainer | Oberklasse von `Member` und `Trainer` |
| `Member` | Mitglied des Studios | 1:n `Contract`, 1:n `Enrollment` |
| `Trainer` | Leitet Kurstermine | 1:n `CourseSession` |
| `MembershipPlan` | Tarif, z. B. Basic oder Premium | 1:n `Contract` |
| `Contract` | Vertrag zwischen Mitglied und Tarif | n:1 `Member`, n:1 `MembershipPlan`, 1:n `Payment` |
| `Payment` | Zahlung zu einem Vertrag | n:1 `Contract` |
| `Course` | Kursart, z. B. Yoga oder Spinning | 1:n `CourseSession` |
| `CourseSession` | Konkreter Kurstermin mit Trainer und Raum | n:1 `Course`, n:1 `Trainer`, n:1 `Room`, 1:n `Enrollment` |
| `Room` | Raum im Studio mit Kapazität | 1:n `CourseSession` |
| `Enrollment` | Anmeldung eines Mitglieds zu einem Kurstermin | n:1 `Member`, n:1 `CourseSession` |

```mermaid
erDiagram
    PERSON ||--o| MEMBER : "ist ein"
    PERSON ||--o| TRAINER : "ist ein"
    MEMBER ||--o{ CONTRACT : "schließt ab"
    MEMBERSHIP_PLAN ||--o{ CONTRACT : "gehört zu"
    CONTRACT ||--o{ PAYMENT : "hat"
    COURSE ||--o{ COURSE_SESSION : "findet statt als"
    TRAINER ||--o{ COURSE_SESSION : "leitet"
    ROOM ||--o{ COURSE_SESSION : "findet statt in"
    MEMBER ||--o{ ENROLLMENT : "meldet sich an"
    COURSE_SESSION ||--o{ ENROLLMENT : "hat"
```

---

## Verwendete JPA-Features

| Anforderung | Umsetzung in GymFlow |
|---|---|
| **Vererbung** | `Person` → `Member` / `Trainer` (`@Inheritance`; die Strategie wird bei der Umsetzung festgelegt) |
| **Master/Detail** | `Contract` → `Payment` (`@OneToMany` mit `cascade` und `orphanRemoval`) |
| **Composite Key** | `Enrollment` mit `(member_id, session_id)` über `@EmbeddedId` und `@MapsId` |
| **Komplexe Queries** | mindestens drei, z. B.: |
| | – Kursauslastung mit `GROUP BY` / `HAVING` |
| | – Mitglieder ohne Zahlung im aktuellen Monat mit `LEFT JOIN` |
| | – Umsatz pro Tarif mit Aggregatfunktionen (JPQL) |
| **Update-Use-Case** | Tarifwechsel oder Kündigung: Der `Contract` wird geladen und geändert, Hibernate schreibt die Änderung per Dirty Checking |

Für die Präsentation sammeln wir außerdem, wie wir JPQL in typsicheren `TypedQuery`-Abfragen einsetzen und auf welche JPA-Probleme wir gestoßen sind, etwa `LazyInitializationException`, N+1-Abfragen oder Endlosschleifen bei der JSON-Serialisierung bidirektionaler Beziehungen.

---

## Architektur

Das Backend ist in Schichten aufgebaut und verwendet das **Repository Pattern**:

```
resource   → REST-Endpoints (JAX-RS)
service    → Geschäftslogik und Transaktionen
repository → Datenbankzugriff (Queries)
entity     → JPA-Entities
dto        → Datenobjekte für die REST-API
```

Ablauf einer Anfrage: `Resource → Service → Repository → EntityManager → PostgreSQL`

Die Resources geben DTOs zurück, keine Entities. So bleiben die Entities von der API getrennt und es gibt keine Probleme mit Lazy Loading oder zyklischen Referenzen.

Geplante Ordnerstruktur:

```
JPA-Project/
├── backend/    Quarkus-Anwendung
└── frontend/   Angular-Client
```

---

## REST-API *(geplant)*

| Ressource | Endpoints |
|---|---|
| Mitglieder | `GET/POST /api/members`, `GET/PUT/DELETE /api/members/{id}` |
| Trainer | `GET/POST /api/trainers`, `GET/PUT/DELETE /api/trainers/{id}` |
| Tarife | `GET/POST /api/plans`, `PUT/DELETE /api/plans/{id}` |
| Verträge | `POST /api/contracts`, `GET /api/contracts/{id}`, `PUT /api/contracts/{id}/plan`, `PUT /api/contracts/{id}/cancel` |
| Zahlungen | `GET/POST /api/contracts/{id}/payments` |
| Kurse & Termine | `GET/POST /api/courses`, `GET/POST /api/sessions`, `GET /api/sessions?from=&to=` |
| Räume | `GET /api/rooms`, `GET /api/rooms/available?start=&end=` |
| Anmeldungen | `POST /api/sessions/{id}/enrollments`, `DELETE /api/sessions/{id}/enrollments/{memberId}` |
| Statistiken | `GET /api/stats/course-utilization`, `GET /api/stats/revenue-per-plan`, `GET /api/stats/open-payments` |

Wenn das Backend läuft, ist die API-Dokumentation unter `http://localhost:8080/q/swagger-ui` erreichbar.

---

## Frontend *(geplant)*

Der Angular-Client deckt **Use Cases** ab, nicht nur CRUD:

- **Kursplan:** Wochenansicht aller Termine mit freien Plätzen, Buchung direkt aus der Ansicht
- **Registrierung:** Formular für Mitgliedsdaten, Tarifauswahl und erste Zahlung. Der Server legt daraus `Member`, `Contract` und `Payment` an.
- **Mein Vertrag:** Tarif wechseln, kündigen, Zahlungen ansehen
- **Kurstermin planen:** Trainer und freien Raum für einen Zeitraum wählen
- **Dashboard:** Statistiken aus den komplexen Queries

---

## Tech Stack

**Backend:** Java, Quarkus, Hibernate ORM (JPA), PostgreSQL
**Frontend:** Angular
**Tests:** JUnit 5, Mockito, REST Assured

---

## Projekt starten

### Voraussetzungen

- Java 25 (oder die Version aus der `pom.xml`)
- Docker für die lokale PostgreSQL-Instanz
- Node.js und npm (für das Frontend)

PostgreSQL lässt sich lokal mit diesem Docker-Befehl starten:

```bash
docker run -d --name postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 postgres:18
```

### Backend (Zielzustand – Ordner `backend/` existiert noch nicht)

Die folgenden Befehle funktionieren, sobald das Backend angelegt wurde:

```bash
cd backend
./mvnw quarkus:dev
```

- API: `http://localhost:8080`
- Dev UI: `http://localhost:8080/q/dev`
- Beim Start werden Testdaten aus `import.sql` geladen.

### Frontend (Zielzustand – Ordner `frontend/` existiert noch nicht)

Die folgenden Befehle funktionieren, sobald der Angular-Client angelegt wurde:

```bash
cd frontend
npm install
npm start
```

Das Frontend läuft dann unter `http://localhost:4200`.

---

## Tests *(Zielzustand – Backend-Ordner noch nicht vorhanden)*

Sobald das Backend angelegt wurde, laufen die Tests so:

```bash
cd backend
./mvnw test
```

- **Unit-Tests** für die Services (Repositories werden gemockt)
- **Integrationstests** für die Resources mit `@QuarkusTest` und REST Assured

---

## Team

- David
- Azra
- Lena
- Sulejman
- Hamlet
