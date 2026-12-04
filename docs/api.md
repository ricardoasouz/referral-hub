# API

The OpenAPI document is served at `/v3/api-docs`, with Swagger UI at
[http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/referrals` with `Content-Type: application/json` | JSON intake |
| POST | `/api/referrals` with `Content-Type: application/xml` | XML intake, validated against `referral-v1.xsd` |
| GET | `/api/referrals?status=&priority=&specialty=&overdue=&page=&size=` | Worklist, earliest target date first |
| GET | `/api/referrals/stats` | Counts by status, and how many are past target |
| GET | `/api/referrals/{id}` | Full referral, audit trail and GP notifications |
| POST | `/api/referrals/{id}/triage` | `{ "priority", "note"?, "clinician", "version" }` |
| POST | `/api/referrals/{id}/schedule` | `{ "appointmentDate", "clinician", "version" }` |
| POST | `/api/referrals/{id}/complete` | `{ "clinician", "version" }` |
| POST | `/api/referrals/{id}/reject` | `{ "reason", "clinician", "version" }` |
| POST | `/api/reports/sla-breaches?date=yyyy-MM-dd` | Run the Spring Batch report (default: today) |
| GET | `/api/reports/sla-breaches/{date}` | Download that day's CSV |
| GET | `/actuator/health`, `/actuator/prometheus` | Health probes and metrics |

### Intake is idempotent

Practice systems retry when a request times out. Every message carries a `messageId`; sending the same id again
returns the existing referral with `200 OK` and `Idempotent-Replay: true` instead of creating a duplicate.
A new referral returns `201 Created` with a `Location` header.

### Actions use optimistic locking

Each referral has a `version`. Send back the version you loaded. If someone changed the referral in the meantime,
the API answers `409` with type `stale-version`, and the client reloads before trying again.

## Try it

Start the stack (see the README), then from the repository root:

```bash
# JSON
curl -i -X POST http://localhost:8080/api/referrals \
  -H 'Content-Type: application/json' --data-binary @samples/referral.json

# XML
curl -i -X POST http://localhost:8080/api/referrals \
  -H 'Content-Type: application/xml' --data-binary @samples/referral-valid.xml

# XML that breaks the schema: every error comes back with its line and column
curl -s -X POST http://localhost:8080/api/referrals \
  -H 'Content-Type: application/xml' --data-binary @samples/referral-invalid.xml

# Triage (use the id and version from the previous response)
curl -s -X POST http://localhost:8080/api/referrals/<id>/triage \
  -H 'Content-Type: application/json' \
  -d '{"priority":"URGENT","note":"Needs echo","clinician":"Dr Kelly","version":0}'

# Waiting-time report
curl -s -X POST http://localhost:8080/api/reports/sla-breaches
curl -s http://localhost:8080/api/reports/sla-breaches/$(date +%F)
```

For `samples/referral-invalid.xml` the schema errors are the ones below (checked with the JDK's validator,
which the service uses). Over HTTP they arrive inside a Problem Details body:

```json
{
  "type": "https://referral-hub.example/problems/invalid-xml",
  "title": "XML message rejected",
  "status": 400,
  "detail": "The XML message does not match schema referral-v1.xsd.",
  "errors": [
    { "line": 6, "column": 46, "message": "cvc-pattern-valid: Value '12/03/1984' is not facet-valid with respect to pattern '\\d{4}-\\d{2}-\\d{2}' for type 'IsoDateType'." },
    { "line": 6, "column": 46, "message": "cvc-type.3.1.3: The value '12/03/1984' of element 'dateOfBirth' is not valid." },
    { "line": 9, "column": 16, "message": "cvc-complex-type.2.4.a: Invalid content was found starting with element '{\"urn:referralhub:referral:v1\":specialty}'. One of '{\"urn:referralhub:referral:v1\":referrer}' is expected." }
  ]
}
```

## Problem types

Every error is RFC 9457 Problem Details. Clients switch on `type`, never on the message text.

| Type (suffix) | Status | Meaning |
| --- | --- | --- |
| `validation` | 400 | Fields break the rules; `errors[].field` names each one |
| `invalid-xml` | 400 | Malformed, unsafe (DOCTYPE) or not valid against the XSD; `errors[]` has line and column |
| `not-found` | 404 | No referral with that id |
| `report-not-found` | 404 | The report for that date has not been run |
| `invalid-transition` | 409 | The action is not allowed in the referral's current status |
| `stale-version` | 409 | Someone else changed the referral; reload and retry |
| `conflict` | 409 | Two writes collided, for example the same message id at the same moment; retrying is safe |
| `report-failed` | 500 | The batch job failed; includes `correlationId` |
| `internal` | 500 | Unexpected error; includes `correlationId` for the logs |

## Events

Topic `referral-events`, key = referral id, value = JSON:

```json
{
  "eventId": "8a2f5c0e-4a3b-4f0e-9a51-2b7c3f1d9e10",
  "type": "ReferralScheduled",
  "referralId": "4c7d1e2a-9b3f-4e8a-a1d2-6f5e4c3b2a10",
  "reference": "RH-4C7D1E2A",
  "status": "SCHEDULED",
  "priority": "URGENT",
  "appointmentDate": "2027-01-20",
  "referrerPracticeCode": "GP0421",
  "occurredAt": "2026-12-04T10:15:30.123Z",
  "correlationId": "5f0c9a7e-1d2b-4c3a-8e9f-0a1b2c3d4e5f"
}
```

Types: `ReferralReceived`, `ReferralTriaged`, `ReferralScheduled`, `ReferralCompleted`, `ReferralRejected`.
The event carries no patient data. Consumers must ignore unknown fields and deduplicate on `eventId`.
