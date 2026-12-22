---
task_id: T04
phase: verify
version: 3
based_on_plan_version: 1
based_on_implement_version: 4
status: complete             # draft | complete
verdict: GO                  # GO | NO_GO | SKIPPED (GO by owner override of V-7 and V-8)
skipped_by:
skip_reason:
blockers: 0
notes: 9
verified_commit: d7a8c8615dfe18aef23596e4c01bce450f27c84b
created_at: 2026-12-20T18:29:34Z
model: claude-opus-5-5
---

# Verify: T04 - DB schema and migrations

## Summary

GO by owner override. The project owner overruled blockers V-7 and V-8 in the verify chat: "I overule those two blockers, they were made by me and intended." The `AGENTS.md`, `mise.toml` and `.sdkmanrc` changes were made by the owner on purpose, so they are now notes. No other blocker remains.

Version 2 result (NO_GO): the earlier blockers V-1 and V-2 are fixed: with JDK 21 (mise), `spotlessCheck`, lint, all 19 tests and `./gradlew build` exit 0, and a clean `bootRun` applies both migrations on PostgreSQL 18.7. Two new commits after `a48c278` add `mise.toml`, `.sdkmanrc` and a change to `AGENTS.md`. `AGENTS.md` is an off-limits path and a "Do not change" item in the plan. None of the three files is recorded in `implement.md`, which says the fix was "environment only, no code change".

## Gate (re-run)

All gate commands ran with `JAVA_HOME=$(mise where java)` = `~/.local/share/mise/installs/java/21.0.13.1+2.0.LTS`, after `./gradlew --stop`, as `AGENTS.md` (Environment, JDK tooling) requires.

| Check | Command | Exit code | Result | Matches implement.md |
|-------|---------|-----------|--------|----------------------|
| Format | `./gradlew spotlessCheck --rerun-tasks` | 0 | BUILD SUCCESSFUL, no format violations | yes |
| Lint | `./gradlew compileJava compileTestJava --rerun-tasks` | 0 | BUILD SUCCESSFUL, Error Prone clean | yes |
| Tests | `./gradlew test --rerun-tasks` (Docker running) | 0 | 19 passed, 0 failed, 0 errors, 0 skipped: ArchitectureTest 11, DatabaseMigrationIntegrationTest 5, SkyApplicationIntegrationTest 2, TestCodeArchitectureTest 1 | yes |
| Build (AC-1) | `./gradlew build` | 0 | BUILD SUCCESSFUL | yes |
| Format (shell default JDK, info only) | `./gradlew spotlessCheck --rerun-tasks` with the inherited `JAVA_HOME=.../java/27.0.1.1+4` | 1 | `NoSuchFieldError ... endPositions`, the failure mode that `AGENTS.md` now documents. See V-11. | n/a |

## Acceptance criteria

