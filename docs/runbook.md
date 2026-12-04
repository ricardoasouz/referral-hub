# Runbook

What to check when something goes wrong. Each alert in `ops/alert-rules.yml` links to a section here.

## Service at a glance

| Item | Where |
| --- | --- |
| Health | `GET /actuator/health` (readiness: `/actuator/health/readiness`, liveness: `/actuator/health/liveness`) |
| Metrics | `GET /actuator/prometheus`; Prometheus on :9090 with `docker compose --profile observability up -d` |
| Logs | Every line has `[correlationId]` after the level. The id is in the `X-Correlation-Id` response header, in error bodies and in Kafka events |
| Dependencies | PostgreSQL (state), Kafka (events). The API keeps working without Kafka: events wait in the outbox |

Useful metrics:

| Metric | Meaning |
| --- | --- |
| `referralhub_referrals_received_total{channel}` | Referrals accepted, by JSON or XML |
| `referralhub_referrals_transitions_total{to}` | Status changes |
| `referralhub_outbox_pending` | Events not yet published to Kafka |
| `referralhub_notifications_sent_total{type}` | GP notifications written by the consumer |
| `referralhub_notifications_duplicates_total` | Redelivered events that were ignored |
| `http_server_requests_seconds_count{uri,status}` | Request counts by endpoint and status |

## Finding everything about one request

```bash
# Backend logs for one correlation id (from the response header or the error body)
docker compose logs app | grep '<correlation-id>'
```

The same id appears on the consumer's log line for the resulting GP notification, because it travels inside the
Kafka event.

## Alerts

### ReferralHubDown

No instance answers Prometheus.

1. `docker compose ps` and `docker compose logs --tail=200 app`. Look for startup failures: database unreachable,
   a Flyway migration error, a port already in use.
2. `curl -s localhost:8080/actuator/health` shows which component is down (`db`, `diskSpace`, ...).
3. A Flyway error after a deploy means a migration failed: check `flyway_schema_history` (below) and fix
   forward with a new migration. Never edit an applied one.

### OutboxBacklogGrowing

Events are piling up; GP notifications are delayed. Referrals themselves are safe in the database.

1. Is Kafka up? `docker compose ps kafka`, and the app log shows `Outbox event ... could not be published`.
2. What is stuck?

   ```sql
   SELECT event_type, attempts, last_error, created_at
   FROM outbox_event
   WHERE published_at IS NULL
   ORDER BY created_at
   LIMIT 20;
   ```

3. The relay stops at the first failure to keep events in order, so one bad row blocks the rest. Fix the cause
   (usually the broker). Once it is back, the backlog drains on its own; watch `referralhub_outbox_pending` fall.
4. If one row can never be sent, record why in an incident note before touching it.

### IntakeRejectionRateHigh

More than 20% of intake requests get a 400. Usually one sending system changed its format.

1. Find which errors are coming back: search the logs for `XML message rejected` or `Validation failed`, or replay
   the sender's message against `samples/` with curl to see the Problem Details `errors` list.
2. Compare the failing message with `backend/src/main/resources/xsd/referral-v1.xsd`. Contact the sender before
   changing the schema; a schema change is a new version (`referral-v2.xsd`), not an edit.

### ApiServerErrors

More than 5% of requests return 5xx.

1. Every 500 body has a `correlationId`; grep the logs for it to get the stack trace.
2. `report-failed` problems point at the batch job: see "SLA report" below.
3. Database errors: check connections and locks (below).

## Common tasks

### Database

```bash
docker compose exec postgres psql -U referralhub -d referralhub
```

```sql
-- Migrations applied
SELECT version, description, success, installed_on FROM flyway_schema_history ORDER BY installed_rank;

-- Long-running queries and lock waits
SELECT pid, state, wait_event_type, now() - query_start AS running_for, left(query, 80) AS query
FROM pg_stat_activity
WHERE datname = 'referralhub' AND state <> 'idle'
ORDER BY running_for DESC;
```

More in [database.md](database.md).

### Dead-letter topic

Events that the consumer could not process (malformed, or still failing after two retries) are on
`referral-events.DLT`, with headers describing the original topic, offset and exception:

```bash
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic referral-events.DLT --from-beginning \
  --property print.headers=true --timeout-ms 10000
```

Fix the cause, then republish the payload to `referral-events`. The consumer ignores event ids it has already
processed, so replaying is safe. (A replay tool is backlog item RH-10.)

### SLA report

Runs every day at 06:00 Dublin time and on demand:

```bash
curl -s -X POST 'http://localhost:8080/api/reports/sla-breaches?date=2026-12-04'
```

Each run is recorded in Spring Batch's tables:

```sql
SELECT e.job_execution_id, e.status, e.exit_message, e.start_time, e.end_time
FROM batch_job_execution e
ORDER BY e.job_execution_id DESC
LIMIT 5;
```
