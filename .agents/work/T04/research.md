---
task_id: T04
phase: research
version: 1
based_on_ingest_version: 3
status: complete
gate: pass
blocking_questions: 0
contradicted_assumptions: 0
created_at: 2026-12-20T15:40:27Z
model: deepseek-v4-pro
---

# Research: T04 - DB schema and migrations

## Summary

T04 lands in the build and configuration layer, in two new Flyway migrations under
`src/main/resources/db/migration/`, and in the test setup. Today the application has no
database stack at all: no JDBC driver, no Flyway, no JPA, no DataSource configuration, no
Compose file, and no migration directory. The binding constraint is that the two migrations
must express the task's schema exactly — PostgreSQL 18, identity keys, named constraints per
ADR-004, and `COMMENT ON` — while no file under `src/main/java` changes (AC-5).

## Project guidance

| Source | Relevant points |
|--------|-----------------|
| AGENTS.md | Database tests run against PostgreSQL in Testcontainers, never H2; migrations already on `main` are immutable, add a new versioned migration instead; only ADRs with status Accepted are binding; Flyway migrations are the source of truth for the schema. |
| ADR-003 - Database | PostgreSQL major version 18 from the official `postgres` image; unique index on `lower(email)`; `COMMENT ON` instead of MySQL inline `COMMENT`; `ON DELETE CASCADE` removes a user's projects; Compose file and test setup use the `postgres:18` image. |
| ADR-004 - Persistence and migrations | Flyway migrations live in `src/main/resources/db/migration/`, named `V<n>__<snake_case_description>.sql`; constraint naming `pk_`/`fk_`/`uk_`/`ix_`; tables/columns `snake_case` keeping `tb_user`/`tb_user_external_project`; `COMMENT ON`; no undo migrations; dependency list `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway`, `org.flywaydb:flyway-database-postgresql`, PostgreSQL JDBC driver. |
| ADR-005 - Identifiers | `tb_user.id` and `tb_user_external_project.id` are `bigint generated always as identity primary key`; the client project id is `external_id varchar(200) not null`; `uk_tb_user_external_project_user_id_external_id unique (user_id, external_id)`; composite key record removed. |
| ADR-002 - Architecture and quality gates | `ArchitectureTest` is part of the normal `test` task; Spotless + Error Prone run in the build. |

## Acceptance criteria map

| AC | Components and files | Behavior today | Notes |
|----|----------------------|----------------|-------|
| AC-1 | `build.gradle.kts` (deps), `src/main/resources/application.yml`, migrations, test setup | `./gradlew build` passes with no DB stack. Adding Flyway + a DataSource makes the `@SpringBootTest` context require a reachable PostgreSQL, so the test setup must change in the same commit. | Testcontainers is the mandated test DB (AGENTS.md). |
| AC-2 | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | Passes today; every rule carries `.allowEmptyShould(true)` because no feature classes exist yet. | T04 adds/changes nothing under `src/main/java`, so the rules keep passing. |
| AC-3 | `src/main/resources/application.yml`, (new) Compose file, DataSource/Flyway config, migrations | No DataSource, Flyway or driver on the classpath; `bootRun` starts with no database; no "migration applied" log exists. | Requires the build/config change that makes `bootRun` start against a containerized PostgreSQL 18. |
| AC-4 | (new) `src/main/resources/db/migration/V1__create_user_table.sql`, `V2__create_user_external_project_table.sql` | No migration files exist; the naming and naming convention are documented in ADR-004. | Manual/review check. |
| AC-5 | `src/main/java/**` | Only `SkyApplication.java` and package `.gitkeep` files exist; nothing to change. | Constraint, not a change. |
| AC-6 | `feature/T04` branch, Conventional Commits, PR via `.github/pull_request_template.md` | Branch does not exist; HEAD is `main`. Template exists at `.github/pull_request_template.md`. | Handled in the PR phase. |

## Relevant code

| Path | Role | Why it matters |
|------|------|----------------|
| `build.gradle.kts` | Build config and dependencies | No JDBC driver, Flyway, JPA or Testcontainers dependencies exist yet (lines 24-36); the DB stack must be added here. |
| `src/main/resources/application.yml` | Runtime configuration | Only `spring.application.name` and virtual threads are set (lines 1-6); no `spring.datasource`, `spring.flyway` or `spring.jpa` keys. |
| `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` | `@SpringBootTest` context test | Starts the full context (line 15); will require a PostgreSQL once a DataSource and Flyway are added. |
| `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | Architecture rules | Enforces layering and feature boundaries (AC-2); unaffected by T04. |
| `src/main/java/com/pereira_a/sky/SkyApplication.java` | Application entry point | `@SpringBootApplication` (line 6); not changed by T04. |

## Patterns to follow

| Pattern | Example | Applies to |
|---------|---------|------------|
| Flyway versioned SQL migration naming/location | documented at `docs/decisions/ADR-004 - Persistence and migrations.md:79` (`V1__create_user_table.sql`, `V2__create_user_external_project_table.sql`) | AC-4 |
| Constraint/index naming convention | `docs/decisions/ADR-004 - Persistence and migrations.md:84` (`pk_<table>`, `fk_<table>_<referenced_table>`, `uk_<table>_<columns>`, `ix_<table>_<columns>`) | AC-4 |
| `@SpringBootTest` integration test | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java:15` | AC-1, AC-3 |
| Testcontainers for PostgreSQL | none in the repo yet; mandated by `AGENTS.md` ("Database tests run against PostgreSQL in Testcontainers") | AC-1 |

## Tests

