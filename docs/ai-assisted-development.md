# AI-assisted development

This project is built with AI coding assistants (Claude) as a pair programmer. The rules are simple: the
assistant drafts, the tests and the reviewer decide, and the prompts that work are versioned in the repository.

## How this repository was built

The first version (backlog RH-1 to RH-6) was generated with Claude from a written brief, then reviewed, built and
tested locally. The Java code was written without a compiler in the loop, so the first local `mvn verify` was the
first real check; what it found is the first entry in the evidence log below. Later work follows the workflow in
the next section.

## Workflow

| Stage | What happens | Where |
| --- | --- | --- |
| Plan | The assistant restates the acceptance criteria and proposes a plan, which a person approves | `/add-feature` |
| Build | Tests first, then small steps, running the tests after each one | `CLAUDE.md` rules |
| Debug | Reproduce with a failing test, test hypotheses against evidence, fix the cause, write it up | `/rca` |
| Review | Checklist review before the pull request; an advisory AI review on the pull request | `/pr-review`, `.github/workflows/ai-review.yml` |
| Collaborate | Mention `@claude` on an issue or pull request to investigate or draft a fix | `.github/workflows/claude.yml` |
| Gate | The same CI gates for every change, whoever wrote it: tests, format, CodeQL, Trivy, Gitleaks | `.github/workflows/` |

`CLAUDE.md` gives the assistant the project's commands, architecture and rules. The commands in
`.claude/commands/` turn the team's workflows into reusable prompts, reviewed in pull requests like any other code.

## Guardrails

- No real personal data or secrets in prompts. All data in this repository is fictional.
- Generated code must pass the same tests and security scans as hand-written code.
- AI review comments are advice. A person approves every merge.
- When a suggestion is wrong, the fix goes into `CLAUDE.md` or a command, so the same mistake is less likely.

## Evidence log

What the assistant did, what was checked or changed by hand, and the measurable result.

<!--
Add a row each time AI tooling made a real difference, with numbers: time taken, tests added, defects found.
Suggested first entry: the first local "mvn verify" of the generated code (how many errors, what kind, how long
the fix took with Claude Code). Suggested next entry: the Spring Boot 4 migration (RH-7).
-->

| Date | Task | What the assistant did | What I checked or changed | Result |
| --- | --- | --- | --- | --- |
