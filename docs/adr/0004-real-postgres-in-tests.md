# ADR 0004: Integration tests against a real PostgreSQL

- Status: accepted
- Date: 2026-12

## Context

The service relies on PostgreSQL features: partial indexes, `FOR UPDATE SKIP LOCKED`, `TIMESTAMPTZ`, check
constraints and the Flyway migrations themselves. An in-memory database such as H2 would accept different SQL and
hide exactly the bugs worth catching.

## Decision

Integration tests start PostgreSQL 17 with Testcontainers (`TestcontainersConfiguration`, wired through Spring
Boot's `@ServiceConnection`) and Kafka with Spring Kafka's in-memory broker (`@EmbeddedKafka`). All integration
tests extend `IntegrationTestSupport`, so they share one Spring context and one container, and each test starts
from empty tables.

## Consequences

- Tests run the real migrations and the real SQL, in CI and on a laptop with Docker.
- Running the integration tests needs Docker. Domain and XML parser tests are plain unit tests and need nothing.
- The first run downloads the PostgreSQL image; after that the suite starts in seconds.
