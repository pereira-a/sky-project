---
task_id: T11
phase: verify
version: 3
based_on_plan_version: 2
based_on_implement_version: 1
status: complete
verdict: GO
skipped_by:
skip_reason:
blockers: 0
notes: 5
verified_commit: b2f7fdf
created_at: 2026-12-22T02:25:10Z
model: claude-opus-5-5
---

# Verify: T11 - Add external project

## Summary

GO. The code is correct and the gate passes: format, lint, 230 tests and `./gradlew build` all exit 0. AC-2, AC-3, AC-5, AC-6 and AC-7 are met and every constraint is honored. AC-4 is partly met: the task asks for endpoint slice tests for an unknown field, malformed JSON and `415`, and plan v2 (DR-3) dropped them to follow ADR-009. The user, as task owner, overruled AC-4 in favor of ADR-009 in the verify chat, so V-1 is a note, not a blocker.

## Gate (re-run)

| Check | Command | Exit code | Result | Matches implement.md |
|-------|---------|-----------|--------|----------------------|
| Format | `mise exec -- ./gradlew spotlessCheck` | 0 | no issues | yes (implement ran `spotlessApply` in write mode, no changes) |
| Lint | `mise exec -- ./gradlew compileJava compileTestJava --rerun-tasks` | 0 | no Error Prone warnings (`-Werror`) | yes |
| Tests | `mise exec -- ./gradlew test --rerun-tasks` | 0 | 230 tests, 0 failures, 0 errors, 0 skipped (from `build/test-results/test/*.xml`) | yes (230) |
| Build (AC-1) | `mise exec -- ./gradlew build` | 0 | BUILD SUCCESSFUL | yes |

Per class: `CallerTest` 9, `UserServiceTest` 24, `ExternalProjectServiceTest` 11, `ExternalProjectControllerTest` 16, `AddExternalProjectIntegrationTest` 10, `ArchitectureTest` 15, `OpenApiSpecIntegrationTest` 2, `OpenApiConventionsTest` 5, all passing.

## Acceptance criteria

