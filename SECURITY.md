# Security

This is a portfolio project that runs only on fictional data. It has no authentication yet (backlog RH-8),
so do not deploy it where real users or real patient data could reach it.

If you find a vulnerability, please open a GitHub issue without exploit details, or use GitHub's private
vulnerability reporting for this repository.

Measures in place:

- XML intake refuses DOCTYPE declarations (no XXE or entity-expansion attacks) and limits message size.
- Correlation ids from callers are accepted only if they are short and plain, so they cannot inject log lines.
- Events, metrics and the SLA report carry no patient data; worklists mask the health identifier.
- CI runs CodeQL, Trivy (dependencies and configuration) and Gitleaks (secrets); Dependabot keeps dependencies current.
- Third-party GitHub Actions are pinned to a full commit SHA, with the version in a comment that Dependabot updates.
  A tag can be moved to other code; in March 2026 most `aquasecurity/trivy-action` tags were rewritten to steal CI
  credentials ([GHSA-69fq-xp46-6x23](https://github.com/aquasecurity/trivy/security/advisories/GHSA-69fq-xp46-6x23)).
  Actions owned by GitHub (`actions/*`, `github/codeql-action`) use major-version tags.
- Container images run as a non-root user.
