# tdb-prasadam-backend

[![CI](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/actions/workflows/ci.yml/badge.svg)](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/actions/workflows/ci.yml)

Prasadam pre-order service for a temple board

**Stack:** Java 17, Spring Boot 3.5, Spring Data JPA, Liquibase, Lombok, H2 (embedded).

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
`./mvnw verify` also writes a JaCoCo coverage report to `target/site/jacoco/index.html`.

## API

| Method and path | What it does |
|---|---|
| `POST /api/temples/{templeId}/items` | Create an item: name, price, active flag and optional daily limit |
| `GET /api/temples/{templeId}/items` | List a temple's items |
| `GET /api/temples/{templeId}/items/{itemId}` | Get one item |
| `PUT /api/temples/{templeId}/items/{itemId}` | Update an item |
| `DELETE /api/temples/{templeId}/items/{itemId}/daily-limit` | Remove an item's daily limit |
| `POST /api/temples/{templeId}/orders` | Place an order. The server calculates the total and enforces daily limits |
| `GET /api/orders/{orderId}` | Get an order by id |
| `POST /api/orders/{orderId}/cancel` | Cancel an order and free its daily limit |
| `GET /api/temples/{templeId}/orders` | Search orders by `collectionDate`, `status` and `phone`, with `page` (from 1) and `size` (up to 100) |
| `GET /api/temples/{templeId}/reports/daily-collection?date=` | Total amount, and quantity and amount per item, for orders placed on that IST date |

Two temples are created at startup, with ids 1 and 2.

## Try the API with Bruno

The `bruno/` folder is a [Bruno](https://www.usebruno.com) collection. Start the app, open the folder in Bruno, choose the
**Local** environment and run the collection. Every request checks its own response, and the collection can be run again
without resetting the database. From the command line:

```bash
cd bruno
npx @usebruno/cli run -r --env Local
```

## CI

GitHub Actions (`.github/workflows/ci.yml`) runs on every pull request and every push to `main`:

| Job | What it checks |
|---|---|
| Build & test | `./mvnw verify` on JDK 17. A summary of test counts and coverage goes to the run page, and the reports are uploaded as artifacts. |
| Secret scan | Gitleaks scans the full history for committed credentials. |
| PR hygiene | The PR description links its issue (`Closes #N`) and has all template sections, and no commit message is vague (`fix`, `wip`, `final`, …). |
| Dependency review | The PR adds no dependency with a known high-severity vulnerability. |

## Conventions

- The version is in `version.properties` and `pom.xml`; every PR raises it in both and adds an entry to `CHANGELOG.md`.
- Timestamps are stored in UTC. Business dates use the zone in `app.business-zone` (`Asia/Kolkata`).
- Liquibase owns the schema: `src/main/resources/db/changelog/db.changelog-master.yaml` includes numbered SQL changesets from `changes/`. Hibernate only validates it.
- Every error response uses one JSON shape.

## Pull requests

| Problem | PR |
|---|---|
| P1: Items and Orders API | [#4](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/pull/4) |
| P2: Order Search | [#6](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/pull/6) |
| P3: Daily Limits | [#8](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/pull/8) |
| P4: Cancellation and Daily Collection | [#10](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/pull/10) |
