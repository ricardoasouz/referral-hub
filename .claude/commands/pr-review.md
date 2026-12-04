---
description: Review a branch or pull request against the project rules in CLAUDE.md
argument-hint: "[pull request number or branch]"
---

Review $ARGUMENTS. With no argument, review the diff of the current branch against `main`.

Check these, most serious first:

1. **Correctness.** Status changes only through `Referral` methods. One transaction covers the change, its audit
   row and its outbox event. The version check (optimistic locking) is still enforced.
2. **Security and privacy.** No patient data in logs, events, metrics or reports. XML parsing still refuses DOCTYPE.
   No SQL built from strings. Input is validated at the API boundary.
3. **Data.** New queries have an index. Migrations are new files, never edits. `ddl-auto` stays `none`.
4. **API contract.** Errors are Problem Details with a stable `type`. JSON and XML intake stay equivalent.
   The TypeScript models match the Java records.
5. **Tests.** Every behaviour change has a test; every bug fix has a regression test.
6. **Operability.** Logs carry the correlation id. A new failure mode has a metric, an alert or a runbook entry.

Report each finding as `file:line`, severity (blocker, should fix, nit), what is wrong and a concrete fix.
For a category with no findings, say so in one line.
