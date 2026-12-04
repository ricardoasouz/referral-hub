---
description: Root-cause analysis of a bug, failing test or incident, ending in a regression test and an incident note
argument-hint: <issue link, error message or failing test>
---

Investigate: $ARGUMENTS

Work in this order and show the evidence at each step.

1. **Reproduce.** Find or write the smallest failing test: a unit test if the domain is enough, otherwise a test
   that extends `IntegrationTestSupport`. Run it and show the failure.
2. **Collect evidence.** Logs for the correlation id, the Problem Details response, the relevant rows in PostgreSQL,
   the state of the Kafka topic and the dead-letter topic. Do not reason past what the evidence shows.
3. **Hypotheses.** List the possible causes and what would confirm or rule out each one. Test them one at a time.
4. **Fix the cause, not the symptom.** Keep the change small and explain why it removes the cause.
5. **Prove it.** The new test fails before the fix and passes after. Run `mvn verify`, and
   `npm run test:ci` if the UI is involved.
6. **Write it up** in `docs/incidents/YYYY-MM-DD-<slug>.md` from `docs/incidents/TEMPLATE.md`: impact, timeline,
   root cause, fix, and what stops it happening again (a test, an alert or a runbook entry).

Never log patient data while debugging, and never weaken a test to make it pass.
