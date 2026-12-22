---
task_id: T10
phase: verify
version: 1
based_on_plan_version: 1
based_on_implement_version: 1
status: complete
verdict: GO
skipped_by:
skip_reason:
blockers: 0
notes: 4
verified_commit: 7841c58
created_at: 2026-12-22T00:58:22Z
model: claude-opus-5-5
---

# Verify: T10 - Delete user

## Summary

GO. `DELETE /api/v1/users/{username}` is admin-only in the filter chain, deletes the user in one
transaction and relies on the existing `on delete cascade` for external projects. Every AC has a
passing test that checks the behavior. The re-run gate matches `implement.md` (183 tests, 0
failures). The diff is additive only (348 insertions, 0 deletions), stays inside the plan and
touches no off-limits path. Four notes, no blockers.

## Gate (re-run)

| Check | Command | Exit code | Result | Matches implement.md |
|-------|---------|-----------|--------|----------------------|
| Format | `mise exec -- ./gradlew spotlessCheck` | 0 | no issues | yes |
| Lint | `mise exec -- ./gradlew compileJava compileTestJava --rerun-tasks` | 0 | Error Prone clean, 3 tasks executed | yes |
| Build and tests | `mise exec -- ./gradlew cleanTest build` | 0 | BUILD SUCCESSFUL, 183 tests, 0 failures, 0 errors, 0 skipped (from `build/test-results/test/*.xml`) | yes |

Environment: `mise current java` = `21.0.13.1+2.0.LTS`, Docker running.
Per class: `DeleteUserIntegrationTest` 9/0, `UserControllerTest` 29/0, `UserServiceTest` 20/0,
`ArchitectureTest` 15/0, `OpenApiSpecIntegrationTest` 2/0, `OpenApiConventionsTest` 5/0.

## Acceptance criteria

| AC   | Verdict | Test | Code | Notes |
|------|---------|------|------|-------|
| AC-1 | met | `./gradlew cleanTest build` exit 0, including `ArchitectureTest` (15), `OpenApiSpecIntegrationTest` (2), `OpenApiConventionsTest` (5) | all changed files | Re-run in this session. |
| AC-2 | met | `UserServiceTest.deleteUser_withUsernameInAnyCase_deletesUser` (`UserServiceTest.java:172`, `alice`/`ALICE`/`Alice`, verifies `delete(user)` with the found entity); `deleteUser_withUnknownUsername_throwsUserNotFoundAndDeletesNothing` (`:182`, `isExactlyInstanceOf(UserNotFoundException)` and `verify(..., never()).delete(any())`) | `src/main/java/com/pereira_a/sky/user/service/UserService.java:73-77` | See V-3 on how letter case is covered. |
| AC-3 | met | `UserControllerTest.deleteUser_asAdmin_returns204WithEmptyBody` (`:225`), `deleteUser_passesPathUsernameToService` (`:233`), `deleteUser_whenUserNotFound_returns404UserNotFound` (`:241`, asserts `type` `#user-not-found`, title, status, detail, instance), `deleteUser_withoutCredentials_returns401` (`:256`), `deleteUser_asRegularUser_returns403` (`:266`, `about:blank`, `verifyNoInteractions`) | `UserController.java:81-101`, `SecurityConfiguration.java:33-34` | Slice imports the real `SecurityConfiguration` (`UserControllerTest.java:43`). |
| AC-4 | met | `DeleteUserIntegrationTest`: `admin_deletesUser_andLaterGetReturns404` (`:45`), `deletedUser_credentialsGet401` (`:63`), `deleteUser_removesOwnExternalProjects_andKeepsOtherUsersProjects` (`:73`), `regularUser_gets403_andNoUserIsDeleted` [alice, bob, nobody] (`:92`, asserts `countUsers() == 2`), `deleteSameUserTwice_returns204Then404` (`:107`), `adminUsername_returns404` (`:123`), `deleteUser_withoutCredentials_returns401_andDeletesNothing` (`:133`) | `SecurityConfiguration.java:33-34`, `UserService.java:73-77`, `V2__create_user_external_project_table.sql:8` (`on delete cascade`) | Real HTTP (`RANDOM_PORT`, `RestTestClient`), real Basic auth, Testcontainers. See V-1. |
| AC-5 | met | `git diff 504bbff..HEAD -- docs/api/openapi.yaml`: +29 lines, only `delete:` under `/api/v1/users/{username}` (`docs/api/openapi.yaml:60`), references existing response components only; `OpenApiSpecIntegrationTest` passes | `docs/api/openapi.yaml:60-88` | No component changed (A-1). |
| AC-6 | met | `git branch --show-current` = `feature/T10`; `git log 504bbff..HEAD` shows 4 Conventional Commits with scope `user`, subjects 35-48 chars | n/a | Draft PR is `pear-pr`'s step (plan P-6). See V-2, V-4. |

## Plan adherence

- **Steps:** all 17 done. Code matches S-4, S-7, S-8/S-9 step details exactly; tests match T-1 to T-14.
- **Unplanned files:** none. The 7 changed files are all in the plan.
- **Do not change items:** untouched. `SecurityConfiguration` only gains the `DELETE` rule (2 added lines, `POST`/`GET` rules unchanged); `docs/api/problems.md`, `UserNotFoundException`, `GlobalExceptionHandler`, `OpenApiConfiguration`, `getUser`/`createUser`, `GlobalExceptionHandlerTest`, `AuthenticationIntegrationTest`, `ExternalProjectEntity`/`Repository` not in the diff. `.pi-token-usage.json` is untracked, not committed.
- **Off-limits paths:** untouched (`git diff --name-only 504bbff..HEAD` has no match for migrations, `docs/decisions`, `docs/tasks`, `gradle/`, `lombok.config`, `AGENTS.md`, `build.gradle.kts`, `.github`).

