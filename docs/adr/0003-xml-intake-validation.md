# ADR 0003: XML intake validated by XSD, then by the same rules as JSON

- Status: accepted
- Date: 2026-12

## Context

Older practice systems send XML; newer ones and the UI send JSON. Both must be held to the same business rules,
and XML parsing is a classic attack surface (XXE, entity expansion).

## Decision

- One endpoint, `POST /api/referrals`, routed by `Content-Type`.
- XML is parsed with JAXB on a SAX parser that refuses DOCTYPE declarations, after a 64 KB size check.
- The message is validated against `xsd/referral-v1.xsd` during parsing. Every schema error is collected with its
  line and column, so the sender can fix the whole message in one round trip.
- The parsed message becomes the same `CreateReferralRequest` record the JSON API binds, and goes through the same
  Bean Validation. The XSD checks structure; Bean Validation checks business rules such as "date of birth in the
  past", in one place for both channels.
- The format is versioned by namespace (`urn:referralhub:referral:v1`). A breaking change is a new schema version,
  accepted alongside v1 during a migration window.

## Consequences

- Senders get precise, actionable errors; support gets the same errors in the logs.
- Unit tests cover a valid message, an invalid one (several errors with line numbers) and an XXE attempt.
- JAXB reports every schema error as `FATAL_ERROR`, so the parser cannot use severity to decide when to stop. Its
  event handler always continues, and the SAX parser stops on its own on malformed XML or a DOCTYPE. See
  `docs/incidents/2026-12-04-xml-only-first-schema-error.md`.
- The format is a simplified demo schema, not HL7 or FHIR. Mapping to FHIR R4 `ServiceRequest` is backlog RH-11.
