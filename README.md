# Group Organizer Backend

Spring-Boot-Backend für eine gemeinsame Gruppen-App mit Todos, Kalender und Einkaufslisten.

## Voraussetzungen

- Java 21
- Maven 3.6.3 oder neuer
- Docker mit Docker Compose

## Lokal starten

```bash
docker compose up -d
mvn spring-boot:run
```

Beim Start führt Flyway automatisch die Migration `V1__create_core_schema.sql` aus.
Hibernate verändert das Schema nicht, sondern prüft es mit `ddl-auto: validate`.

## Prüfen

```bash
curl http://localhost:8080/api/v1/info
curl http://localhost:8080/actuator/health
```

Erwartete Health-Antwort:

```json
{"status":"UP"}
```

## Tests

```bash
mvn test
```

## Datenbank stoppen

```bash
docker compose down
```

Datenbank inklusive lokalem Volume löschen:

```bash
docker compose down -v
```

## Nächster Entwicklungsschritt

- JPA-Entitäten für Benutzer und Gruppen
- Repositories
- Service-Schicht
- REST-Endpunkte zum Erstellen und Beitreten von Gruppen