## Constraints

| ID  | Verdict | Evidence |
|-----|---------|----------|
| C-1 | honored | `.anyRequest().authenticated()` stays last (`SecurityConfiguration.java:35-36`); `DeleteUserIntegrationTest:133` gets `401`. |
| C-2 | honored | `requestMatchers(HttpMethod.DELETE, "/api/v1/users/**").hasRole("ADMIN")` (`SecurityConfiguration.java:33-34`); `403` `about:blank` for own, other and unknown username (`DeleteUserIntegrationTest:92`). |
| C-3 | honored | `deleteUser(String username)` takes no `Caller` (`UserService.java:74`); rule enforced in the filter chain. |
| C-4 | honored | No comparison with the admin username in the diff; admin path returns `404` via empty lookup (`DeleteUserIntegrationTest:123`). |
| C-5 | honored | Deleted user gets `401` through the existing `SkyUserDetailsService` lookup (`DeleteUserIntegrationTest:63`). |
| C-6 | honored | No change to `AuthenticationIntegrationTest`; slice and integration test only `401` without credentials. |
| C-7 | honored | Reuses `UserNotFoundException` (`UserService.java:75`); slice asserts full `ProblemDetail` with `#user-not-found` (`UserControllerTest.java:241`). |
| C-8 | honored | `ResponseEntity.noContent().build()` (`UserController.java:100`); body empty asserted in slice (`:225`) and integration (`:45`). |
| C-9 | honored | Uses existing case-insensitive `UserRepository.findByUsername` (`UserService.java:75`). |
| C-10 | honored | Tag inherited from class, `operationId`, summary, description with who can call, statuses, `@Parameter` (`UserController.java:81-98`); swagger annotations only in `user.api`; `ArchitectureTest` passes. |
| C-11 | honored | Spec regenerated; `OpenApiSpecIntegrationTest` passes against the committed file. |
| C-12 | honored | Documents `401`; 4xx/5xx use shared problem responses; `OpenApiConventionsTest` 5/0. |
| C-13 | honored | Controller calls one service method, no logic (`UserController.java:99-100`); `@Transactional` on the service method (`UserService.java:73`). |
| C-14 | honored | No import of `externalproject` in the diff; integration test seeds with `JdbcClient` SQL (`DeleteUserIntegrationTest.java:172-182`); `ArchitectureTest` passes. |
| C-15 | honored | No association or project deletion code; cascade in `V2__create_user_external_project_table.sql:8`; proven by `DeleteUserIntegrationTest:73`. |
| C-16 | honored | No migration in the diff. |
| C-17 | honored | Mockito unit tests, `@WebMvcTest` with real security, `@SpringBootTest(RANDOM_PORT)` + `RestTestClient` + truncate in `@BeforeEach` (`DeleteUserIntegrationTest.java:21-42`), no mocks in the integration test. |
| C-18 | honored | `UserFixtures`, `CreateUserRequestFixtures`, `AdminFixtures` used; Testcontainers PostgreSQL, no H2. |
| C-19 | honored | `403`/`401` `about:blank`, `404` domain type, `instance` is the request path (`UserControllerTest.java:251,270`). |
| C-20 | honored | Branch `feature/T10`, Conventional Commits; draft PR follows in `pear-pr`. |
| C-21 | honored | No ADR changed in the diff. |

## Weakened checks

None found. The diff has 0 deleted lines (`git diff --stat 504bbff..HEAD`: 348 insertions). No `@Disabled`,
`@SuppressWarnings`, removed assertions, or CI/build configuration changes.

## Conventions

None found. Test names and locations follow `AGENTS.md` (`UserServiceTest`, `UserControllerTest`,
`DeleteUserIntegrationTest` in the same packages). AssertJ only, constructor injection, Javadoc on the
public service method. No `TODO`, `FIXME`, `System.out` or commented-out code in the added lines.

## Findings

| ID  | Severity | Finding | Evidence | Returns to |
|-----|----------|---------|----------|------------|
| V-1 | note | The external-project test does not assert that `alice` has 2 projects before the delete. If the seed insert matched no row, `countExternalProjects(aliceId)).isZero()` would still pass. The `bob` count of 1 shows that the seed SQL works, so the risk is low. | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java:76-88` | pear-implement (optional) |
| V-2 | note | S-17 describes one commit. The branch has 4 commits (one per phase plus `7841c58`). `implement.md` records this, and the squash merge makes it one commit. | `git log --oneline 504bbff..HEAD` | none |
| V-3 | note | `deleteUser_withUsernameInAnyCase_deletesUser` stubs `findByUsername` with the exact input, so it proves that the input reaches the repository unchanged. Case-insensitive matching itself is proven by the existing repository query tests. This matches the T09 `getUser` pattern and the plan's "Not planned" table. | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java:170-178` | none |
| V-4 | note | The draft-PR part of AC-6 does not exist yet. The plan gives it to `pear-pr`. | `.agents/work/T10/plan.md` P-6 | pear-pr |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial verification |
