---
task_id: T05
phase: verify
version: 1
based_on_plan_version: 1
based_on_implement_version: 1
status: complete
verdict: GO
skipped_by:
skip_reason:
blockers: 0
notes: 3
verified_commit: 42e1b79693735b7bf25c75d4f09e9052817d8c4b
created_at: 2026-12-20T20:43:01Z
model: claude-opus-5-5
---

# Verify: T05 - Persistence layer

## Summary

GO. Both entities, both repositories, the JPA configuration and the two ArchUnit rules match the task, the approved plan and every research constraint. I re-ran the gate myself (format check, lint and 45 tests): it passed. `./gradlew build` exits 0, and `bootRun` starts with Hibernate schema validation passing. The three findings are notes only: an inconsistent gate record in `implement.md`, a test that uses another feature's repository (the plan asked for this), and the PR part of AC-6, which `pear-pr` still has to do.

All source paths are relative to the repository root. `main/` means `src/main/java/com/pereira_a/sky/` and `test/` means `src/test/java/com/pereira_a/sky/`.

## Gate (re-run)

| Check | Command | Exit code | Result | Matches implement.md |
|-------|---------|-----------|--------|----------------------|
| Format | `./gradlew spotlessCheck --rerun-tasks` | 0 | no violations | yes (implement ran `spotlessApply`; see V-1) |
| Lint | `./gradlew compileJava compileTestJava --rerun-tasks` | 0 | Error Prone clean, 0 warnings | yes |
| Tests | `./gradlew test --rerun-tasks` | 0 | 45 passed, 0 failed, 0 skipped (8 classes) | yes (45 passed) |
| Build (AC-1) | `./gradlew build` | 0 | BUILD SUCCESSFUL | yes |
| Startup (AC-3) | `timeout 120 ./gradlew bootRun` | 124 (killed by timeout after startup, as expected) | Flyway "Successfully validated 2 migrations", Hibernate ORM 7.4.18 initialised, `Started SkyApplication in 2.91 seconds`, no `SchemaManagementException` | yes |

Environment: JDK 21.0.13.1 (mise), Docker running. Test results per class: ArchitectureTest 13, TestCodeArchitectureTest 1, DatabaseMigrationIntegrationTest 5, SkyApplicationIntegrationTest 2, UserEntityTest 7, ExternalProjectEntityTest 5, UserRepositoryIntegrationTest 7, ExternalProjectRepositoryIntegrationTest 5.

## Acceptance criteria

| AC   | Verdict | Test | Code | Notes |
|------|---------|------|------|-------|
| AC-1 | met | `./gradlew build` exit 0 (re-run); all 45 tests pass | `build.gradle.kts:27`, `build.gradle.kts:40` | |
| AC-2 | met | `ArchitectureTest.entitiesResideInPersistence`, `ArchitectureTest.apiDoesNotDependOnJakartaPersistence` (13/13 rules pass) | `test/ArchitectureTest.java:108`, `test/ArchitectureTest.java:112` | The entity rule has no `allowEmptyShould`, so it checks the two entities. The `..api..` rule has `allowEmptyShould(true)` because `..api..` is still empty, as the plan says (R-5). |
| AC-3 | met | `bootRun` log: `Started SkyApplication`, no schema validation error; `SkyApplicationIntegrationTest` (2 pass) loads the full context with `ddl-auto: validate` | `src/main/resources/application.yml:9-10`, `main/user/persistence/UserEntity.java:19-44`, `main/externalproject/persistence/ExternalProjectEntity.java:17-32` | Column names, nullability and lengths match V1 and V2 exactly. |
| AC-4 | met | `UserRepositoryIntegrationTest` (7 pass) and `ExternalProjectRepositoryIntegrationTest` (5 pass) | `main/user/persistence/UserRepository.java:10-14`, `main/externalproject/persistence/ExternalProjectRepository.java:9` | See the AC-4 breakdown below. |
| AC-5 | met | `UserEntityTest` (7 pass), `ExternalProjectEntityTest` (5 pass) | `main/user/persistence/UserEntity.java:52-70`, `main/externalproject/persistence/ExternalProjectEntity.java:40-58` | Same id equals: `equals_withSameId_isTrue`. Equals only itself without an id: `equals_withoutId_isFalseForOtherInstance` plus `equals_withoutId_isTrueForSameInstance`. Stable hash: `hashCode_afterIdAssigned_isUnchanged`. No password hash: `toString_excludesPasswordHash` uses the distinct value `secret-hash`. |
| AC-6 | met (for this phase) | `git branch --show-current` = `feature/T05`; 6 commits, all Conventional Commits, subjects 45 to 60 characters | `git log c287f70..HEAD` | The draft PR and the "Notes for reviewers" dependency list belong to `pear-pr`, as plan Traceability assigns them. See V-3. |

