---
task_id: T04
phase: implement
version: 4
based_on_plan_version: 1
status: complete             # in_progress | complete | failed
gate: pass                   # pass | fail | not_run
branch: feature/T04
base_commit: ae10e1fda8e92f2425fcc4bafbc3a54bc9ecca12
steps_total: 19
steps_done: 19
deviations: 3
created_at: 2026-12-20T16:17:08Z
model: deepseek-v4-pro
---

# Implement: T04 - DB schema and migrations

## Summary

P-1 (dependencies + Testcontainers), P-2 (schema tests then migrations) and P-3 (Docker Compose for `bootRun`) are implemented and verified. The gate (P-4) passes: `spotlessCheck`, lint and all 19 tests are green, and `./gradlew build` exits 0. The formatter was pinned from the broken palantir-java-format 2.103.0 to 2.102.0 (see DV-2/DV-3).

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-1 | done | | branch `feature/T04` from `ae10e1f` |
| S-2 | done | `build.gradle.kts` | added `spring-boot-starter-flyway` |
| S-3 | done | `build.gradle.kts` | added `flyway-database-postgresql` |
| S-4 | done | `build.gradle.kts` | added `runtimeOnly postgresql` |
| S-5 | done | `build.gradle.kts` | added `spring-boot-testcontainers`, `testcontainers-postgresql` |
| S-6 | done | `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java` (new) | `postgres:18` `@ServiceConnection` bean |
| S-7 | done | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` | added `TestcontainersConfiguration.class` to `@Import` |
| S-8 | done | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (new) | `appliesBothMigrations` |
| S-9 | done | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (new) | `createsNamedPrimaryForeignAndUniqueConstraints` |
| S-10 | done | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (new) | `createsCaseInsensitiveUniqueIndexesOnEmailAndUsername` |
| S-11 | done | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (new) | `deletesExternalProjectsWithTheirUser` |
| S-12 | done | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (new) | `commentsEveryTableAndColumn` |
| S-13 | done | `src/main/resources/db/migration/V1__create_user_table.sql` (new) | `tb_user` schema + indexes + comments |
| S-14 | done | `src/main/resources/db/migration/V2__create_user_external_project_table.sql` (new) | `tb_user_external_project` schema + FK + unique + comments |
| S-15 | done | `src/main/resources/application.yml` | added `spring.flyway.clean-disabled` and `validate-migration-naming` |
| S-16 | done | `build.gradle.kts` | added `developmentOnly spring-boot-docker-compose` |
| S-17 | done | `compose.yaml` (new) | `postgres:18` service, local-only credentials |
| S-18 | done | `build.gradle.kts`, `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` | `spotlessApply` green after pinning palantir-java-format to 2.102.0 (DV-3) |
| S-19 | done | | committed remaining changes as `a48c278` |

<Status: pending | done | deviation>

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-2 `appliesBothMigrations` | `expected [1, 2] but was []` | P-2 verify |
| T-3 `createsNamedPrimaryForeignAndUniqueConstraints` | `BadSqlGrammarException` (tables missing) | P-2 verify |
| T-4 `createsCaseInsensitiveUniqueIndexesOnEmailAndUsername` | `expected 3 indexes but was []` | P-2 verify |
| T-5 `deletesExternalProjectsWithTheirUser` | `expected ["c"] but was []` | P-2 verify |
| T-6 `commentsEveryTableAndColumn` | passes vacuously before migrations (see DV-1) | P-2 verify |

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `./gradlew test --tests "*SkyApplicationIntegrationTest"` (Docker) | pass (2 tests, 0 failures, `postgres:18` used) | 1 | `6f4dde2` |
| P-2 | `./gradlew test --tests "*IntegrationTest"` (Docker) | pass (7 tests, 0 failures) | 1 | `05a45a5` |
| P-3 | `./gradlew bootRun` (Docker) | pass — log shows both migrations applied and `Started SkyApplication` (PostgreSQL 18.7) | 1 | `7a29193` |
| P-4 | `./gradlew clean build` (Docker) | pass — 19 tests, 0 failures | 1 | `a48c278` |

## Gate

| Check | Command | Exit code | Result |
|-------|---------|-----------|--------|
| Format | `./gradlew spotlessApply` | 0 | no crash after pinning palantir-java-format to 2.102.0 |
| Format (check) | `./gradlew spotlessCheck` | 0 | pass |
| Lint | `./gradlew compileJava compileTestJava` | 0 | pass (Error Prone clean) |
| Tests | `./gradlew test` | 0 | 19 passed (ArchitectureTest 11, DatabaseMigrationIntegrationTest 5, SkyApplicationIntegrationTest 2, TestCodeArchitectureTest 1) |
| Build | `./gradlew build` | 0 | BUILD SUCCESSFUL |

## Changed files vs plan

| File | In plan |
|------|---------|
| `build.gradle.kts` | yes (S-2..S-5, S-16) |
| `compose.yaml` | yes (S-17, NEW) |
| `src/main/resources/application.yml` | yes (S-15) |
| `src/main/resources/db/migration/V1__create_user_table.sql` | yes (S-13, NEW) |
| `src/main/resources/db/migration/V2__create_user_external_project_table.sql` | yes (S-14, NEW) |
| `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java` | yes (S-6, NEW) |
| `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` | yes (S-7) |
| `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` | yes (S-8..S-12, NEW) |

## Deviations

| ID   | Step | What happened | Needed |
|------|------|---------------|--------|
| DV-1 | S-12 | `commentsEveryTableAndColumn` passes vacuously before migrations exist: it queries for tables/columns *missing* a comment, so an empty schema yields an empty result. It only becomes a real assertion once the migrations create the tables. The other four tests (T-2..T-5) fail red and prove the phase. Not a plan change. | none |
| DV-2 | S-18 | `spotlessApply` (and `spotlessCheck`) crash with `java.lang.NoSuchFieldError: Class com.sun.tools.javac.tree.JCTree$JCCompilationUnit does not have member field 'com.sun.tools.javac.tree.EndPosTable endPositions'` from `com.palantir.javaformat.java.Trees.getEndPosition`. Reproduced on JDK 27 and JDK 21.0.13.1, with and without `--add-exports` for the javac packages. Known upstream issue (palantir-java-format #1785, google-java-format #1396; JDK-8372948). Pre-existing: independent of T04's changes (it also crashes on the trivial new `TestcontainersConfiguration.java`). | Resolved by DV-3. |
| DV-3 | S-18 | The default palantir-java-format 2.103.0 (pulled by Spotless 8.12.0) crashes in the Gradle daemon on this machine's JDK, while 2.102.0 (and 2.98.0) work. Pinned `palantirJavaFormat("2.102.0")` in `build.gradle.kts`. This is a one-line version pin to the newest working release (2.103.0 is the latest on Maven Central and is broken). Authorized by the user ("Try a formatter version bump now"). No newer fixed version exists upstream yet (palantir-java-format #1786 still open). | none |

## Verification feedback resolution (pear-verify)

pear-verify returned `NO_GO` with blockers V-1 (format gate fails) and V-2 (build fails), plus notes V-3 (the `palantirJavaFormat("2.102.0")` pin) and V-4/V-5/V-6.

**Root cause.** `palantir-java-format` (every released version up to 2.103.0, the latest) crashes on JDK 24+ with `NoSuchFieldError: JCTree$JCCompilationUnit does not have member field '... EndPosTable endPositions'`. JDK-8372948 removed that internal javac field, and the upstream fix (palantir#1786) is still open, so no released palantir-java-format works on JDK 27. This machine's default `JAVA_HOME` was JDK 27 (mise `java = "latest"`), so the Gradle daemon ran on JDK 27 and the formatter crashed. The 2.102.0 pin (DV-3) does not fix JDK 27; the original P-4 gate was green only because it ran on JDK 21.

**User decision (verbatim).** "Keep palantir, and force the env to JDK 21, as it is the defined runtime in ADR and AGENTS.md. I have mise and SDK man installed in my setup, so we can use and configure those tools."

**Fix applied (environment only, no code change).**
- `mise install java@21` (Temurin 21.0.13.1).
- `~/.config/mise/config.toml`: `java = "latest"` -> `java = "21"`.
- sdkman `current` already points to JDK 21.

**Gate re-run on JDK 21.** `JAVA_HOME=<mise jdk 21> ./gradlew clean build` exits 0: `spotlessJavaCheck`, `compileJava`/`compileTestJava` (Error Prone) and all 19 tests pass.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation |
| 2 | P-1, P-2, P-3 implemented and verified; gate (P-4) blocked by pre-existing formatter incompatibility (DV-2). |
| 3 | Resolved the formatter blocker by pinning palantir-java-format to 2.102.0 (DV-3). Gate green: `spotlessCheck`, lint, 19 tests and `./gradlew build` all exit 0. |
| 4 | pear-verify `NO_GO` (V-1/V-2): the 2.102.0 pin does not fix JDK 27. Forced the environment to JDK 21 per the user's decision (mise config `java = "21"`). Gate re-run on JDK 21 passes. No code change. |
