# Referral Hub

Outpatient referral intake and triage for a hospital group. GP practices send referrals as JSON or XML, hospital
staff triage and book them from a worklist, every step is sent back to the referring practice through Kafka, and
a daily Spring Batch job reports referrals waiting longer than their target.

**Java 21 · Spring Boot (MVC, REST, Data JPA/Hibernate, Kafka, Batch) · PostgreSQL · Angular 22 · Testcontainers ·
GitHub Actions with CodeQL, Trivy and Gitleaks · built with AI-assisted development (Claude Code)**

> Portfolio project. All patient data is fictional, and there is no authentication yet (backlog RH-8).

![The referral worklist: open referrals sorted by waiting-time target, overdue ones flagged](docs/images/worklist.png)

## What it does

- **Two intake channels, one set of rules.** `POST /api/referrals` takes JSON or XML. XML is parsed securely
  (no DOCTYPE, so no XXE), validated against an XSD with every error returned with its line number, and then held
  to the same Bean Validation rules as JSON.
- **Idempotent intake.** Practice systems retry; the same message id never creates a second referral.
- **Triage workflow.** Received → triaged → scheduled → completed, or rejected. Each change is audited, and
  optimistic locking stops two clinicians overwriting each other (HTTP 409).
- **Event-driven notifications.** A transactional outbox relays events to Kafka in order (`FOR UPDATE SKIP LOCKED`);
  the consumer is idempotent and failing records go to a dead-letter topic.
- **Waiting-time report.** A chunk-oriented Spring Batch job writes a CSV of open referrals past their target,
  daily and on demand, with no patient data in it.
- **Operable.** RFC 9457 Problem Details, correlation ids from the browser through Kafka, health probes,
  Prometheus metrics, alert rules and a runbook.

## Screenshots

A referral after triage. The status change is audited, and the notification to the GP came back through Kafka:

![Referral detail after triage, with its history and the GP notification](docs/images/referral-detail.png)

An XML message that breaks the schema. Every error comes back at once, with its line and column:

![The XML intake tab showing five schema errors with line and column](docs/images/new-referral-xml-errors.png)

## Where to look

| Skill | In this repository |
| --- | --- |
| Java, Spring Boot MVC and REST API design | [`ReferralController`](backend/src/main/java/io/github/ricardoasouz/referralhub/referral/api/ReferralController.java), [API docs](docs/api.md), Swagger UI at `/swagger-ui.html` |
| SQL, Hibernate/JPA, Flyway | [`Referral`](backend/src/main/java/io/github/ricardoasouz/referralhub/referral/Referral.java), [`V1__referral_schema.sql`](backend/src/main/resources/db/migration/V1__referral_schema.sql), [database notes](docs/database.md) |
| JSON and XML messages | [`ReferralXmlParser`](backend/src/main/java/io/github/ricardoasouz/referralhub/referral/xml/ReferralXmlParser.java), [`referral-v1.xsd`](backend/src/main/resources/xsd/referral-v1.xsd), [samples](samples/) |
| Event-driven architecture with Kafka | [`outbox/`](backend/src/main/java/io/github/ricardoasouz/referralhub/outbox), [`GpNotificationListener`](backend/src/main/java/io/github/ricardoasouz/referralhub/notification/GpNotificationListener.java), [ADR 0002](docs/adr/0002-transactional-outbox.md) |
| Spring Batch | [`SlaReportJobConfig`](backend/src/main/java/io/github/ricardoasouz/referralhub/report/SlaReportJobConfig.java) |
| Angular, HTML, CSS, TypeScript | [`frontend/src/app`](frontend/src/app): standalone components, signals, Reactive Forms, an HTTP interceptor |
| Testing | JUnit 5, Testcontainers PostgreSQL, in-memory Kafka, MockMvc; Vitest for the UI |
| DevSecOps | [CI](.github/workflows/ci.yml), [CodeQL](.github/workflows/codeql.yml), Trivy, Gitleaks, [Dependabot](.github/dependabot.yml), CycloneDX SBOM, non-root containers |
| SRE and incident response | [Runbook](docs/runbook.md), [alert rules](ops/alert-rules.yml), [incident template](docs/incidents/TEMPLATE.md), correlation ids |
| AI-assisted development | [`CLAUDE.md`](CLAUDE.md), [`.claude/commands`](.claude/commands), [AI review in CI](.github/workflows/ai-review.yml), [how AI is used](docs/ai-assisted-development.md) |
| Agile delivery | [Backlog with acceptance criteria](docs/backlog.md), issue and pull request templates, [contributing guide](CONTRIBUTING.md) |

