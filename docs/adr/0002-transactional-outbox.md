# ADR 0002: Transactional outbox for Kafka events

- Status: accepted
- Date: 2026-12

## Context

Every status change must reach the referring GP practice. Writing to the database and then calling Kafka in the
same request has two failure modes: the commit succeeds but the send fails (the practice is never told), or the
send succeeds but the commit fails (the practice is told about a change that never happened). There is no
distributed transaction between PostgreSQL and Kafka.

## Decision

Write the event to an `outbox_event` table in the same transaction as the change (`OutboxWriter`, with
`Propagation.MANDATORY` so it cannot be called outside a transaction). A scheduled relay (`OutboxPublisher`)
publishes pending rows in order and marks them published.

- Rows are locked with `SELECT ... FOR UPDATE SKIP LOCKED`, so several instances can relay without blocking or
  double-publishing in normal operation.
- The relay stops at the first failure, so later events for a referral never overtake earlier ones.
- The Kafka key is the referral id, so each referral's events stay ordered on one partition.
- The consumer is idempotent (unique `event_id`), because delivery is at-least-once.
- Failing records are retried twice and then sent to `referral-events.DLT`; malformed ones go there directly.

## Consequences

- No lost or phantom notifications, and the API keeps working while Kafka is down: events wait in the table.
- Events arrive up to one polling interval (one second) late, which is fine for notifications.
- The relay holds a database transaction while it waits for Kafka acknowledgements (bounded by a 5-second
  `max.block.ms` and a 10-second send timeout). Change data capture (Debezium) would remove that cost and is
  the next step if volume grows.
- The backlog is a metric (`referralhub_outbox_pending`) with an alert and a runbook entry.
