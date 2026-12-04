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
- Container images run as a non-root user.