- **Framework:** JUnit 6 (Jupiter) via `spring-boot-starter-test`, AssertJ, ArchUnit (`archunit-junit6:1.5.1`, `build.gradle.kts:33`), Spring Boot Test / RestTestClient.
- **Location:** `src/test/java/com/pereira_a/sky/`.
- **Run:** `./gradlew test` (all); `./gradlew test --tests "*IntegrationTest"` (integration only); `./gradlew build` runs `test` plus `spotlessCheck` and Error Prone compilation.
- **Not covered today:** the migrations themselves have no executable test — AC-4 is a review check, and AC-3 is a manual `bootRun` check. There is no Testcontainers configuration yet.

## Constraints

| ID | Constraint | Source | Applies to |
|----|------------|--------|------------|
| C-1 | PostgreSQL major version 18, official `postgres` image | `docs/decisions/ADR-003 - Database.md:61` | AC-3 |
| C-2 | Migrations in `src/main/resources/db/migration/`, named `V<n>__<snake_case_description>.sql` | `docs/decisions/ADR-004 - Persistence and migrations.md:79` | AC-4 |
| C-3 | A migration already on `main` is never edited, renamed or deleted; fix forward, no undo migrations | `docs/decisions/ADR-004 - Persistence and migrations.md:80-81` | AC-4 |
| C-4 | Every constraint and index has an explicit name (`pk_`/`fk_`/`uk_`/`ix_`) | `docs/decisions/ADR-004 - Persistence and migrations.md:84` | AC-4 |
| C-5 | Tables and columns are `snake_case`; tables keep the brief's names `tb_user` and `tb_user_external_project` | `docs/decisions/ADR-004 - Persistence and migrations.md:85` | AC-4 |
| C-6 | Tables and columns carry `COMMENT ON` descriptions (PostgreSQL syntax, not inline `COMMENT`) | `docs/decisions/ADR-004 - Persistence and migrations.md:86`, `docs/decisions/ADR-003 - Database.md:64` | AC-4 |
| C-7 | Both tables use `bigint generated always as identity primary key` | `docs/decisions/ADR-005 - Identifiers.md:50-51` | AC-4 |
| C-8 | Client project id is `external_id varchar(200) not null` with `uk_tb_user_external_project_user_id_external_id unique (user_id, external_id)` | `docs/decisions/ADR-005 - Identifiers.md:52` | AC-4 |
| C-9 | Case-insensitive email uniqueness via a unique index on `lower(email)` | `docs/decisions/ADR-003 - Database.md:62` | AC-4 |
| C-10 | No file under `src/main/java` is added or changed | `spec.md` (AC-5) | AC-5 |
| C-11 | Database tests run against PostgreSQL in Testcontainers, never H2 or another in-memory DB | `AGENTS.md` (Testing strategy) | AC-1 |
| C-12 | Flyway config `clean-disabled=true` and `validate-migration-naming=true`; JPA `ddl-auto=validate` and `open-in-view=false` once JPA is present | `docs/decisions/ADR-004 - Persistence and migrations.md:72-74` | AC-3 |

## Assumptions check

| Ingest ID | Status | Evidence |
|-----------|--------|----------|
| A-2 | confirmed | `spec.md` lists `username varchar(50) not null` + `uk_tb_user_username` and no `created_at`; ADR-003/004/005 do not mention `username` (`docs/decisions/ADR-003 - Database.md:62` lists only email/password hash/name). The task schema is authoritative. |
| A-3 | confirmed | `spec.md` frontmatter lists ADR-003/004/005 as FINISHTOSTART blockers; `AGENTS.md` states only Accepted ADRs are binding; ADR-001..005 exist in `docs/decisions/` and carry no explicit "Status: Accepted" field (the files use the MADR template, so the "Accepted" label itself is not stated in the repo). |

## Risks

| ID | Risk | Evidence | Impact |
|----|------|----------|--------|
| R-1 | `SkyApplicationIntegrationTest.contextStarts` breaks once a DataSource and Flyway are added, unless the Testcontainers setup lands in the same change | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java:15` (`@SpringBootTest` full context, no DB today) | high (red build) |
| R-2 | `username` + `uk_tb_user_username` are not in the brief or any ADR, so a reviewer comparing against ADR-003/004 may flag them | `spec.md` vs `docs/decisions/ADR-003 - Database.md:62` | low (task is authoritative per A-2) |
| R-3 | `created_at` appears in the planning doc but not the task; a reviewer may expect it | `spec.md` schema has no `created_at` | low |
| R-4 | V1/V2 become immutable the moment they reach `main`; a schema mistake must be corrected forward with V3 | `docs/decisions/ADR-004 - Persistence and migrations.md:80-81` | low |

## Open questions

| ID | Question | Blocking | Who can answer |
|----|----------|----------|----------------|
| RQ-1 | Does T04 add the full ADR-004 dependency set (`spring-boot-starter-data-jpa` + Hibernate) now, or only what the migrations and `bootRun` need (`spring-boot-starter-flyway`, `flyway-database-postgresql`, PostgreSQL driver)? ADR-004 lists JPA as part of the stack, but T04 adds no entities. | no | Implementer / plan phase (ADR-004 already lists the dependencies) |
| RQ-2 | How does `bootRun` obtain PostgreSQL 18 — Spring Boot Docker Compose support (a Compose file + auto-start) or a manually started container with explicit `spring.datasource.*` properties? The ingest hint names both; ADR-003 mentions Docker Compose support and AGENTS.md mandates Testcontainers for tests. | no | Implementer / plan phase (ADR-003, AGENTS.md) |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial research |
