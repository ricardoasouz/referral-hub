# ADR 0001: Spring Boot 3.5 baseline, with the Boot 4 migration as planned work

- Status: accepted
- Date: 2026-12

## Context

The service needs a stable, well-documented stack: Spring MVC, Spring Data JPA (Hibernate), Spring Kafka and
Spring Batch. Spring Boot 4 (Spring Framework 7) is current. It changes a lot at once: Jackson 3 with new
package names, modular starters and test annotations in new packages, and Spring Batch 6 with a reworked API.
Spring Boot 3.5.16 is the last 3.5 release; its open-source support ended in June 2026, and commercial support
continues.

## Decision

Start on Spring Boot 3.5.16 with Java 21, and migrate to Spring Boot 4 as a separate, reviewable piece of work
(backlog RH-7). Dependabot ignores major Boot upgrades so that the migration is deliberate.

## Consequences

- The first version builds on APIs that are widely documented, so reviewers can focus on the domain.
- The migration is real work with a clear scope: dependency and starter changes, Jackson 3 imports, Spring Batch 6
  job configuration, test annotation packages. It is done with an AI assistant and the evidence is recorded
  (time taken, what broke, how the tests caught it) in `docs/ai-assisted-development.md`.
- Until then the project runs on a release line without open-source patches, which is acceptable for a demo with
  fictional data but would not be for production.