AC-4 breakdown (every test reads the behaviour back, it does not only run the code):

| AC-4 bullet | Test | Evidence |
|-------------|------|----------|
| found by username and by email in a different case | `findByUsername_withDifferentCase_returnsUser`, `findByEmail_withDifferentCase_returnsUser` | `test/user/persistence/UserRepositoryIntegrationTest.java:30-49`: saves, clears the persistence context, looks up `ALICE` and `Alice@Example.COM`, and compares ids |
| case-only duplicate email or username is rejected and the index is named | `..._isRejectedByUniqueEmailIndex`, `..._isRejectedByUniqueUsernameIndex` | `UserRepositoryIntegrationTest.java:52-73`: `DataIntegrityViolationException` with the message containing `uk_tb_user_email` / `uk_tb_user_username`; the other field differs, so only the named index can fire |
| version starts at 0, increases, a stale update fails | `saveAndFlush_newUser_startsVersionAtZero`, `saveAndFlush_afterChange_incrementsVersion`, `saveAndFlush_withStaleVersion_throwsOptimisticLockingFailure` | `UserRepositoryIntegrationTest.java:76-110`: version `0L`, then `1L`; the detached stale copy fails with `OptimisticLockingFailureException` |
| same `externalId` twice for one user is rejected; two users can each add it | `..._isRejectedByUniqueConstraint`, `..._savesBoth` | `test/externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java:37-73`: the message contains `uk_tb_user_external_project_user_id_external_id`; both ids are non-null |
| a project for a missing user is rejected by the FK | `saveAndFlush_forMissingUser_isRejectedByForeignKey` | `ExternalProjectRepositoryIntegrationTest.java:76-82`: the message contains `fk_tb_user_external_project_tb_user` |
| listing returns only the user's projects, ordered | `findByUserIdOrderByExternalIdAsc_returnsOnlyUserProjectsInExternalIdOrder` | `ExternalProjectRepositoryIntegrationTest.java:85-116`: inserts out of order plus another user's project; `containsExactly("a-project", "b-project", "c-project")` |
| deleting a user deletes their projects | `deleteUser_deletesUserExternalProjects` | `ExternalProjectRepositoryIntegrationTest.java:119-138`: deletes and flushes the user, clears the context, then `findById` is empty for both projects (database `ON DELETE CASCADE`) |

## Plan adherence

- **Steps:** all 17 done. S-1 to S-16 match the code. I confirmed S-17 by running `bootRun` myself. DR-1 (Conventional Commit messages) and DR-2 (`UserEntity.toString()` has only `id`, `username` and `version`: `UserEntity.java:68-70`) are applied.
- **Unplanned files:** none. The 13 changed files are exactly the files in plan steps S-2 to S-16. Commit `42e1b79` (spotless formatting) changes only planned files.
- **Do not change items:** untouched. V1/V2 migrations, `TestcontainersConfiguration.java`, `DatabaseMigrationIntegrationTest.java`, `TestCodeArchitectureTest.java`, `compose.yaml` and the `spring-boot-starter-test` line are not in the diff. `ArchitectureTest.java` has only additions (the diff removes 0 lines), so the existing rules and their `allowEmptyShould(true)` stay the same.
- **Off-limits paths:** untouched. The diff has no files in `db/migration/`, `docs/decisions/`, `docs/tasks/`, `gradle/wrapper/`, `lombok.config` or `AGENTS.md`.

## Constraints

