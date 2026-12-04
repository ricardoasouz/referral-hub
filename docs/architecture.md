# Architecture

Referral Hub receives outpatient referrals from GP practices, lets hospital staff triage and book them, tells the
referring practice about every step, and reports referrals that have waited longer than their target.

## Containers

```mermaid
flowchart LR
    subgraph Practices["GP practice systems"]
        A["Modern system (JSON)"]
        B["Older system (XML)"]
    end
    UI["Angular UI: worklist, triage, intake"]
    subgraph App["Spring Boot service"]
        API["REST API /api/referrals"]
        XML["XML gateway: secure parser, XSD"]
        SVC["ReferralService: one transaction per use case"]
        RELAY["Outbox relay"]
        CONS["GP notification consumer"]
        BATCH["Spring Batch: SLA breach report"]
    end
    DB[("PostgreSQL: referrals, audit trail, outbox")]
    K[["Kafka: referral-events"]]
    DLT[["referral-events.DLT"]]
    CSV[/"CSV report"/]

    A --> API
    B --> XML
    UI --> API
    API --> SVC
    XML --> SVC
    SVC --> DB
    RELAY -- "SELECT ... FOR UPDATE SKIP LOCKED" --> DB
    RELAY --> K
    K --> CONS
    CONS --> DB
    CONS -. "after retries" .-> DLT
    BATCH -- "cursor read" --> DB
    BATCH --> CSV
```

The consumer runs inside the same service to keep the demo small. In a real deployment it would be a separate
service owned by the team that integrates with practice messaging, and only the topic would be shared.

## Referral lifecycle

```mermaid
stateDiagram-v2
    [*] --> RECEIVED: intake (JSON or XML)
    RECEIVED --> TRIAGED: triage (sets the clinical priority and target date)
    RECEIVED --> REJECTED: reject
    TRIAGED --> SCHEDULED: book appointment
    TRIAGED --> REJECTED: reject
    SCHEDULED --> COMPLETED: complete
    COMPLETED --> [*]
    REJECTED --> [*]
```

The rules live in `ReferralStatus.canMoveTo` and the methods of `Referral`; anything else gets HTTP 409.
The target date is the received date plus the priority's target (14, 56 or 182 days in this demo; the numbers
are illustrative, not clinical guidance).

## XML intake

```mermaid
sequenceDiagram
    autonumber
    participant P as Practice system
    participant C as ReferralController
    participant X as ReferralXmlParser
    participant S as ReferralService
    participant DB as PostgreSQL
    P->>C: POST /api/referrals (Content-Type: application/xml)
    C->>X: parse: DOCTYPE refused, validated against referral-v1.xsd
    X-->>C: request record, or every schema error with its line and column
    C->>C: Bean Validation: the same business rules as the JSON API
    C->>S: receive(message)
    S->>DB: look up the message id
    alt message already received
        S-->>C: existing referral
        C-->>P: 200 OK, Idempotent-Replay: true
    else new message
        S->>DB: INSERT referral, audit row and outbox event in one transaction
        C-->>P: 201 Created, Location header
    end
```

## Events

```mermaid
sequenceDiagram
    participant R as Outbox relay (every second)
    participant DB as PostgreSQL
    participant K as Kafka
    participant L as GpNotificationListener
    R->>DB: lock the oldest pending events (FOR UPDATE SKIP LOCKED)
    R->>K: send, key = referral id
    K-->>R: acknowledged
    R->>DB: mark published, commit
    K->>L: event
    L->>DB: has this event id been processed?
    alt duplicate delivery
        L-->>L: ignore it and count the duplicate
    else first delivery
        L->>DB: INSERT gp_notification
    end
    Note over L,K: A malformed event is not retried, it goes straight to referral-events.DLT
```

Delivery is at-least-once end to end, and the consumer is idempotent, so the result is effectively once.
Keying by referral id keeps each referral's events in order on one partition. See
[ADR 0002](adr/0002-transactional-outbox.md).

## Cross-cutting concerns

| Concern | How |
| --- | --- |
| Errors | RFC 9457 Problem Details with a stable `type` for each failure (`web/ApiExceptionHandler`) |
| Concurrency | `@Version` optimistic locking; clients send the version they saw, a mismatch returns 409 |
| Tracing | `X-Correlation-Id` from the UI to the logs, the response and the Kafka event (`web/CorrelationIdFilter`) |
| Privacy | Patient data stays in the referral table: events, metrics, logs and the CSV report carry the reference only |
| Schema | Flyway owns the schema; Hibernate runs with `ddl-auto=none` |
| Metrics | Micrometer to Prometheus: intake by channel, transitions, outbox backlog, duplicates; alert rules in `ops/` |

## Decisions

- [ADR 0001: Spring Boot 3.5 baseline](adr/0001-spring-boot-baseline.md)
- [ADR 0002: Transactional outbox for Kafka events](adr/0002-transactional-outbox.md)
- [ADR 0003: XML intake with XSD and the same business rules as JSON](adr/0003-xml-intake-validation.md)
- [ADR 0004: Integration tests against a real PostgreSQL](adr/0004-real-postgres-in-tests.md)