## Architecture

```mermaid
flowchart LR
    GP["GP systems: JSON or XML"] --> API["Spring Boot API"]
    UI["Angular UI"] --> API
    API --> DB[("PostgreSQL: referrals, audit, outbox")]
    DB -- "outbox relay" --> K[["Kafka: referral-events"]]
    K --> N["GP notification consumer"]
    N --> DB
    DB -- "Spring Batch" --> CSV[/"SLA breach CSV"/]
```

More diagrams and the decisions behind them in [docs/architecture.md](docs/architecture.md).

## Run it

You need JDK 21, Maven 3.9+, Node 24 (or 22.22+) and Docker.

```bash
# 1. PostgreSQL and Kafka
docker compose up -d

# 2. Backend with a small fictional waiting list (http://localhost:8080)
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=demo

# 3. UI (http://localhost:4200), in another terminal
cd frontend
npm ci
npm start
```

Or everything in containers: `docker compose --profile full up -d --build`, then open http://localhost:4200.
Add `--profile observability` for Prometheus on http://localhost:9090.

Try the API with the [examples in docs/api.md](docs/api.md#try-it), for example:

```bash
curl -s -X POST http://localhost:8080/api/referrals \
  -H 'Content-Type: application/xml' --data-binary @samples/referral-invalid.xml
```

## Tests

```bash
cd backend && mvn verify                 # unit + integration tests (Docker needed), coverage report, SBOM
cd frontend && npm run test:ci           # Vitest unit tests
```

| Suite | What it proves |
| --- | --- |
| `ReferralTest` | Status rules, target dates, overdue logic, masking |
| `ReferralXmlParserTest` | Valid message, every schema error with its line, XXE refused, malformed and wrong-namespace messages refused |
| `ReferralApiIntegrationTest` | JSON and XML intake, idempotency, validation errors, the full pathway, 409 on stale versions and invalid actions, filters, correlation ids |
| `OutboxAndNotificationIntegrationTest` | Outbox → Kafka → consumer, and redelivered events processed once |
| `SlaReportIntegrationTest` | The batch job reports only open referrals past target, and the CSV can be downloaded |
| `OpenApiIntegrationTest` | The OpenAPI document describes the referral endpoints, and Swagger UI is served |
| Angular specs | API client, error handling, worklist, referral actions, history and the stale-version reload |
| CI job "Container images" | Both images build, `docker compose --profile full` comes up healthy, and the UI reaches the API through nginx |

## Project layout

```
backend/    Spring Boot service (referral, outbox, notification, report, web packages)
frontend/   Angular app
docs/       architecture, API, database, runbook, ADRs, backlog, AI workflow, code walkthrough
ops/        Prometheus configuration and alert rules
samples/    JSON and XML messages for trying the API
.claude/    Claude Code commands: /add-feature, /rca, /pr-review
.github/    CI, CodeQL, AI review, Dependabot, issue and pull request templates
```

## Status

Version 0.1 covers intake, triage, notifications, reporting and the UI. Next up: the Spring Boot 4 migration
(RH-7), sign-in with roles (RH-8) and a coverage gate (RH-9). See the [backlog](docs/backlog.md).

The backend runs on Spring Boot 3.5.16, the last 3.5 release; why, and the migration plan, are in
[ADR 0001](docs/adr/0001-spring-boot-baseline.md).

## Licence

MIT
