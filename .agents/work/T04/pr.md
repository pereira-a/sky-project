---
task_id: T04
phase: pr
version: 1
based_on_verify_version: 3
status: complete             # complete | failed
pr_url: https://github.com/pereira-a/sky-project/pull/2
pr_number: 2
state: draft                 # draft | ready
base: main
head: feature/T04
created_at: 2026-12-20T18:43:17Z
model: deepseek-v4-pro
---

# PR: T04 - DB schema and migrations

## Conventions used

| Part | Source |
|------|--------|
| Title format | AGENTS.md (`<type>: <summary> (<task-id>)`) |
| Description sections | repo PR template (`.github/pull_request_template.md`) |
| Labels | AGENTS.md (none) |
| Reviewers | AGENTS.md (none) |
| Base branch | AGENTS.md (`main`) |
| Draft policy | AGENTS.md (draft) |

## Title

`feat: add user and external project schema migrations (T04)`

## Description (as submitted)

## Summary

Add the first two Flyway migrations for `tb_user` and `tb_user_external_project` on PostgreSQL 18.
Add the Testcontainers and Docker Compose setup the application needs to start against a database.
No file under `src/main/java` changes; entities and repositories come in T05.

**Task file:** T04 - DB schema and migrations

## Key changes

- **Migrations:** add `V1__create_user_table.sql` and `V2__create_user_external_project_table.sql` with the schema, named constraints, case-insensitive unique indexes, cascade delete, and `COMMENT ON` for every table and column.
- **Build:** add Flyway starter, Flyway PostgreSQL module, PostgreSQL driver, Testcontainers, and Docker Compose support in `build.gradle.kts`.
- **Configuration:** enable Flyway migration naming validation and disable clean in `application.yml`.
- **Compose:** add `compose.yaml` with a `postgres:18` service so `./gradlew bootRun` starts PostgreSQL.
- **Tests:** add `TestcontainersConfiguration` and `DatabaseMigrationIntegrationTest`, and import the Testcontainers config in `SkyApplicationIntegrationTest`.
- **Tooling:** add `mise.toml` and `.sdkmanrc` pinning JDK 21, and document the JDK 21 requirement in `AGENTS.md`.

## How to verify

```bash
# Requires Docker running and JDK 21 as JAVA_HOME (see AGENTS.md).
./gradlew build
./gradlew bootRun
```

Expected: `./gradlew build` exits 0 with all 19 tests green. The `bootRun` log shows migration to version 1 and version 2, `Successfully applied 2 migrations`, then `Started SkyApplication`.

## Related ADRs and tasks

- **ADRs:** ADR-003 (Database), ADR-004 (Persistence and migrations), ADR-005 (Identifiers)
- **Tasks:** unblocks T05 (entities and repositories)

## Notes for reviewers

- New dependencies: `spring-boot-starter-flyway`, `flyway-database-postgresql`, `postgresql`, `spring-boot-docker-compose`, `spring-boot-testcontainers`, `testcontainers-postgresql`.
- The schema follows the task over the brief: `tb_user.username` is added, and `created_at` is omitted (the task does not list it).
- `palantir-java-format` is pinned to `2.102.0` because `2.103.0` crashes on this machine's JDK (upstream palantir-java-format #1786).
- `compose.yaml` uses local-only credentials `sky`/`sky`/`sky` for a disposable container.
- `mise.toml`, `.sdkmanrc`, and the `AGENTS.md` tooling note pin JDK 21; the project owner made these changes on purpose.

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened as draft |
