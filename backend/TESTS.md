# Tests – Regeln und Vorlagen (#4)

```bash
docker run -d --name postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 postgres:18   # einmalig, siehe README
cd backend
./mvnw test
```

Die Tests laufen gegen die **lokale, entbehrliche PostgreSQL-Datenbank** aus der README (Schema `gymflow`).
Bei jedem Testlauf werden die Tabellen neu angelegt (`drop-and-create`). Keine Dev Services, keine zweite Datenbank.
Achtung: Ein Testlauf löscht auch die Daten eines gerade laufenden `quarkus:dev`.

Testbibliotheken (nur diese): `quarkus-junit`, `rest-assured`, `mockito-junit-jupiter`.
**Kein** `@InjectMock` / `quarkus-junit5-mockito`, **kein** JaCoCo.

## Drei Testarten – zum Kopieren

| Testart | Vorlage | Wofür |
|---|---|---|
| Unit-Test | `src/test/java/at/htl/workloads/course/RoomServiceTest.java` | Service-Logik ohne Quarkus: `@ExtendWith(MockitoExtension.class)`, `@Mock` Repository, `@InjectMocks` Service |
| Integrationstest | `src/test/java/at/htl/workloads/course/RoomResourceTest.java` | `@QuarkusTest` + REST Assured gegen `/api/...`. **Fachliche JPQL-Queries werden hier getestet** (Statistiken, freie Räume, Terminliste …) |
| Persistenztest | `src/test/java/at/htl/model/course/RoomPersistenceTest.java` | `@QuarkusTest` + `@Inject EntityManager` + `@TestTransaction`, **nur Mapping/Constraints** (Vererbung, Composite Key, Cascade, `YearMonth`-Converter). Keine fachlichen Queries |

Testklassen liegen im selben Package wie die getestete Klasse (`at.htl.workloads.<workload>` bzw. `at.htl.model.<workload>`).

## Regeln für unabhängige Tests

1. **Jeder Test legt seine Daten selbst an** und verlässt sich nicht auf die Seed-Daten aus `import.sql`.
2. **Persistenztests** laufen mit `@TestTransaction` → Rollback am Ende, die Datenbank bleibt unverändert.
3. **REST-Assured-Tests** schreiben wirklich in die Datenbank → **eindeutige Testwerte** verwenden (z. B. `"Yoga-" + UUID.randomUUID()`).
   Bei Listen nicht die exakte Anzahl prüfen, sondern ob die eigenen Datensätze enthalten sind.
4. Die Reihenfolge der Tests ist beliebig; kein Test darf von einem anderen abhängen.
5. Fehlerfälle prüfen Statuscode **und** JSON-Format `{ "status": ..., "message": ... }`.
6. `./mvnw test` muss zweimal hintereinander grün laufen.
