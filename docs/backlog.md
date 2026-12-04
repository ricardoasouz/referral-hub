# Backlog

User stories with acceptance criteria. Each item can become a GitHub issue (template: "User story") and move
across the project board. IDs are used in branch names and commits, for example `rh-9-coverage-gate`.

## Done in v0.1

| ID | Story |
| --- | --- |
| RH-1 | As a GP practice system, I can send a referral as JSON, and resending the same message id never creates a duplicate. |
| RH-2 | As an older practice system, I can send a referral as XML and get every schema error back with its line number. |
| RH-3 | As a clinician, I can triage, book, complete or reject a referral, and nobody can overwrite a change they have not seen. |
| RH-4 | As a GP, I am notified of every step of my referral, even if the messaging system was briefly down. |
| RH-5 | As a service manager, I get a daily CSV of referrals past their waiting-time target, with no patient data in it. |
| RH-6 | As hospital staff, I have a worklist, a referral page and an intake form in the browser. |

## Next

### RH-7: Migrate to Spring Boot 4

As a maintainer, I want the service on a supported Spring Boot line, so that it keeps receiving security fixes.

- Given the current tests, when the project builds on Spring Boot 4.x, then every test passes unchanged in intent.
- Jackson 3, the modular starters, Spring Batch 6 and springdoc-openapi 3 are adopted; deprecated APIs are gone.
- ADR 0001 is superseded by a new ADR, and the evidence log records the time taken and what broke.

### RH-8: Sign-in and roles

As the hospital, I want staff to sign in with the organisation's identity provider, so that the audit trail
records who really acted.

- Keycloak runs in docker-compose as the OpenID Connect provider; the API is an OAuth2 resource server.
- Clerks can submit referrals; only clinicians can triage, book, complete or reject (403 otherwise).
- The audit trail uses the authenticated name and the "Acting as" field disappears from the UI.

### RH-9: Coverage gate

As a team, we want coverage to stop going down, so that new code arrives with tests.

- The current JaCoCo line coverage is measured and recorded; CI fails below that baseline.
- The baseline is raised whenever coverage improves.

### RH-10: Replay from the dead-letter topic

As support, I want to replay dead-lettered events after a fix, so that no practice misses a notification.

- An admin endpoint or CLI republishes selected DLT records to `referral-events`.
- An alert fires when a record lands on the DLT, and the runbook links to the replay steps.

### RH-11: FHIR R4 intake

As a modern practice system, I want to send a FHIR R4 `ServiceRequest`, so that I do not need a custom format.

- `POST /api/fhir/ServiceRequest` maps to the same intake command; unsupported content returns a FHIR
  `OperationOutcome`.

### RH-12: End-to-end tests

As a team, we want the main journeys tested through the browser, so that UI and API changes cannot drift apart.

- Playwright runs "submit, triage, book, complete" against `docker compose --profile full` in CI.

### RH-13: Accessibility

As a member of staff who uses a keyboard or a screen reader, I can complete triage without a mouse.

- An axe audit reports no serious WCAG 2.2 AA issues; the triage flow works by keyboard alone.

### RH-14: Conditional requests

As an API client, I want standard HTTP concurrency control, so that I can use ordinary HTTP tooling.

- Responses carry an `ETag`; actions require `If-Match` (428 without it, 412 on mismatch), replacing `version` in
  the body.

### RH-15: Structured logs and tracing

As support, I want JSON logs and traces that follow a referral across HTTP and Kafka.

- Logs are written in ECS JSON; OpenTelemetry traces span the request, the outbox relay and the consumer.

### RH-16: Next LTS runtimes

As a maintainer, I want the service on the next long-term-support runtimes, chosen on purpose rather than by an
automatic image bump.

- Java 25 LTS everywhere at once: `java.version`, `setup-java` in CI, and both images in `backend/Dockerfile`, so
  tests run on the same Java version as production. The Node LTS current at the time, in CI and the UI image.
- Dependabot's ignore rules for these majors in `.github/dependabot.yml` are updated with the move.
- An ADR records the decision; the evidence log records what changed and what broke.
