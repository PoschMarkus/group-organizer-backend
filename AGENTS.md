# Group Organizer Backend

## Technology

- Java 21
- Spring Boot
- Maven
- PostgreSQL
- Flyway
- JUnit 5
- Mockito

## Architecture

The application is a modular monolith.

Each feature should be organized into:

- `api`: controllers, request and response DTOs
- `application`: use cases and services
- `domain`: entities, enums and repositories

Do not introduce microservices, Kafka, Kubernetes or unnecessary abstractions.

## Database

- Manage all schema changes through Flyway.
- Never modify an existing migration after it has been committed.
- Add a new numbered migration for every schema change.
- Use PostgreSQL-compatible SQL.
- Use UUIDs for entity identifiers.
- Store timestamps as UTC.

## Java conventions

- Use constructor injection.
- Do not use field injection.
- Do not expose JPA entities through REST endpoints.
- Use request and response DTOs.
- Validate incoming requests with Jakarta Bean Validation.
- Keep controllers thin.
- Put business rules in application services.
- Use transactions at the service layer.
- Return meaningful HTTP status codes.
- Handle API errors through the global exception handler.

## Testing

Before completing a task, run:

```bash
mvn test
