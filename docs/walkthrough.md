# Code walkthrough

A reading order for reviewers (about an hour), followed by the design questions people usually ask.

## Reading order

1. **Domain rules.** `backend/.../referral/Referral.java` and `ReferralStatus.java`: the state machine, the
   waiting-time target and optimistic locking. Then `ReferralTest.java`, which states the same rules as tests.
2. **API.** `referral/api/ReferralController.java`: one URL, two intake channels chosen by `Content-Type`,
   request validation, `201` versus `200 Idempotent-Replay`, and the version-checked actions.
3. **XML.** `referral/xml/ReferralXmlParser.java`, `resources/xsd/referral-v1.xsd` and `ReferralXmlParserTest.java`:
   secure parsing, schema validation that collects every error with its line, and the XXE test.
4. **Use cases.** `referral/ReferralService.java`: one transaction per use case covering the change, the audit
   row and the outbox event; idempotent intake; the stale-version check.
5. **Events.** `outbox/OutboxWriter.java`, `outbox/OutboxPublisher.java`, `notification/GpNotificationListener.java`
   and `config/KafkaConfig.java`: outbox, ordered relay with `SKIP LOCKED`, idempotent consumer, dead-letter topic.
6. **Batch.** `report/SlaReportJobConfig.java`: a chunk-oriented Spring Batch job streaming rows to a CSV.
7. **Errors and tracing.** `web/ApiExceptionHandler.java` (Problem Details) and `web/CorrelationIdFilter.java`.
8. **Schema.** `resources/db/migration/V1__referral_schema.sql` and [database.md](database.md): which index
   serves which query.
9. **Tests.** `IntegrationTestSupport.java`, then `ReferralApiIntegrationTest`, `OutboxAndNotificationIntegrationTest`
   and `SlaReportIntegrationTest`: the real database, a real Kafka broker in memory, MockMvc.
10. **UI.** `frontend/src/app/referrals/referral-api.ts`, then the three pages (`worklist`, `referral-detail`,
    `new-referral`) and `core/problem.ts`, which turns Problem Details into messages.
11. **Delivery.** `.github/workflows/`, `docker-compose.yml`, `ops/alert-rules.yml` and the [runbook](runbook.md).

## Design questions

**Why not send to Kafka straight from the service?**
Because the database commit and the Kafka send cannot be one transaction. With the outbox, the event is part of
the same commit as the change, so a GP is never told about a change that was rolled back and never misses one
that was committed. See [ADR 0002](adr/0002-transactional-outbox.md).

**What happens when Kafka is down?**
Intake and triage keep working. Events wait in `outbox_event`, the backlog shows up as `referralhub_outbox_pending`
with an alert, and the relay catches up in order when the broker returns.

**How do you stop two clinicians overwriting each other?**
Every action carries the version the clinician saw. A mismatch returns `409 stale-version` and the UI offers to
reload. If two requests pass that check at the same instant, Hibernate's `@Version` check on update catches the
second one, which gets the same 409.

**How is the XML gateway protected?**
DOCTYPE declarations are refused, which rules out external entities (XXE) and entity expansion attacks; messages
over 64 KB are refused before parsing; and there is a test that sends an XXE payload.

**Why validate XML twice?**
The XSD checks structure and value sets, with line numbers the sender can act on. Bean Validation checks business
rules, and it is the same code that checks JSON, so the two channels cannot drift apart.

**Why Testcontainers instead of H2?**
The service uses PostgreSQL features (partial indexes, `SKIP LOCKED`, `TIMESTAMPTZ`). Tests against the real
database exercise the real migrations and SQL. See [ADR 0004](adr/0004-real-postgres-in-tests.md).

**How would this run on several instances?**
The API is stateless. The relay's `SKIP LOCKED` lets instances share the outbox without double publishing. The
Spring Batch job would need a single runner, for example a Kubernetes CronJob or a scheduler lock.

**Where does AI fit, and how do you check its output?**
See [ai-assisted-development.md](ai-assisted-development.md): AI drafts and reviews, tests and CI gates decide,
a person approves every merge, and the prompts are versioned in `.claude/commands`.

**What is missing for production?**
Authentication and roles (RH-8), the Spring Boot 4 upgrade (RH-7), a dead-letter replay tool (RH-10), end-to-end
tests (RH-12), and a decision on change data capture instead of polling if volume grows.
