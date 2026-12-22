---
task_id: T05
phase: implement
version: 1
based_on_plan_version: 1
status: complete
gate: pass
branch: feature/T05
base_commit: c287f704c615a31212a23676ef68634cc801bd2e
steps_total: 17
steps_done: 17
deviations: 0
created_at: 2026-12-20T19:43:54Z
model: deepseek-v4-pro
---

# Implement: T05 - Persistence layer

## Summary

Added the JPA persistence layer for `tb_user` and `tb_user_external_project`:
one entity and one Spring Data repository per table in `user.persistence` and
`externalproject.persistence`, the JPA configuration (`ddl-auto: validate`,
`open-in-view: false`), two new `ArchitectureTest` rules, entity unit tests,
repository slice tests against PostgreSQL in Testcontainers, and two fixture
builders. The full gate passed (formatter, linter, 45 tests). No deviations.

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-1 | done | none | Created branch `feature/T05` from `main` |
| S-2 | done | `build.gradle.kts` | Added `spring-boot-starter-data-jpa` |
| S-3 | done | `build.gradle.kts` | Added `spring-boot-starter-data-jpa-test` |
| S-4 | done | `src/main/resources/application.yml` | Added `spring.jpa` block |
| S-5 | done | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | `entitiesResideInPersistence` rule |
| S-6 | done | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | `apiDoesNotDependOnJakartaPersistence` rule |
| S-7 | done | `src/test/java/com/pereira_a/sky/fixtures/UserFixtures.java` (NEW) | |
| S-8 | done | `src/test/java/com/pereira_a/sky/user/persistence/UserEntityTest.java` (NEW) | T-6 asserts `user.equals(user)` to avoid Error Prone `SelfAssertion` |
| S-9 | done | `src/main/java/com/pereira_a/sky/user/persistence/UserEntity.java` (NEW) | |
| S-10 | done | `src/test/java/com/pereira_a/sky/fixtures/ExternalProjectFixtures.java` (NEW) | |
| S-11 | done | `src/test/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectEntityTest.java` (NEW) | T-13 asserts `project.equals(project)` (same reason as T-6) |
| S-12 | done | `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectEntity.java` (NEW) | |
| S-13 | done | `src/test/java/com/pereira_a/sky/user/persistence/UserRepositoryIntegrationTest.java` (NEW) | |
| S-14 | done | `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java` (NEW) | |
| S-15 | done | `src/test/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java` (NEW) | |
| S-16 | done | `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepository.java` (NEW) | |
| S-17 | done | none | `bootRun` log shows `Started SkyApplication`, no schema validation error |

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-3..T-9 `UserEntityTest` | `cannot find symbol: class UserEntity` | P-2 verify (7 passed) |
| T-10..T-14 `ExternalProjectEntityTest` | `cannot find symbol: class ExternalProjectEntity` | P-3 verify (5 passed) |
| T-15..T-21 `UserRepositoryIntegrationTest` | `cannot find symbol: class UserRepository` | P-4 verify (7 passed) |
| T-22..T-26 `ExternalProjectRepositoryIntegrationTest` | `cannot find symbol: class ExternalProjectRepository` | P-5 verify (5 passed) |
| T-1 `entitiesResideInPersistence` | n/a (passes vacuously with no `@Entity`, then with the entity in `..persistence..`) | P-2 verify |
| T-2 `apiDoesNotDependOnJakartaPersistence` | n/a (`..api..` empty; plan CAUTION marks this expected, not a deviation) | P-2 verify |

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `./gradlew test --tests "*SkyApplicationIntegrationTest" --tests "*DatabaseMigrationIntegrationTest"` | pass | 1 | `917d63e` |
| P-2 | `./gradlew test --tests "*UserEntityTest" --tests "*ArchitectureTest"` | pass | 1 | `9752803` |
| P-3 | `./gradlew test --tests "*ExternalProjectEntityTest" --tests "*ArchitectureTest"` | pass | 1 | `8b12bbf` |
| P-4 | `./gradlew test --tests "*UserRepositoryIntegrationTest"` | pass | 1 | `ffbe99f` |
| P-5 | `./gradlew test --tests "*ExternalProjectRepositoryIntegrationTest"` | pass | 1 | `94f6527` |
| P-6 | `timeout 180 ./gradlew bootRun` then `./gradlew build` | pass | 1 | none (formatting commit `42e1b79` added in gate) |

## Gate

| Check | Command | Exit code | Result |
|-------|---------|-----------|--------|
| Format | `./gradlew spotlessApply` | 0 | no changes (already formatted) |
| Lint | `./gradlew compileJava compileTestJava` | 0 | no issues (Error Prone clean) |
| Tests | `./gradlew test --rerun-tasks` | 0 | 45 passed |

Baseline before any change: `./gradlew test --rerun-tasks` exit 0, 19 passed.

## Changed files vs plan

| File | In plan |
|------|---------|
| `build.gradle.kts` | yes (S-2, S-3) |
| `src/main/resources/application.yml` | yes (S-4) |
| `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | yes (S-5, S-6) |
| `src/test/java/com/pereira_a/sky/fixtures/UserFixtures.java` | yes (S-7, NEW) |
| `src/test/java/com/pereira_a/sky/user/persistence/UserEntityTest.java` | yes (S-8, NEW) |
| `src/main/java/com/pereira_a/sky/user/persistence/UserEntity.java` | yes (S-9, NEW) |
| `src/test/java/com/pereira_a/sky/fixtures/ExternalProjectFixtures.java` | yes (S-10, NEW) |
| `src/test/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectEntityTest.java` | yes (S-11, NEW) |
| `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectEntity.java` | yes (S-12, NEW) |
| `src/test/java/com/pereira_a/sky/user/persistence/UserRepositoryIntegrationTest.java` | yes (S-13, NEW) |
| `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java` | yes (S-14, NEW) |
| `src/test/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java` | yes (S-15, NEW) |
| `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepository.java` | yes (S-16, NEW) |

## Deviations

| ID   | Step | What happened | Needed |
|------|------|---------------|--------|
| none | | | |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation |
