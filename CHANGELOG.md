# Changelog

Notable changes to this project, newest first. Every merged pull request raises the version, following
[Semantic Versioning](https://semver.org): new features raise the middle number, fixes raise the last one.

## [1.4.0] - 2026-12-22

P4: Cancellation and Daily Collection ([#10](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/pull/10))

### Added

- Cancel an order, which frees its daily limit exactly once.
- Daily collection report for a temple and date: total amount, and quantity and amount per item, by the IST date orders were placed.
- Index on order creation time for the report.
- This changelog and `version.properties`.

## [1.3.0] - 2026-12-22

P3: Daily Limits ([#8](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/pull/8))

### Added

- Optional daily limit per item, applied to each collection date and safe under simultaneous orders.
- Endpoint to remove an item's daily limit.
- API table and pull request links in the README.

### Changed

- An order that waits too long for a busy item gets 503 and is asked to try again.

### Fixed

- The Bruno collection can be run repeatedly in the same Bruno session.

## [1.2.0] - 2026-12-22

P2: Order Search ([#6](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/pull/6))

### Added

- List a temple's orders in pages, filtered by collection date, status and phone number.
- Indexes for the common searches.

## [1.1.0] - 2026-12-22

P1: Items and Orders API ([#4](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/pull/4))

### Added

- Manage a temple's items: name, price and active flag.
- Place an order with a server-calculated total, and get an order by id.
- One JSON format for all errors.
- Bruno collection for trying the API.

## [1.0.0] - 2026-12-22

Project setup and CI ([#2](https://github.com/MOHAMMEDMESHIHUBC/tdb-prasadam-backend/pull/2))

### Added

- Spring Boot base project with Liquibase and H2.
- CI pipeline: build and tests, secret scan, PR checks and dependency review.
