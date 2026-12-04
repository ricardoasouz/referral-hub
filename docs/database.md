# Database

PostgreSQL 17. Flyway owns the schema (`backend/src/main/resources/db/migration`); Hibernate runs with
`ddl-auto=none` and never changes tables.

## Tables

| Table | Purpose |
| --- | --- |
| `referral` | One row per referral. `message_id` is unique (idempotent intake); `version` drives optimistic locking |
| `referral_status_change` | Audit trail: every status change, who made it and why |
| `outbox_event` | Events written in the same transaction as the change, then relayed to Kafka |
| `gp_notification` | Written by the Kafka consumer; `event_id` is unique so redeliveries are ignored |
| `batch_*` | Spring Batch job history (created by Spring Boot) |

## Indexes and the queries they serve

| Index | Query |
| --- | --- |
| `referral_open_due_idx (sla_due_date, received_at) WHERE status IN ('RECEIVED','TRIAGED')` | The SLA report and the "past target" filter. Partial, so it only holds open referrals and stays small as closed ones pile up |
| `referral_status_idx (status)` | Worklist filtered by status, counts for the header tiles |
| `referral_specialty_idx (specialty)` | Worklist filtered by specialty |
| `referral_message_id_uk` (unique) | Idempotency check on intake |
| `referral_status_change_referral_idx (referral_id, changed_at)` | Audit trail on the detail page |
| `outbox_event_pending_idx (created_at) WHERE published_at IS NULL` | The relay's next batch and the backlog gauge |
| `gp_notification_referral_idx (referral_id, received_at)` | Notifications on the detail page |

### Checking a plan

Load demo data (`mvn spring-boot:run -Dspring-boot.run.profiles=demo`), then:

```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT reference, sla_due_date
FROM referral
WHERE status IN ('RECEIVED', 'TRIAGED') AND sla_due_date < current_date
ORDER BY sla_due_date, received_at;
```

With ten demo rows PostgreSQL will rightly choose a sequential scan. To see the index used, add volume first,
for example by inserting a few hundred thousand closed referrals with `generate_series`, then `ANALYZE referral;`
and run the plan again. What to look for: `Index Scan using referral_open_due_idx`, no separate `Sort` node,
and the `rows` estimate close to the actual count.

## Troubleshooting

**Slow endpoint.** Turn on Hibernate statistics to count the SQL per request:

```yaml
spring.jpa.properties.hibernate.generate_statistics: true
logging.level.org.hibernate.stat: debug
```

The worklist runs one page query plus, when Spring Data needs the total, one count query: `Referral` has no lazy
collections that could trigger N+1 selects. The detail page adds one query for the history and one for the
notifications. More than that means a regression.

**Lock waits.** See `pg_stat_activity` in the [runbook](runbook.md#database). The outbox relay uses
`FOR UPDATE SKIP LOCKED`, so two instances never wait for each other's rows.

**Duplicate key on `referral_message_id_uk`.** Two copies of the same message arrived at the same moment. The
second request gets a 409 `conflict`; when the sender retries, it gets the existing referral back with
`Idempotent-Replay: true`. No action needed unless it happens constantly.

**`ObjectOptimisticLockingFailureException` in the logs.** Two people acted on the same referral at the same
time. The second gets a 409 `stale-version` and the UI offers to reload. Expected behaviour.

**A migration failed.** Fix forward with a new `V<n>__` file. On a local database you can also drop and
recreate the schema: `docker compose down -v` deletes the data volume.
