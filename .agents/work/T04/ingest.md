---
task_id: T04
phase: ingest
version: 3
source: file:<redacted>/Projects/Sky Project/Tasks/T04 - DB schema and migrations.md
status: complete
gate: pass
open_questions: 0
blocking_questions: 0
assumptions: 2
created_at: 2026-12-20T15:27:40Z
model: deepseek-v4-pro
---

# Ingest: T04 - DB schema and migrations

## Summary

Create the first two Flyway migrations for `tb_user` and `tb_user_external_project` on PostgreSQL 18, plus the Testcontainers setup the application needs to start once a database is required. The schema is fully specified by the task: identity primary keys, unique case-insensitive email and username, a cascading foreign key, optimistic-locking version, and `COMMENT ON` for every table and column. Only build, configuration, migration and test-setup files change; no application code, entities or repositories are added.

## Acceptance criteria

Precondition stated in the task: "Run on a clean clone with Docker running".

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew build` exits 0. | yes | |
| AC-2 | `ArchitectureTest` passes. | yes | |
| AC-3 | `./gradlew bootRun` starts the application locally against a containerized PostgreSQL 18 and the log shows both migrations applied. | yes | |
| AC-4 | The migrations match the column tables and constraint names above, checked in review. | yes | manual/review check |
| AC-5 | No file under `src/main/java` is added or changed. Only the build, configuration, migrations and test setup change. | yes | |
| AC-6 | Branch `feature/T04`, Conventional Commits, draft PR with the template filled in, and the new dependencies listed under "Notes for reviewers". | yes | |

## Scope

**In scope:**
- `src/main/resources/db/migration/V1__create_user_table.sql` (schema per the task's `tb_user` table)
- `src/main/resources/db/migration/V2__create_user_external_project_table.sql` (schema per the task's `tb_user_external_project` table)
- `COMMENT ON` for every table and column, worded from the brief
- Testcontainers / PostgreSQL 18 container setup the app needs to start once a database is required (build and configuration)
- The build/configuration change that lets `bootRun` start against a containerized PostgreSQL 18 (AC-3)

**Out of scope (stated in the task):**
- Entities, repositories and business code ("No entities, repositories or business code")
- Any addition or change under `src/main/java`

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| T04 task note (spec.md) | Schema tables, constraint names, acceptance criteria, dependencies |
| ADR-003 - Database | PostgreSQL 18, `COMMENT ON` instead of inline `COMMENT`, relational schema |
| ADR-004 - Persistence and migrations | Flyway naming/location, constraint naming convention, no undo migrations |
| ADR-005 - Identifiers | `bigint` identity on both tables, `external_id varchar(200)`, `uk (user_id, external_id)` |
| Planned Tasks and ADR | Task ordering; ADR status "done"; T04 row mentions `created_at` (see A-2) |
| Sky - Java Developer Exercise.pdf | Original ERM (`tb_user`, `tb_user_external_project`) the schema changes from |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-2 | ADR-003 - Database | decision | done | no |
| D-3 | ADR-004 - Persistence and migrations | decision | done | no |
| D-4 | ADR-005 - Identifiers | decision | done | no |

## Open questions

| ID  | Question | Blocking | Who can answer |
|-----|----------|----------|----------------|
| Q-1 | T03 (API contract) is listed as a FINISHTOSTART blocker for T04 but is still open with acceptance criteria "To be refined". Does T04 wait for T03, or may it start in parallel given that T04 only changes migrations and test setup (nothing under `src/main/java`)? | resolved | Project owner / PO (owner confirmed T04 does not depend on T03, v2) |

Q-1 is resolved in version 2 (T04 does not depend on T03; the dependency was removed from the task). Kept for traceability; not counted in the frontmatter.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-2 | The task's schema is authoritative over the brief and the related ADRs. This includes the `tb_user.username` column (not in the brief or ADR-003/004/005) and the absence of a `created_at` column (the planning doc mentions `created_at`; the task does not). | The task lists every column explicitly, and the brief allows changing the model. | low |
| A-3 | ADR-003, ADR-004 and ADR-005 are Accepted (binding). The vault records them as "done" and the task lists them as FINISHTOSTART blockers; the repo copies in `docs/decisions/` carry no explicit status field. | AGENTS.md treats only Accepted ADRs as binding, but the repo files do not record a status. | low |

A-1 is resolved in version 3 (AC-3 now names the standard `bootRun` task instead of `bootTestRun`). Removed from the table; A-2 and A-3 keep their IDs and are not renumbered.

## Hints for research

- ADR-004 "Persistence and migrations": migration naming and location, constraint naming convention (`pk_`, `fk_`, `uk_`, `ix_`), no undo migrations.
- ADR-003 "Database": PostgreSQL 18, `COMMENT ON` instead of inline `COMMENT`.
- ADR-005 "Identifiers": identity columns and `external_id` shape.
- Spring Boot Testcontainers / Docker Compose support so `bootRun` starts against a containerized PostgreSQL 18 (AC-3).

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest |
| 2 | Applied owner feedback: T03 (API contract) is not a dependency of T04 and may start in parallel. Removed D-1 (T03) and the T03 referenced-material row, resolved Q-1, and changed the gate from block to pass. Not applied: the task note's frontmatter `blockedBy` still lists T03 (metadata only; the body "Dependencies" section is now empty) — left unchanged because agents must not edit the task source. |
| 3 | Re-run after acceptance criteria update: AC-3 changed from `bootTestRun` to `bootRun` (standard Gradle task) and now reads "starts the application locally against a containerized PostgreSQL 18". Resolved and removed A-1; scope and hints updated to match. |
