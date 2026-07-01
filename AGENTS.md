# Group Organizer Backend

## Technology

* Java 21
* Spring Boot
* Maven
* PostgreSQL
* Flyway
* JUnit 5
* Mockito

## Architecture

The application is a modular monolith.

Each feature should be organized into:

* `api`: controllers, request and response DTOs
* `application`: use cases and services
* `domain`: entities, enums and repositories

Do not introduce microservices, Kafka, Kubernetes or unnecessary abstractions.

## Database

* Manage all schema changes through Flyway.
* Never modify an existing migration after it has been committed.
* Add a new numbered migration for every schema change.
* Use PostgreSQL-compatible SQL.
* Use UUIDs for entity identifiers.
* Store timestamps as UTC.

## Java conventions

* Use constructor injection.
* Do not use field injection.
* Do not expose JPA entities through REST endpoints.
* Use request and response DTOs.
* Validate incoming requests with Jakarta Bean Validation.
* Keep controllers thin.
* Put business rules in application services.
* Use transactions at the service layer.
* Return meaningful HTTP status codes.
* Handle API errors through the global exception handler.

## Testing

Before completing a task, run:

```bash
mvn test
```

Add tests for:

* business rules
* validation-relevant behavior
* authorization behavior
* error cases

Do not remove or weaken existing tests to make a build pass.

## Task completion

Before finishing:

1. Run all tests.
2. Review the complete diff.
3. Check that no credentials or generated files were committed.
4. Summarize changed files.
5. Report test results.
6. Mention unresolved assumptions or risks.

Do not commit or push unless explicitly requested.