| AC   | Verdict | Test | Code | Notes |
|------|---------|------|------|-------|
| AC-1 | met | `./gradlew build` exits 0 on JDK 21 | `build.gradle.kts:24-50` | Needs JDK 21 as `JAVA_HOME`, as `AGENTS.md` and `mise.toml` now state. |
| AC-2 | met | `ArchitectureTest`: 11 tests pass | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` is not in the diff | |
| AC-3 | met | Manual `./gradlew bootRun` with `COMPOSE_PROJECT_NAME=t04verify` (fresh container): `Container t04verify-postgres-1 Created`, `Database: ... (PostgreSQL 18.7)`, `Migrating schema "public" to version "1 - create user table"`, `... "2 - create user external project table"`, `Successfully applied 2 migrations`, `Started SkyApplication`. `DatabaseMigrationIntegrationTest.appliesBothMigrations` also passes. The test container was removed afterwards. | `compose.yaml:1-9`, `build.gradle.kts:30` | A run with the default project name reused the existing `sky-project-postgres-1` container: "Schema public is up to date". |
| AC-4 | met | `DatabaseMigrationIntegrationTest` (`DatabaseMigrationIntegrationTest.java:40-100`): exact PK/FK/UK names, `lower((email)::text)` and `lower((username)::text)` unique indexes, `confdeltype = 'c'`, no table or column without a comment. All pass. | `V1__create_user_table.sql:1-20`, `V2__create_user_external_project_table.sql:1-17` | Migrations are unchanged since verify v1. Columns, types, nullability, defaults, identity and names were compared with the task tables. |
| AC-5 | met (owner override) | `git diff --name-only ae10e1f..HEAD -- src/main/java` is empty | `AGENTS.md:21-24,144` | No file under `src/main/java` changed. But the criterion also says "Only the build, configuration, migrations and test setup change", and `AGENTS.md` (agent documentation) changed in `d7a8c86`. The owner made this change on purpose and accepted it (V-7). |
| AC-6 | met (verify scope) | `git branch --show-current` = `feature/T04`. All 6 commits use Conventional Commits and are 72 characters or fewer. | `git log ae10e1f..HEAD` | The draft PR and "Notes for reviewers" belong to pear-pr (V-6). |

## Plan adherence

- **Steps:** S-1 to S-19 are done. S-19 asks for one commit. The branch has 6 commits (V-4).
- **Unplanned files:** `mise.toml` and `.sdkmanrc` (commit `134b567`) and `AGENTS.md` (commit `d7a8c86`). They are not in the plan, not in the "Changed files vs plan" table of `implement.md`, and not recorded as a deviation. The `implement.md` feedback section says "Fix applied (environment only, no code change)" and lists only `~/.config/mise/config.toml`, which is outside the repository (V-8). The `palantirJavaFormat("2.102.0")` pin is recorded as DV-3 (V-3).
- **Do not change items:** `AGENTS.md` changed. The plan lists it under "Do not change" (`plan.md:280`) (V-7). `src/main/java`, `ArchitectureTest.java`, the existing `application.yml` keys and the existing plugin versions are untouched.
- **Off-limits paths:** `AGENTS.md` changed. `AGENTS.md` marks it "only changed by the project owner". The commit author is the owner identity, but all agent commits on this branch use the same identity, so the artifacts do not show who made or approved the change (V-7). `lombok.config`, `gradle/wrapper/`, `docs/`, `build/` are untouched, and `main` had no migrations.

## Constraints

| ID   | Verdict | Evidence |
|------|---------|----------|
| C-1  | honored | `compose.yaml:3` and `TestcontainersConfiguration.java:15` use `postgres:18`. The bootRun log shows PostgreSQL 18.7. |
| C-2  | honored | `V1__create_user_table.sql`, `V2__create_user_external_project_table.sql` in `src/main/resources/db/migration/`. `validate-migration-naming: true` at `application.yml:6`. |
| C-3  | honored | `git ls-tree -r ae10e1f` has no `db/migration` files. Only new migrations were added. |
| C-4  | honored | `V1...sql:8,11,12`, `V2...sql:6-10`. Asserted at `DatabaseMigrationIntegrationTest.java:48-53,63-66`. |
| C-5  | honored | Snake_case columns, tables `tb_user` and `tb_user_external_project` (`V1...sql:1`, `V2...sql:1`). |
| C-6  | honored | `comment on` at `V1...sql:14-20` and `V2...sql:13-17`. Asserted at `DatabaseMigrationIntegrationTest.java:98-99`. |
| C-7  | honored | `bigint generated always as identity` plus a named PK (`V1...sql:2,8`, `V2...sql:2,6`). |
| C-8  | honored | `external_id varchar(200) not null` and `unique (user_id, external_id)` (`V2...sql:4,9-10`). |
| C-9  | honored | `create unique index uk_tb_user_email on tb_user (lower(email))` (`V1...sql:11`). Asserted at `DatabaseMigrationIntegrationTest.java:65`. |
| C-10 | honored | `git diff --name-only ae10e1f..HEAD -- src/main/java` is empty. |
| C-11 | honored | `TestcontainersConfiguration.java:12-16` (`@ServiceConnection PostgreSQLContainer`). No H2 in `build.gradle.kts`. |
| C-12 | honored | Flyway part at `application.yml:4-6`. The JPA part is deferred to T05 by the approved DR-1. |

## Weakened checks

None in the tests: no removed or loosened assertions, and no `@Disabled`, `assumeTrue` or `@SuppressWarnings` in the diff (`git diff ae10e1f..HEAD | grep` found none).

Build configuration: `build.gradle.kts:46` pins `palantirJavaFormat("2.102.0")` (DV-3). The format rules are not loosened (V-3). `mise.toml` and `.sdkmanrc` pin the JDK to 21. They do not loosen a check.

## Conventions

- `d7a8c86` subject `docs: document JDK 21 tooling setup for agents` has no scope. `AGENTS.md` (Git) asks for `<type>(<scope>): <summary>` (V-9).
- No `TODO`, `FIXME`, `System.out` or commented-out code in the diff.
- Tests use AssertJ only, constructor injection, and the `*IntegrationTest` name for Testcontainers tests.

## Findings

| ID  | Severity | Finding | Evidence | Returns to |
|-----|----------|---------|----------|------------|
| V-1 | resolved | (v1 blocker) The format gate failed. Fixed: `spotlessCheck` exits 0 on JDK 21. | `./gradlew spotlessCheck --rerun-tasks` exit 0 | none |
| V-2 | resolved | (v1 blocker) AC-1 was not met. Fixed: `./gradlew build` exits 0 on JDK 21. | `./gradlew build` exit 0 | none |
| V-3 | note | The `palantirJavaFormat("2.102.0")` pin (DV-3) was added to work around the crash, but the root cause was JDK 24+ (implement.md feedback section). The pin may not be needed on JDK 21. Keep it only if 2.103.0 also fails on JDK 21, and record the reason. | `build.gradle.kts:46`; implement.md DV-3 | pear-implement |
| V-4 | note | Plan S-19 asks for one commit. The branch has 6 commits. They follow Conventional Commits and the PR is squash-merged. | `git log ae10e1f..HEAD` | pear-implement |
| V-5 | note | `compose.yaml` commits local-only credentials `sky`/`sky`/`sky`. Accepted by the approved DR-3. | `compose.yaml:5-7`; plan DR-3 | none (accepted in DR-3) |
| V-6 | note | The PR parts of AC-6 are open. The draft PR must list the new dependencies under "Notes for reviewers" (`spring-boot-starter-flyway`, `flyway-database-postgresql`, `postgresql`, `spring-boot-docker-compose`, `spring-boot-testcontainers`, `testcontainers-postgresql`), the `username` column and the missing `created_at` (plan R-2/R-3). | `build.gradle.kts:27-30,36-37`; plan Traceability | pear-pr |
| V-7 | note (blocker overruled by owner) | `AGENTS.md` changed on the task branch. It is an off-limits path ("only changed by the project owner") and a plan "Do not change" item. The change is outside the T04 scope, so AC-5 ("Only the build, configuration, migrations and test setup change") is partial. Nothing in `implement.md` records the change or an owner approval. Fix: move the `AGENTS.md` change out of `feature/T04` into a separate owner change (for example a separate PR), or record in `implement.md` that the project owner made or approved it, so that pear-verify can accept it as "by feedback". | `git show d7a8c86` (`AGENTS.md:21-24,144`); `plan.md:280` | none (owner override, verify v3) |
| V-8 | note (blocker overruled by owner) | `mise.toml` and `.sdkmanrc` were added with no recorded reason. They are not in the plan or in the `implement.md` "Changed files vs plan" table. The `implement.md` feedback section says "environment only, no code change", which does not match commits `134b567` and `d7a8c86`. The user decision quoted there ("we can use and configure those tools") can support the files, but it must be recorded. Fix: add a deviation (or "by feedback") entry and the files to the changed-files table in `implement.md`, and correct the "no code change" statement. | `git show 134b567`; implement.md "Verification feedback resolution" | none (owner override, verify v3) |
| V-9 | note | Commit `d7a8c86` has no scope in its subject. `AGENTS.md` asks for `<type>(<scope>): <summary>`. The PR is squash-merged, so the effect is small. | `git log --format=%s d7a8c86 -1` | pear-implement |
| V-10 | note | The default `bootRun` reuses the `sky-project-postgres-1` container and its data between runs (Docker Compose stop, not down). A clean run needs a removed container. This is expected Spring Boot behavior, but a reviewer who checks AC-3 sees "Schema is up to date" instead of the migration lines. | `/tmp/t04-bootrun.log`: `Schema "public" is up to date` | none |
| V-11 | note | In the verifier shell, `mise current` shows `java 21.x` and `java -version` prints 21, but the inherited `JAVA_HOME` still points to JDK 27, and `spotlessCheck` fails with the documented `NoSuchFieldError`. The gate depends on the environment. `AGENTS.md` now documents the check, so this is not a code defect. | `echo $JAVA_HOME` = `.../java/27.0.1.1+4`; `./gradlew spotlessCheck` exit 1 | none |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial verification |
| 2 | Re-run after implement v4 at `d7a8c86`. V-1 and V-2 resolved: the gate passes on JDK 21. New blockers: V-7 (`AGENTS.md` changed: off-limits path, "Do not change" item, AC-5 partial) and V-8 (`mise.toml` and `.sdkmanrc` unplanned and not recorded). New notes: V-9, V-10, V-11. V-3 updated. |
| 3 | The project owner overruled V-7 and V-8 ("they were made by me and intended"). Both are now notes, AC-5 is met by override, and the verdict is GO. No code was checked again. |
