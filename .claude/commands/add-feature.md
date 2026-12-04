---
description: Plan and build a backlog item end to end, tests first
argument-hint: <backlog id such as RH-9, or an issue link>
---

Implement: $ARGUMENTS

1. Read the item in `docs/backlog.md` (or the issue) and the code it touches. Restate the acceptance criteria and
   ask about anything ambiguous before writing code.
2. Plan the change: files to touch (backend, migration, frontend, docs) and the tests you will add.
   Stop and wait for approval of the plan.
3. Write the tests first and watch them fail. Then implement in small steps, running the tests after each one.
4. If the API changed, update the TypeScript models, the UI and `docs/api.md`.
5. Finish with a summary: what changed, how it was tested (commands and results), and any follow-up work.
   Add an entry to the evidence log in `docs/ai-assisted-development.md`.
