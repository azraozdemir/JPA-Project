# GymFlow – Fitnessstudio-Verwaltung

GymFlow ist eine Webanwendung zur Verwaltung eines Fitnessstudios. Mitglieder schließen Verträge zu einem Tarif ab, zahlen Beiträge und buchen Kurstermine. Trainer leiten Kurse in den Räumen des Studios. Das Projekt entsteht im Rahmen der DBI-Aufgabe **JPA.05 – JPA Project**.

> **Projektstatus:** Planungsphase. Das Datenmodell und die Architektur stehen fest, Code gibt es im Repository noch nicht. Die Abschnitte zu REST-API, Frontend, Start und Tests beschreiben den Zielzustand. Die Aufgaben stehen in den GitHub-Issues #1–#35.

---

## Inhalt

1. [Funktionen](#funktionen)
2. [Fachliche Regeln](#fachliche-regeln)
3. [Datenmodell](#datenmodell)
4. [Verwendete JPA-Features](#verwendete-jpa-features)
5. [Architektur](#architektur)
6. [REST-API](#rest-api)
7. [Frontend](#frontend)
8. [Tech Stack](#tech-stack)
9. [Projekt starten](#projekt-starten)
10. [Tests](#tests)
11. [Team](#team)

---

## Funktionen

| Use Case | Beschreibung |
|---|---|
| Mitglied registrieren | Mitglied anlegen, Vertrag zu einem Tarif abschließen und die erste Zahlung erfassen – in einer Transaktion |
| Mitglieder und Trainer verwalten | Anlegen, ändern, löschen; historisch verwendete Datensätze werden deaktiviert statt gelöscht |
| Kursplan ansehen | Alle Kurstermine einer Woche mit freien Plätzen anzeigen |
| Kurs buchen / stornieren | Mitglied meldet sich zu einem Kurstermin an; geprüft werden freie Plätze, Doppelbuchung, aktives Mitglied und aktiver Vertrag |
| Vertrag verwalten | Tarif wechseln (gilt ab dem nächsten Monat) oder Vertrag kündigen (Update-Use-Case) |
| Zahlungen erfassen / stornieren | Zahlungen einem Abrechnungsmonat zuordnen, Teilzahlungen erfassen, Zahlungen stornieren |
| Kurstermin planen | Kurs, Trainer und freien Raum für einen Zeitraum wählen; Überschneidungen werden abgelehnt |
| Statistiken | Kursauslastung pro Kurstermin, Umsatz pro Tarif, offene und überfällige Forderungen |

---

## Fachliche Regeln

### Tarife und Verträge

- Ein Vertrag ist an einem Tag **aktiv**, wenn der Vertragsbeginn erreicht und das Vertragsende nicht überschritten (oder nicht gesetzt) ist. Auch ein gekündigter Vertrag (Status `CANCELLED`) ist bis zu seinem Enddatum aktiv; der Status zeigt nur, dass die Kündigung erfasst ist. Ein Vertrag ist in einem Monat aktiv, wenn er an mindestens einem Tag des Monats aktiv ist.
- Ein **Tarif ist unveränderlich, sobald er verwendet wird** (von einem Vertrag oder einer Zahlung). Preisänderungen erfolgen über einen **neuen Tarif**.
- Welcher Tarif in welchem Monat gilt, steht im Vertrag als **Tarifzeitraum** (`PlanPeriod`, ganze Monate, `validTo` einschließlich des letzten gültigen Monats, leer = unbefristet).
- Ein **Tarifwechsel gilt ab dem nächsten Abrechnungsmonat**. Der laufende und frühere Monate ändern sich nie rückwirkend. Ein zweiter Wechsel im selben Monat ersetzt den geplanten Wechsel, außer für den betroffenen Monat liegt bereits eine Zahlung vor (dann 409).
- Bei **Vertragsbeginn oder Vertragsende mitten im Monat** ist der **volle Monatsbeitrag** fällig.
- Eine **Kündigung** setzt das Vertragsende. Liegen nicht stornierte Zahlungen für Monate nach dem Vertragsende vor, wird die Kündigung abgelehnt (409); diese Zahlungen müssen zuerst storniert werden.

### Zahlungen

- Jede Zahlung gehört zu genau einem **Abrechnungsmonat** (`billingMonth`) innerhalb der Vertragslaufzeit.
- Jede Zahlung speichert den **Tarif ihres Abrechnungsmonats** – nicht den Tarif zum Zahlungsdatum. Beispiel: Mai Basic (30 €), ab Juni Premium (50 €); die im Juni bezahlte Mai-Rate gehört zu Basic.
- **Teilzahlungen** sind erlaubt und reduzieren nur die Forderung ihres Abrechnungsmonats. Eine Zahlung über der offenen Forderung des Monats wird abgelehnt (409).
- Zahlungen werden **niemals physisch gelöscht**, sondern **storniert**. Stornierte Zahlungen bleiben sichtbar, zählen aber weder zum Umsatz noch zur Begleichung einer Forderung.
- **Geschuldet** ist pro Abrechnungsmonat der Monatsbeitrag des in diesem Monat gültigen Tarifs. Ist nach Ablauf des Monats noch ein Rest offen, gilt er als **überfällig**.
- Der **Umsatz** wird nach dem tatsächlichen **Zahlungsdatum** ausgewertet und dem in der Zahlung gespeicherten Tarif zugeordnet.

### Löschen und Deaktivieren

Historische Daten bleiben immer erhalten.

| Datensatz | Keine Abhängigkeiten | Nur historische Abhängigkeiten | Aktive Abhängigkeiten |
|---|---|---|---|
| Mitglied | löschen | deaktivieren (gekündigte Verträge, vergangene Anmeldungen) | 409 (aktiver Vertrag, Anmeldung zu zukünftigem Termin) |
| Trainer | löschen | deaktivieren (vergangene Kurstermine) | 409 (zukünftige Kurstermine) |
| Tarif | löschen | deaktivieren (nur gekündigte Verträge bzw. historische Zahlungen) | 409 (aktiver Vertrag) |

Deaktivierte Datensätze erscheinen nicht mehr in Listen, sind über ihre ID aber abrufbar und können nicht neu verwendet werden (keine neuen Verträge, Buchungen oder Kurstermine). Ein verwendeter Tarif kann nicht mehr geändert werden (409). Verträge werden nicht gelöscht, sondern gekündigt.

### Kurse und Buchungen

- `CourseSession.maxParticipants` ist die Kapazität des Termins: **größer als 0** und nicht größer als `Room.capacity`. Freie Plätze, Buchungsprüfung und Auslastung beziehen sich auf `maxParticipants`.
- Die **Auslastung in Prozent** wird mit Dezimaldivision berechnet (`BigDecimal`, Anmeldungen × 100 / `maxParticipants`, erst am Ende auf eine Nachkommastelle gerundet, `HALF_UP`), z. B. 1 von 3 → 33,3 %, 2 von 3 → 66,7 %. Keine Ganzzahldivision.
- Ein Termin darf sich weder im selben Raum noch beim selben Trainer mit einem anderen Termin überschneiden.
- **Doppelbuchungen** werden zweistufig verhindert: Prüfung im Buchungs-Service (409) und zusätzlich der Primärschlüssel `(member_id, session_id)` in der Datenbank (Verletzung ebenfalls 409).

---

## Datenmodell

Das Modell umfasst **10 Entities**:

| Entity | Beschreibung | Wichtige Attribute | Wichtige Beziehungen |
|---|---|---|---|
| `Person` | Abstrakte Basisklasse für Mitglieder und Trainer | firstName, lastName, email (eindeutig), birthDate, active | Oberklasse von `Member` und `Trainer` |
| `Member` | Mitglied des Studios | memberNumber, joinDate | 1:n `Contract`, 1:n `Enrollment` |
| `Trainer` | Leitet Kurstermine | specialization | 1:n `CourseSession` |
| `MembershipPlan` | Tarif, z. B. Basic oder Premium | name, monthlyPrice, description, active | 1:n `Contract`, 1:n `Payment` |
| `Contract` | Vertrag zwischen Mitglied und Tarif | startDate, endDate, status (ACTIVE / CANCELLED), Tarifzeiträume | n:1 `Member`, n:1 `MembershipPlan` (zuletzt gewählt), 1:n `Payment` |
| `Payment` | Zahlung zu einem Vertrag | amount, paymentDate, billingMonth, method, status (BOOKED / CANCELLED), cancelledAt | n:1 `Contract`, n:1 `MembershipPlan` (Tarif des Abrechnungsmonats) |
| `Course` | Kursart, z. B. Yoga oder Spinning | name, description, durationMinutes | 1:n `CourseSession` |
| `CourseSession` | Konkreter Kurstermin mit Trainer und Raum | startTime, endTime, maxParticipants | n:1 `Course`, n:1 `Trainer`, n:1 `Room`, 1:n `Enrollment` |
| `Room` | Raum im Studio mit Kapazität | name, capacity | 1:n `CourseSession` |
| `Enrollment` | Anmeldung eines Mitglieds zu einem Kurstermin | enrolledAt | n:1 `Member`, n:1 `CourseSession` |

Eingebettete Typen (keine Entities):

- `EnrollmentId` (`@Embeddable`): zusammengesetzter Schlüssel `(memberId, sessionId)` von `Enrollment`
- `PlanPeriod` (`@Embeddable`, als `@ElementCollection` in `Contract` mit `@CollectionTable(name = "contract_plan_period")`): Tarif, `validFrom`, `validTo` als `YearMonth`

```mermaid
erDiagram
    PERSON ||--o| MEMBER : "ist ein"
    PERSON ||--o| TRAINER : "ist ein"
    MEMBER ||--o{ CONTRACT : "schließt ab"
    MEMBERSHIP_PLAN ||--o{ CONTRACT : "zuletzt gewählt"
    CONTRACT ||--|{ CONTRACT_PLAN_PERIOD : "Tarifzeiträume"
    MEMBERSHIP_PLAN ||--o{ CONTRACT_PLAN_PERIOD : "gilt in"
    CONTRACT ||--o{ PAYMENT : "hat"
    MEMBERSHIP_PLAN ||--o{ PAYMENT : "Tarif des Abrechnungsmonats"
    COURSE ||--o{ COURSE_SESSION : "findet statt als"
    TRAINER ||--o{ COURSE_SESSION : "leitet"
    ROOM ||--o{ COURSE_SESSION : "findet statt in"
    MEMBER ||--o{ ENROLLMENT : "meldet sich an"
    COURSE_SESSION ||--o{ ENROLLMENT : "hat"
```

`CONTRACT_PLAN_PERIOD` ist die Tabelle der `@ElementCollection`, keine eigene Entity.

**Namen in der Datenbank:** Verwendet wird `org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy`. Java-Namen in CamelCase werden dadurch zu Tabellen- und Spaltennamen in snake_case, z. B. `CourseSession` → `course_session`, `maxParticipants` → `max_participants`, `MembershipPlan` → `membership_plan`, Beziehung `contract` → `contract_id`. Tabellen: `person` (bei `JOINED` zusätzlich `member` und `trainer`), `membership_plan`, `contract`, `contract_plan_period`, `payment`, `course`, `course_session`, `room`, `enrollment`. Entities setzen keine eigenen `@Table`-/`@Column`-Namen; einzige Ausnahme ist `@CollectionTable` für die Tarifzeiträume. `import.sql` verwendet dieselben Tabellennamen mit dem Schema-Präfix `gymflow.` (bei reservierten Namen zusätzlich mit doppelten Anführungszeichen).

---

## Verwendete JPA-Features

| Anforderung | Umsetzung in GymFlow |
|---|---|
| **Vererbung** | `Person` → `Member` / `Trainer` mit `@Inheritance`. Strategie `JOINED` oder `SINGLE_TABLE` (Festlegung in #6). `TABLE_PER_CLASS` ist ausgeschlossen, weil die E-Mail über Mitglieder und Trainer hinweg eindeutig sein muss. |
| **Master/Detail** | `Contract` → `Payment` mit `@OneToMany(mappedBy = "contract", cascade = CascadeType.PERSIST)` und Hilfsmethode `addPayment()`. Bewusst **ohne `orphanRemoval` und ohne `CascadeType.REMOVE`**, damit historische Zahlungen nie durch Entfernen oder Löschen verschwinden – Zahlungen werden nur storniert. |
| **Composite Key** | `Enrollment` mit `(member_id, session_id)` über `@EmbeddedId` und `@MapsId`; der Primärschlüssel verhindert Doppelbuchungen in der Datenbank |
| **Komplexe Queries** | alle in JPQL als `TypedQuery` mit DTO-Projektion (`SELECT new ...`): |
| | – Kursauslastung pro Kurstermin mit `LEFT JOIN`, `GROUP BY` / `HAVING` |
| | – Offene und überfällige Forderungen pro Abrechnungsmonat mit `LEFT JOIN`, `SUM` und `HAVING` |
| | – Umsatz pro Tarif mit Aggregatfunktionen (`SUM`, `COUNT(DISTINCT)`) und optionalem Zeitraumfilter |
| | – Freie Räume in einem Zeitraum mit `NOT EXISTS`-Subquery |
| **Update-Use-Case** | Tarifwechsel oder Kündigung: Der `Contract` wird geladen und geändert (inkl. Tarifzeiträume), Hibernate schreibt die Änderung per Dirty Checking – ohne `merge()` |

Weitere eingesetzte Techniken:

- `@ElementCollection` mit `@Embeddable` für die Tarifzeiträume
- JPA-`AttributeConverter` für `YearMonth` (`billingMonth`, `validFrom`, `validTo`), gespeichert als `DATE` mit dem Monatsersten (in `at.htl.util`)
- `@ManyToOne(fetch = LAZY)` und `JOIN FETCH` gegen N+1-Abfragen
- Anmeldezahlen werden gezielt in der Repository-Abfrage bzw. DTO-Projektion ermittelt, nicht durch Laden von Collections
- IDs mit `@GeneratedValue(strategy = GenerationType.IDENTITY)`
- Physical Naming Strategy für snake_case-Namen (siehe [Datenmodell](#datenmodell))

**Regeln für Abfragen:** JPQL über den `EntityManager` als `TypedQuery` (`em.createQuery(jpql, Typ.class)`). Keine Criteria API, keine `@NamedQuery`, kein Panache. Native SQL nur, wenn JPQL einen konkreten Fall nicht abdecken kann, mit kurzer Begründung im Code oder Issue.

Für die Präsentation sammeln wir außerdem, wie wir JPQL in typsicheren `TypedQuery`-Abfragen einsetzen und auf welche JPA-Probleme wir gestoßen sind, etwa `LazyInitializationException`, N+1-Abfragen oder Endlosschleifen bei der JSON-Serialisierung bidirektionaler Beziehungen (die wir durch DTOs vermeiden).

---

## Architektur

Das Backend ist in Schichten aufgebaut, verwendet das **Repository Pattern** und ist nach fachlichen Bereichen (**Workloads**) gegliedert.

**Package-Struktur:**

```
at.htl.api                   → übergreifende REST-Konfiguration (z. B. JAX-RS-Application mit dem Präfix /api, OpenAPI-Angaben)
at.htl.error                 → NotFoundException, BusinessException, ExceptionMapper und Fehler-DTO
at.htl.model.<workload>      → JPA-Entities, eingebettete Typen und Enums eines Workloads
at.htl.workloads.<workload>  → Resource (REST-Endpoints), Service, Repository (JPQL über EntityManager) und DTOs eines Workloads
at.htl.util                  → übergreifende Hilfsklassen, z. B. der AttributeConverter für YearMonth
```

Weitere Top-Level-Packages gibt es nicht. Die Workloads:

| Workload | `at.htl.model.<workload>` | `at.htl.workloads.<workload>` |
|---|---|---|
| `member` | `Person`, `Member`, `Trainer` | Mitglieder und Trainer |
| `contract` | `MembershipPlan`, `Contract`, `PlanPeriod`, `Payment` und Status-Enums | Tarife, Verträge, Zahlungen |
| `course` | `Room`, `Course`, `CourseSession` | Kurse, Kurstermine, Räume (inkl. freie Räume) |
| `enrollment` | `Enrollment`, `EnrollmentId` | Buchen und Stornieren |
| `registration` | – | Registrierung |
| `stats` | – | Statistiken (Kursauslastung, offene Forderungen, Umsatz pro Tarif) |

Ablauf einer Anfrage: `Resource → Service → Repository → EntityManager → PostgreSQL`

- Die Resources geben DTOs zurück, keine Entities. So bleiben die Entities von der API getrennt und es gibt keine Probleme mit Lazy Loading oder zyklischen Referenzen.
- Services erhalten ihre Abhängigkeiten per **Konstruktor-Injection**, damit sie in Unit-Tests ohne Quarkus mit Mockito getestet werden können.

**Fehlerbehandlung:** Alle Fehler werden als JSON `{ "status": <Code>, "message": "<Text>" }` geliefert.

| Status | Bedeutung |
|---|---|
| 400 | Formal ungültige Eingabe (Bean Validation, ungültige Query-Parameter) |
| 404 | Ressource existiert nicht (`NotFoundException`) |
| 409 | Verstoß gegen eine Geschäftsregel oder einen Datenbank-Constraint (`BusinessException`) |

Geplante Ordnerstruktur:

```
JPA-Project/
├── backend/    Quarkus-Anwendung
└── frontend/   Angular-Client
```

---

## REST-API

*Zielzustand.* Alle Endpoints beginnen mit `/api/`.

| Ressource | Endpoints |
|---|---|
| Mitglieder | `GET/POST /api/members`, `GET/PUT/DELETE /api/members/{id}`, `GET /api/members/{id}/enrollments` |
| Trainer | `GET/POST /api/trainers`, `GET/PUT/DELETE /api/trainers/{id}` |
| Registrierung | `POST /api/registrations` |
| Tarife | `GET/POST /api/plans`, `GET/PUT/DELETE /api/plans/{id}` |
| Verträge | `POST /api/contracts`, `GET /api/contracts/{id}`, `PUT /api/contracts/{id}/plan`, `PUT /api/contracts/{id}/cancel` |
| Zahlungen | `GET/POST /api/contracts/{id}/payments`, `PUT /api/contracts/{id}/payments/{paymentId}/cancel` (kein `DELETE`) |
| Kurse | `GET/POST /api/courses` |
| Kurstermine | `GET/POST /api/sessions`, `GET /api/sessions?from=&to=` |
| Räume | `GET /api/rooms`, `GET /api/rooms/available?start=&end=&minCapacity=` |
| Anmeldungen | `POST /api/sessions/{id}/enrollments`, `DELETE /api/sessions/{id}/enrollments/{memberId}` |
| Statistiken | `GET /api/stats/course-utilization?min=`, `GET /api/stats/open-payments?year=&month=`, `GET /api/stats/revenue-per-plan?from=&to=` |

Listen (`GET /api/members`, `/api/trainers`, `/api/plans`) enthalten nur aktive Datensätze. `DELETE` auf Mitglieder, Trainer und Tarife löscht oder deaktiviert nach den [fachlichen Regeln](#löschen-und-deaktivieren). Ohne `year`/`month` wertet `open-payments` den aktuellen Monat aus. `GET /api/members/{id}` enthält eine Übersicht der Verträge des Mitglieds (ID, Status, Laufzeit, aktueller Tarif); darüber wählt das Frontend den Vertrag aus. `POST /api/contracts/{id}/payments` antwortet mit 201 und der gespeicherten Zahlung. `GET /api/rooms/available` verlangt `start` und `end` mit `start` vor `end` und ein nicht negatives `minCapacity`; sonst 400.

Wenn das Backend läuft, ist die API-Dokumentation unter `http://localhost:8080/q/swagger-ui` erreichbar.

---

## Frontend

*Zielzustand.* Der Angular-Client deckt **Use Cases** ab, nicht nur CRUD:

- **Kursplan:** Wochenansicht aller Termine mit freien Plätzen, Buchen und Stornieren direkt aus der Ansicht
- **Registrierung:** Formular in Schritten für Mitgliedsdaten, Tarifauswahl und erste Zahlung. Der Server legt daraus `Member`, `Contract` und `Payment` an.
- **Mein Vertrag:** Tarif wechseln (ab nächstem Monat), kündigen, Zahlungen ansehen, erfassen und stornieren. Da es keinen Login gibt, wählt man für die Demo zuerst ein Mitglied (`GET /api/members`), dann einen seiner Verträge aus der Vertragsübersicht (`GET /api/members/{id}`); die Seite lädt den Vertrag mit `GET /api/contracts/{id}`. Mitglieds- und Vertrags-ID stehen in der URL, damit die Seite neu geladen werden kann.
- **Kurstermin planen:** Kurs, Trainer und freien Raum für einen Zeitraum wählen
- **Statistiken (Dashboard):** Ergebnisse der komplexen Queries mit Filtern

Technische Vorgaben:

- **Angular 22**, durchgehend **Signal-basiert** (Komponentenzustand mit `signal` und `computed`)
- `HttpClient` wird über **`provideHttpClient()`** in der Anwendungskonfiguration bereitgestellt; das ist auch die Voraussetzung für `httpResource`
- **Lesezugriffe** mit `httpResource`, **Schreibzugriffe** (POST, PUT, DELETE) mit `HttpClient`
- **Formulare** mit Signal Forms
- Die **API-Basis-URL** (`http://localhost:8080/api`) wird zentral an einer Stelle definiert; alle Zugriffe verwenden sie
- Fehlermeldungen des Servers (JSON-Format oben) werden zentral verständlich angezeigt

---

## Tech Stack

**Backend:** Java 25, Quarkus-Plattform **3.35.4** (`io.quarkus.platform:quarkus-bom`, wie in den Starter-Projekten des Unterrichts) mit Hibernate ORM 7.3.4, PostgreSQL 18

Maven-Abhängigkeiten (Versionen verwaltet über die Quarkus-BOM 3.35.4):

| Zweck | `groupId:artifactId` |
|---|---|
| REST-Endpoints (Quarkus REST) | `io.quarkus:quarkus-rest` |
| JSON-Serialisierung für REST (Jackson) | `io.quarkus:quarkus-rest-jackson` |
| CDI | `io.quarkus:quarkus-arc` |
| JPA / Hibernate ORM | `io.quarkus:quarkus-hibernate-orm` |
| PostgreSQL-Treiber | `io.quarkus:quarkus-jdbc-postgresql` |
| Bean Validation | `io.quarkus:quarkus-hibernate-validator` |
| OpenAPI und Swagger UI | `io.quarkus:quarkus-smallrye-openapi` |
| Tests (Scope `test`) | `io.quarkus:quarkus-junit`, `io.rest-assured:rest-assured`, `org.mockito:mockito-junit-jupiter` |

**Frontend:** Angular 22 (Signals, `httpResource`, `HttpClient`, Signal Forms)
**Tests:** `quarkus-junit`, `mockito-junit-jupiter`, REST Assured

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

Diese Datenbank ist **lokal und entbehrlich**: Beim Start und bei jedem Testlauf werden die Tabellen neu angelegt und die Daten aus `import.sql` geladen.

Alle Tabellen liegen im PostgreSQL-Schema **`gymflow`**. Die Anwendungskonfiguration verwendet `gymflow` als Standardschema:

Verbindliche Konfiguration (`application.properties`, Eigenschaftsnamen für Quarkus 3.35.4):

```properties
quarkus.datasource.db-kind=postgresql
quarkus.datasource.username=postgres
quarkus.datasource.password=postgres
quarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/postgres
quarkus.datasource.jdbc.max-size=16
quarkus.datasource.devservices.enabled=false
quarkus.hibernate-orm.log.sql=true
quarkus.hibernate-orm.database.default-schema=gymflow
quarkus.hibernate-orm.schema-management.strategy=drop-and-create
quarkus.hibernate-orm.schema-management.create-schemas=true
quarkus.hibernate-orm.physical-naming-strategy=org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy
quarkus.http.cors.enabled=true
quarkus.http.cors.origins=*
```

`quarkus.hibernate-orm.database.default-schema` legt `gymflow` als Standardschema für Hibernate fest; `create-schemas=true` legt es bei Bedarf an. In `import.sql` werden Tabellen und Sequenzen trotzdem ausdrücklich schema-qualifiziert angesprochen, z. B. `gymflow.course_session` und `pg_get_serial_sequence('gymflow.contract', 'id')`. So hängt das Seed-Skript nicht vom JDBC-`search_path` ab.

**Seed-Daten (`import.sql`):** Die Seed-Daten stehen ausschließlich in `backend/src/main/resources/import.sql`; eine `data.sql` gibt es nicht. In Quarkus 3.35.4 hat `quarkus.hibernate-orm.sql-load-script` den Standardwert „`import.sql` in dev and test modes; `no-file` otherwise“. Die Datei wird also in den Profilen `dev` und `test` ohne weitere Einstellung geladen, in `prod` nicht. Hibernate führt sie als Teil der Schema-Erzeugung aus, also nur wenn es die Tabellen anlegt. Wegen `drop-and-create` geschieht das bei jedem Start auf frisch angelegten, leeren Tabellen; dadurch können keine doppelten Seed-Daten entstehen. Wird die Strategie später geändert (z. B. `update` oder `none`), läuft `import.sql` nicht mehr. Anweisungen dürfen über mehrere Zeilen gehen und enden mit `;`.

### Backend

*Zielzustand – der Ordner `backend/` existiert noch nicht.*

```bash
cd backend
./mvnw quarkus:dev
```

- API: `http://localhost:8080/api`
- Dev UI: `http://localhost:8080/q/dev`
- Beim Start werden Testdaten aus `import.sql` geladen (Seed-SQL-Skript, nur in `dev` und `test`). Die Datumswerte sind **relativ zum aktuellen Datum** (z. B. `CURRENT_DATE`), damit Kursplan, offene und überfällige Forderungen immer sichtbare Ergebnisse liefern. Nach dem Einfügen mit festen IDs werden die Identity-Sequenzen auf den höchsten Wert gesetzt (`setval`).

### Frontend

*Zielzustand – der Ordner `frontend/` existiert noch nicht.*

```bash
cd frontend
npm install
npm start
```

Das Frontend läuft dann unter `http://localhost:4200`.

---

## Tests

*Zielzustand – der Ordner `backend/` existiert noch nicht.*

```bash
cd backend
./mvnw test
```

Die Tests laufen gegen die lokale, entbehrliche PostgreSQL-Datenbank (siehe oben). Es gibt keine zusätzliche Testdatenbank und kein Coverage-Tool.

- **Unit-Tests** für die Services: reines JUnit mit Mockito (`@Mock`, `@InjectMocks`), ohne Quarkus und ohne `@InjectMock`
- **Integrationstests** für die Resources mit `@QuarkusTest` und REST Assured gegen `/api/...`. **Fachliche JPQL-Queries** (z. B. Statistiken, freie Räume, Terminliste mit freien Plätzen) werden **über ihre REST-Endpoints** getestet.
- **Persistenztests** mit `@QuarkusTest` und direktem `EntityManager`, ohne REST-Aufruf: **nur für gezielte Mapping- oder Constraint-Tests**, z. B. die Vererbung über `Person` (#21), der zusammengesetzte Schlüssel gegen Doppelbuchungen, Cascade-Verhalten bei Zahlungen und der `YearMonth`-Converter. Fachliche Queries werden hier nicht getestet.

---

## Team

- David
- Azra
- Lena
- Sulejman
- Hamlet
