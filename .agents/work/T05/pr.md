---
task_id: T05
phase: pr
version: 1
based_on_verify_version: 1
status: complete             # complete | failed
pr_url: https://github.com/pereira-a/sky-project/pull/3
pr_number: 3
state: draft                 # draft | ready
base: main
head: feature/T05
created_at: 2026-12-20T20:50:00Z
model: deepseek-v4-pro
---

# PR: T05 - Persistence layer

## Conventions used

| Part | Source |
|------|--------|
| Title format | AGENTS.md |
| Description sections | repo PR template (`.github/pull_request_template.md`) |
| Labels | AGENTS.md (none) |
| Reviewers | AGENTS.md (none) |
| Base branch | AGENTS.md (`main`) |
| Draft policy | AGENTS.md (draft) |

## Title

`feat(persistence): add JPA persistence layer (T05)`

## Description (as submitted)

## Summary

Adds the JPA persistence layer for the two existing tables: `tb_user` and
`tb_user_external_project`. One entity and one Spring Data repository per table,
plus JPA configuration, two ArchUnit rules, and tests against PostgreSQL in
Testcontainers.

**Task file:** T05 - Persistence layer

## Key changes

- `build.gradle.kts`: add `spring-boot-starter-data-jpa` and
  `spring-boot-starter-data-jpa-test`.
- `application.yml`: enable JPA with `ddl-auto: validate` and
  `open-in-view: false`.
- `user/persistence/UserEntity`: map `tb_user`, with `@Version` and hand-written
  `equals`, `hashCode` and `toString`.
- `user/persistence/UserRepository`: case-insensitive username and email lookups
  via JPQL `lower(...)`.
- `externalproject/persistence/ExternalProjectEntity`: map
  `tb_user_external_project`, with `userId` as a plain column.
- `externalproject/persistence/ExternalProjectRepository`: list a user's projects
  ordered by `externalId`.
- `ArchitectureTest`: two rules that pin entities to `..persistence..` and keep
  `jakarta.persistence` out of `..api..`.
- Tests: entity unit tests, repository slice tests (`@DataJpaTest` +
  Testcontainers), and fixture builders.

## How to verify

```bash
./gradlew build
```

Expect exit code 0.

```bash
./gradlew bootRun
```

Expect `Started SkyApplication` with no schema validation error. Docker must run.

## Related ADRs and tasks

- **ADRs:** ADR-002, ADR-003, ADR-004, ADR-005, ADR-008
- **Tasks:** depends on T04

## Notes for reviewers

- New dependencies: `spring-boot-starter-data-jpa` and
  `spring-boot-starter-data-jpa-test`.
- `ExternalProjectRepositoryIntegrationTest` uses `UserRepository` from the
  `user` feature to create parent rows for the foreign key. This is test-only and
  follows plan step S-15; the ArchUnit feature-boundary rule targets production
  code.
- `ArchitectureTest.apiDoesNotDependOnJakartaPersistence` keeps
  `allowEmptyShould(true)` because `..api..` has no classes yet.
- `UserEntity.toString()` includes only `id`, `username` and `version`; email and
  password hash are excluded.

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened as draft |
