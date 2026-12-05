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
Suggested next entry: the Spring Boot 4 migration (RH-7).
-->

| Date | Task | What the assistant did | What I checked or changed | Result |
| --- | --- | --- | --- | --- |
| 2026-12-04 | First local `mvn verify` of the generated backend | Ran the build in a JDK 21 container: 34 of 35 tests passed. Investigated the failure with `/rca`: the JAXB runtime reports every XML schema error as fatal, so the parser stopped at the first one and senders got one error per attempt. Made a one-line fix, tightened the API test to the documented response (3 errors), made the XXE test prove a DOCTYPE still stops the parse, and wrote the [incident note](incidents/2026-12-04-xml-only-first-schema-error.md). | Approved the fix before the code was published. | 34/35 → 35/35 tests. About 10 minutes from the failing test to the fix. One defect fixed before release. |
| 2026-12-04 | Review of the CI workflows before the first push | Found that the CI referenced `aquasecurity/trivy-action@0.28.0`, one of the tags rewritten in March 2026 to steal CI credentials ([GHSA-69fq-xp46-6x23](https://github.com/aquasecurity/trivy/security/advisories/GHSA-69fq-xp46-6x23)). Moved to the immutable v0.36.0, pinned every third-party action to a commit SHA and recorded the rule in [`SECURITY.md`](../SECURITY.md). | Approved the pre-publish review and the push. | The repository went public with no reference to the hijacked tag. 3 third-party actions pinned by SHA; Dependabot keeps the pins current (it has since moved Gitleaks to v3.0.0). |
| 2026-12-04 | Triage of the first 14 Dependabot pull requests | Tested each one. Closed 6 that broke the build or would have changed the Java or Node runtime unplanned, with the reasons in [`dependabot.yml`](../.github/dependabot.yml) and the runtime upgrade planned as RH-16. Starting the images to test them showed the UI container could never report healthy: `localhost` resolved to `::1`, and nginx listens on IPv4 only. Fixed the healthcheck, added a CI job that waits for every container to be healthy, and added an OpenAPI test so the springdoc update was covered. | Merged the 8 pull requests that passed the triage. | 8 merged, 6 closed, 0 open. 1 container defect fixed. The CI now tests base-image updates. Backend tests went from 35 to 37. |
