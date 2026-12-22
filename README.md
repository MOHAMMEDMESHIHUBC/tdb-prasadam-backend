# tdb-prasadam-backend

Prasadam pre-order service for a temple board

**Stack:** Java 17, Spring Boot 3.5, Spring Data JPA, Liquibase, H2 (embedded).

## Prerequisites

- JDK 17+
- No Maven install needed: use the bundled Maven wrapper.

## Run the app

```bash
./mvnw spring-boot:run          # macOS / Linux / Git Bash
mvnw.cmd spring-boot:run        # Windows cmd / PowerShell
```

The API listens on `http://localhost:8080`. The H2 console is at `http://localhost:8080/h2-console`
(JDBC URL `jdbc:h2:file:./data/prasadam`, user `sa`, empty password).

## Run the tests

```bash
./mvnw test
```

Tests use an in-memory H2 database, and Liquibase applies the schema migrations.

## Conventions

- Timestamps are stored in UTC. Business dates use the zone in `app.business-zone` (`Asia/Kolkata`).
- Liquibase owns the schema: `src/main/resources/db/changelog/db.changelog-master.yaml` includes numbered SQL changesets from `changes/`. Hibernate only validates it.
- Every error response uses one JSON shape.

## Pull requests

| Problem | PR |
|---|---|
| _One row per problem in the spec, added as each PR is opened._ | |
