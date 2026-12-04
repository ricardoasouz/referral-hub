# Referral Hub: project guide for Claude Code

Outpatient referral intake and triage. Spring Boot 3.5 (Java 21) in `backend/`, Angular 22 in `frontend/`.
All patient data in this repository is fictional. Never add real personal data, in code, tests or prompts.

## Commands

| Task | Command |
| --- | --- |
| Start PostgreSQL and Kafka | `docker compose up -d` |
| Run the backend with demo data | `cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=demo` |
| Backend build and all tests (needs Docker for Testcontainers) | `cd backend && mvn verify` |
| One backend test class | `cd backend && mvn test -Dtest=ReferralTest` |
| Run the UI (proxies /api to :8080) | `cd frontend && npm ci && npm start` |
| UI tests, format check, build | `cd frontend && npm run test:ci && npm run format:check && npm run build` |
| Everything in containers | `docker compose --profile full up -d --build` |

## Where things are

- `backend/.../referral/`: the `Referral` entity and its status rules, `ReferralService` (one transaction per use case)
- `referral/api/`: REST controller and request/response records
- `referral/xml/`: secure JAXB parsing and `xsd/referral-v1.xsd` validation
- `outbox/`: transactional outbox and the relay to Kafka; `notification/`: the Kafka consumer (idempotent)
- `report/`: the Spring Batch SLA breach report; `web/`: Problem Details errors and the correlation id filter
- `backend/src/main/resources/db/migration/`: Flyway migrations (Hibernate never changes the schema)
- `frontend/src/app/referrals/`: worklist, referral detail and new referral pages; `core/`: errors, interceptor

## Rules

1. Status changes go through methods on `Referral`. Never set the status from outside the entity.
2. A change other systems need to know about writes an outbox event in the same transaction (`OutboxWriter`).
   Never call `KafkaTemplate` from a request thread.
3. Schema changes are new Flyway files (`V2__...`). Never edit a migration that has been merged.
   Every new query pattern gets an index, with a comment explaining which query it serves.
4. No patient data in logs, events, metrics or reports. Use the referral reference.
5. XML parsing keeps DOCTYPE disabled. When the message format changes, update the XSD, the JAXB classes and
   `CreateReferralRequest` together, and add a sample message to the tests.
6. API errors are `ProblemDetail` with a stable `type` URI. New exceptions get a handler in `ApiExceptionHandler`.
7. Keep `frontend/src/app/referrals/referral.models.ts` in sync with the Java records in `referral/api/`.
8. Every behaviour change has a test. A bug fix starts with a failing test that reproduces the bug.
9. Frontend: standalone components, signals for state, Reactive Forms, `toProblem()` for errors.

## Definition of done

`mvn verify` and the frontend checks pass, docs are updated (README, `docs/`), and the pull request says how the
change was tested. Use `/pr-review` before opening a pull request, and `/rca` when investigating a bug.
