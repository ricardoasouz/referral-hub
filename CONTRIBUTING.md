# Contributing

## Way of working

- Work is tracked as user stories with acceptance criteria (`docs/backlog.md`, mirrored as GitHub issues).
  The GitHub project board plays the role of a Jira board: To do, In progress, In review, Done.
- Trunk-based: short-lived branches from `main`, named after the item, for example `rh-9-coverage-gate`.
- Commit messages follow Conventional Commits: `feat:`, `fix:`, `test:`, `docs:`, `refactor:`, `chore:`.
  When an AI assistant co-wrote a change, say so with a trailer: `Co-authored-by: Claude <noreply@anthropic.com>`.
- Every pull request needs green CI (tests, format check, CodeQL, Trivy, Gitleaks) and a human approval.
  The AI review (`.github/workflows/ai-review.yml`) is advisory.

## Definition of done

1. Acceptance criteria met and covered by tests; bug fixes include a regression test.
2. `cd backend && mvn verify` and `cd frontend && npm run test:ci && npm run format:check && npm run build` pass.
3. No patient data in logs, events, metrics or reports.
4. Docs updated: README, `docs/api.md` for API changes, `docs/runbook.md` for new failure modes, an ADR for a
   significant decision.

## Working with Claude Code

`CLAUDE.md` holds the project rules. The custom commands in `.claude/commands` encode the team's workflows:

| Command | Use it to |
| --- | --- |
| `/add-feature RH-9` | plan and build a backlog item, tests first |
| `/rca <error or issue>` | reproduce a bug, find the root cause, fix it and write the incident note |
| `/pr-review` | review your branch against the project rules before opening a pull request |

Record noteworthy results in the evidence log in `docs/ai-assisted-development.md`.