| AC   | Verdict | Test | Code | Notes |
|------|---------|------|------|-------|
| AC-1 | met | `./gradlew build` exit 0; `ArchitectureTest` (15), `OpenApiSpecIntegrationTest` (2), `OpenApiConventionsTest` (5) pass | whole diff | Re-run in this session with Docker. |
| AC-2 | met | `CallerTest.isSelf_withSameUsernameInAnyCase_returnsTrue` (`CallerTest.java:35`), `isSelf_withAnotherUsername_returnsFalse` (`:42`), `isSelf_asAdmin_returnsFalse` (`:50`) pass | `src/main/java/com/pereira_a/sky/common/security/Caller.java:20-22` | Admin case tests the admin username and `alice`. |
| AC-3 | met | `ExternalProjectServiceTest.java:50` (owner, 3 casings; captures saved entity), `:69` (other user, `verifyNoInteractions`), `:82` (unknown username, no save), `:97` (admin `Caller`, no interactions), `:110` (unique → `ExternalProjectAlreadyExistsException`, cause kept), `:127` (FK → `UserNotFoundException`, cause kept), `:144` and `:159` (other violations rethrown with `isSameAs`). All pass. `UserServiceTest.java:201,211` cover `getUserId`. | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java:36-67`; `src/main/java/com/pereira_a/sky/user/service/UserService.java:72-76` | |
| AC-4 | partial | Present and passing: `ExternalProjectControllerTest.java:57` (201, `Location`, body keys only `externalId`, `name`), `:74` (percent-encoded `Location`), `:124` (8 invalid-field cases, one `errors` entry each), `:145` (401), `:158` (403 admin), `:172` (404 `#user-not-found`), `:188` (409 `#external-project-already-exists`). Missing: unknown field `400`, malformed JSON `400`, non-JSON `415`. | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java:58-74`; `AddExternalProjectRequest.java:12-24` | Gap from plan v2 DR-3 (approved by the user). The generic behavior has tests only in `GlobalExceptionHandlerTest.java:131,205`, which use the test controller, not this endpoint. See V-1. |
| AC-5 | met | `AddExternalProjectIntegrationTest.java:55` (row stored with `alice`'s id), `:77` (admin 403 for `alice`, `nobody`, admin username, count 0), `:92` (201 then 409 with type), `:107` (two users, same `externalId`), `:119` (case differs → 2 rows), `:143` (other user vs unknown: same `type`, `title`, `detail`, count 0), `:170` (401, count 0), `:187` (concurrent: 201 and 409 in any order). All pass against PostgreSQL in Testcontainers. | `SecurityConfiguration.java:35-36`; `ExternalProjectService.java:37-47` | |
| AC-6 | met | `OpenApiSpecIntegrationTest` passes (committed file matches the code) | `git diff a46a6b3..HEAD -- docs/api/openapi.yaml`: +91, 0 deletions; only the `External projects` tag, the `post` on `/api/v1/users/{username}/external-projects`, and the `AddExternalProjectRequest` and `ExternalProjectResponse` schemas | The `external-project-already-exists` reference is in the operation description. The shared `Conflict` response is reused. |
| AC-7 | met | documentation check | `docs/api/problems.md:25` | |
| AC-8 | met (for this phase) | `git branch --show-current` → `feature/T11`; 6 commits in `a46a6b3..b2f7fdf`, all Conventional Commits, 53–68 characters, imperative | `git log a46a6b3..HEAD` | The plan gives the draft PR to `pear-pr`. See V-4. |

## Plan adherence

- **Steps:** all 22 steps done. The diff matches S-1 to S-22. T-19, T-20 and T-25 are not there, as plan v2 (DR-3) says.
- **Unplanned files:** none. The 20 changed files in `git diff --name-only a46a6b3..HEAD` are the same as the plan file list and the "Changed files vs plan" table in `implement.md`.
- **Do not change items:** untouched. `SecurityConfiguration` only adds the new rule (`SecurityConfiguration.java:35-36`), and the diff has 0 deletions. `Caller.canAccess`, `UserService.getUser/deleteUser/createUser`, `GlobalExceptionHandler`, `OpenApiConfiguration`, `ProblemDetailResponseWriter`, the entity, the repository, the `user-not-found` row, `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest` do not change.
- **Off-limits paths:** untouched. `git diff --name-only a46a6b3..HEAD | grep -E 'migration|decisions|tasks|lombok.config|AGENTS.md|gradle/wrapper|build.gradle|\.github'` finds nothing. `.pi-token-usage.json` is not committed.

## Constraints

| ID  | Verdict | Evidence |
|-----|---------|----------|
| C-1 | honored | `SecurityConfiguration.java:35-36` `POST /api/v1/users/*/external-projects` `hasRole("USER")`, before `anyRequest()`; `ExternalProjectControllerTest.java:158`; `AddExternalProjectIntegrationTest.java:77` |
| C-2 | honored | `ExternalProjectService.java:37-39` `isSelf` check before any lookup; `ExternalProjectServiceTest.java:69,97` with `verifyNoInteractions` |
| C-3 | honored | Reuses `UserNotFoundException` (fixed detail); `AddExternalProjectIntegrationTest.java:143` compares the bodies |
| C-4 | honored | `Caller.java:20-22` uses the `admin` flag. `src/main` has no comparison with the admin username in the diff. |
| C-5 | honored | Controller: validation, one service call, mapping (`ExternalProjectController.java:67-73`); `@Transactional` only in services (`ExternalProjectService.java:35`, `UserService.java:73`); DTOs are records; response has only `externalId`, `name` (`ExternalProjectControllerTest.java:57` `containsOnlyKeys`) |
| C-6 | honored | `ExternalProjectService` imports `user.service.UserService` and `UserNotFoundException` only; `ArchitectureTest` 15/15 pass |
| C-7 | honored | Exceptions in `externalproject.service`; swagger annotations only in `externalproject.api`; `ArchitectureTest` passes |
| C-8 | honored | `ExternalProjectService.java:50-67` translates by constraint name, rethrows others; no migration in diff; `AddExternalProjectIntegrationTest.java:92,187` |
| C-9 | honored | `externalId` stored as given (`ExternalProjectService.java:41`); `AddExternalProjectIntegrationTest.java:107,119` |
| C-10 | honored | `AddExternalProjectRequest.java:17-23` `@NotBlank @Size(max=200/120)`; `ExternalProjectControllerTest.java:124` 8 cases |
| C-11 | honored | Problem body asserted with `type`, `title`, `detail`, `instance` (`ExternalProjectControllerTest.java:172,188`); detail has no input or constraint name (`ExternalProjectAlreadyExistsException.java:13`) |
| C-12 | honored | Tag, `operationId`, summary, description, all statuses, the documented path param and fields (`ExternalProjectController.java:27-66`); spec regenerated; `OpenApiConventionsTest` and `OpenApiSpecIntegrationTest` pass |
| C-13 | honored | Slice tests cover success, each own validation rule, each domain error and role rules (401, 403 admin); integration tests use real Basic authentication. The tests use AssertJ only and have no loops. Fixtures are in `fixtures/`. |
| C-14 | honored | `AddExternalProjectIntegrationTest.java:31-52`: `@SpringBootTest(RANDOM_PORT)`, Testcontainers, truncate in `setUp`, no `@MockitoBean`, `AdminFixtures` properties |
| C-15 | honored | `spotlessCheck` and `compileJava compileTestJava` exit 0; no `@SuppressWarnings` in the diff |
| C-16 | honored | No log statements in the diff. No new dependencies (`build.gradle.kts` did not change). |
| C-17 | honored | No migration or ADR files in the diff. The admin-behavior tension with ADR-006 is recorded in plan DR-4 (see V-2). |
| C-18 | honored | Path value is passed through unvalidated (`ExternalProjectControllerTest.java:90`); case-insensitive via `isSelf` and `findByUsername` (`ExternalProjectServiceTest.java:50`) |
| C-19 | honored | Branch `feature/T11`; commit subjects ≤ 68 chars, `<type>(<scope>): <summary>` |

## Weakened checks

None found. The diff has 0 deleted lines (`git diff --stat a46a6b3..HEAD`: 1093 insertions, 0 deletions). There are no `@Disabled` tests and no `@SuppressWarnings`. CI, `build.gradle.kts` and `lombok.config` do not change.

## Conventions

None found. `git diff a46a6b3..HEAD | grep -E '^\+.*(TODO|FIXME|System\.out|printStackTrace|@Disabled|SuppressWarnings)'` finds nothing. The code uses constructor injection and only the allowed Lombok annotations (`@RequiredArgsConstructor`). Test files follow the naming and location rules (`*Test`, `*IntegrationTest`, `fixtures/*Fixtures`).

## Findings

| ID  | Severity | Finding | Evidence | Returns to |
|-----|----------|---------|----------|------------|
| V-1 | note | AC-4 is only partly met. The task asks for slice tests for an unknown field `400`, malformed JSON `400` and a non-JSON body `415` on this endpoint, and none exist. Plan v2 DR-3 dropped them to follow ADR-009, and the user approved this. The AC in the task did not change. Verify v2: the user overruled AC-4 in favor of ADR-009 in the verify chat ("I overruled the AC taking preference by the ADR. No need to block."), so this is an accepted gap. | `ExternalProjectControllerTest.java` (no such tests); `plan.md` DR-3, T-19, T-20, T-25; `ingest.md` AC-4 | pear-pr (state the AC-4 gap in "Notes for reviewers") |
| V-2 | note | The service refuses the admin (`isSelf`), as the task says. ADR-006 says that, for `{username}` paths a regular user may call, the service accepts "the admin, or the user whose username matches". The tension is recorded and approved in plan DR-4. A superseding ADR is advisable, and the PR must state it. | `ExternalProjectService.java:37`; `docs/decisions/ADR-006 - Authentication and authorization.md:83` | pear-pr (state in PR notes) |
| V-3 | note | The spec shows `minLength: 0` for `externalId` and `name`, but the descriptions say "1 to 200" and "1 to 120 characters". This is accepted in DR-1, and `@NotBlank` enforces the minimum. | `docs/api/openapi.yaml` `AddExternalProjectRequest` (`maxLength: 200`, `minLength: 0`); `AddExternalProjectRequest.java:17-23` | none |
| V-4 | note | The draft PR part of AC-8 is not done yet. The plan gives it to `pear-pr`. | `plan.md` P-7 closing note | pear-pr |
| V-5 | note | The `user-not-found` row says "...and the caller is not the admin". For this endpoint the admin gets `403`, so this text does not apply. The plan keeps the row as it is. | `docs/api/problems.md:26` | none |
| V-6 | resolved | The untracked file `.pi-token-usage.json` was in the working tree. Verify v3: the user deleted it, and `git status --short` is now empty. | `git status --short` | none |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial verification |
| 2 | User feedback, verbatim: "V-1: I overruled the AC taking preference by the ADR. No need to block. Move on." Reclassified V-1 from blocker to note. Verdict changed from NO_GO to GO. No re-run of the gate; `verified_commit` unchanged (`b2f7fdf`). |
| 3 | User deleted `.pi-token-usage.json`. `git status --short` is empty and HEAD is still `b2f7fdf`. V-6 is resolved. No other change. |