| ID  | Verdict | Evidence |
|-----|---------|----------|
| C-1 | honored | All 11 new source files are `.java`; the only Kotlin change is `build.gradle.kts:27,40` |
| C-2 | honored | Entities and repositories are in `user.persistence` and `externalproject.persistence` and import no `api` classes; the `featureLayers` rule passes |
| C-3 | honored | `test/ArchitectureTest.java:108-119`; both rules pass |
| C-4 | honored | `UserEntity.java:21-43` matches `V1__create_user_table.sql:2-7` (lengths 200/50/255/120, `name` nullable); `ExternalProjectEntity.java:19-31` matches `V2__create_user_external_project_table.sql:2-5`; `bootRun` validation passes |
| C-5 | honored | Class-level `@Getter` and `@NoArgsConstructor(access = PROTECTED)` on both entities; `@Setter` only on `email`, `passwordHash`, `name` (`UserEntity.java:26,33,37`); no setter on any field of `ExternalProjectEntity` or on any id |
| C-6 | honored | `ExternalProjectEntity.java:24-25`: `Long userId` is a plain `@Column`; neither entity has an association or collection |
| C-7 | honored | `@GeneratedValue(strategy = GenerationType.IDENTITY)` at `UserEntity.java:22` and `ExternalProjectEntity.java:20`; no composite key class |
| C-8 | honored | `@Version Long version` only at `UserEntity.java:41-43`; `ExternalProjectEntity` has no version field |
| C-9 | honored | Id-based `equals`, constant `Class.hashCode()` hash, and a `toString()` without the hash or associations at `UserEntity.java:52-70` and `ExternalProjectEntity.java:40-58` |
| C-10 | honored | `UserRepository.java:10,13`: JPQL `lower(...)` on both sides; no `IgnoreCase` |
| C-11 | honored | `application.yml:9-10` |
| C-12 | honored | `git diff --stat` has no file under `src/main/resources/db/migration/` |
| C-13 | honored | Both repository tests are `@DataJpaTest @Import(TestcontainersConfiguration.class)` (`UserRepositoryIntegrationTest.java:16-17`, `ExternalProjectRepositoryIntegrationTest.java:19-20`); no H2 and no mocks |
| C-14 | honored | `test/fixtures/UserFixtures.java`, `test/fixtures/ExternalProjectFixtures.java` |
| C-15 | honored | Only `org.assertj.core.api.Assertions` is imported; `TestCodeArchitectureTest` passes |
| C-16 | honored | `build.gradle.kts:40`; import `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest` at `UserRepositoryIntegrationTest.java:10` and `ExternalProjectRepositoryIntegrationTest.java:14` |

## Weakened checks

None found. The diff removes 0 lines. It has no `@Disabled`, no `@SuppressWarnings`, and no changes to CI or the build configuration other than the two planned dependencies. The only `allowEmptyShould(true)` is on the new `..api..` rule. The plan prescribes it (S-6) and a comment explains it (`ArchitectureTest.java:118`).

## Conventions

None found. The diff has no `TODO`, `FIXME`, `System.out` or commented-out code. Lombok uses only allowed annotations. The entities write `equals`, `hashCode` and `toString` by hand. Test names and locations follow `AGENTS.md`: `<Class>Test` for unit tests, `<Class>IntegrationTest` for repository slices, and `fixtures/<Entity>Fixtures`. All commit subjects are Conventional Commits, in the imperative and 72 characters or fewer. Implement step notes S-8 and S-11 record why T-6 and T-13 use `assertThat(x.equals(x)).isTrue()` (Error Prone `SelfAssertion`).

## Findings

| ID  | Severity | Finding | Evidence | Returns to |
|-----|----------|---------|----------|------------|
| V-1 | note | `implement.md` contradicts itself. The Gate table says `spotlessApply` made "no changes (already formatted)", but the P-6 row and commit `42e1b79` record a formatting commit on 5 files. The final code is formatted (my `spotlessCheck` exits 0), so this affects only the record. | `implement.md` Gate table vs. `git show --stat 42e1b79` | pear-implement |
| V-2 | note | `ExternalProjectRepositoryIntegrationTest` uses `UserRepository` from the `user` feature to create parent rows for the FK. `AGENTS.md` says a feature never uses another feature's repositories. That rule targets production code (`ArchitectureTest` excludes tests), and plan S-15 asks for this, so it is not a violation. | `test/externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java:10,29` | pear-implement (no action needed) |
| V-3 | note | The draft PR, the filled template and the two new dependencies (`spring-boot-starter-data-jpa`, `spring-boot-starter-data-jpa-test`) under "Notes for reviewers" are not done yet. Plan Traceability gives them to `pear-pr`. | `build.gradle.kts:27,40`; plan Traceability, AC-6 | pear-pr |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial verification |
