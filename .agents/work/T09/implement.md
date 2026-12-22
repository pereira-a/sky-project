---
task_id: T09
phase: implement
version: 1
based_on_plan_version: 1
status: complete
gate: pass
branch: feature/T09
base_commit: 3f98631
steps_total: 14
steps_done: 14
deviations: 0
created_at: 2026-12-21T23:57:00Z
model: deepseek-flash
---

# Implement: T09 - Retrieve user

## Summary

`GET /api/v1/users/{username}` is implemented end to end: `UserService.getUser` checks the caller with `Caller.canAccess` before reading the user through the case-insensitive `UserRepository.findByUsername`, throws `UserNotFoundException` for an unknown user and a foreign user, `UserController` exposes and documents the operation, `docs/api/problems.md` lists `user-not-found`, and `docs/api/openapi.yaml` is regenerated. The full gate (format, lint, `./gradlew build`, all 165 tests) passed. No deviations.

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-1 | done | git | Branch `feature/T09` from `main` at `3f98631`. |
| S-2 | done | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | T-1 to T-5 added. |
| S-3 | done | `src/main/java/com/pereira_a/sky/user/service/UserNotFoundException.java` (new) | `NOT_FOUND`, `user-not-found`, title `User not found`, detail `The user does not exist.` |
| S-4 | done | `src/main/java/com/pereira_a/sky/user/service/UserService.java` | `@Transactional(readOnly = true) getUser(Caller, String)`. |
| S-5 | done | `src/main/java/com/pereira_a/sky/user/service/UserResult.java` | Javadoc "A user without the password hash." |
| S-6 | done | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | T-6 to T-9 and `getUser(String)` request helper added. |
| S-7 | done | `src/main/java/com/pereira_a/sky/user/api/UserController.java` | `@GetMapping("/{username}") getUser(Caller, String)` returns `UserResponse.from(userService.getUser(...))`. |
| S-8 | done | `src/main/java/com/pereira_a/sky/user/api/UserController.java` | `@Operation`, `200` body, `401`/`404`/`406`/`500` refs, `@Parameter(hidden = true)` on `caller`, path `username` description and example. |
| S-9 | done | none | Condition not met: T-7 passed without importing `CallerWebMvcConfiguration` (E-1 confirmed). |
| S-10 | done | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` (new) | T-10 to T-16; 7 tests pass. Green on first run because the feature code landed in P-2 (plan order); not a deviation. |
| S-11 | done | `docs/api/problems.md` | `user-not-found` row between `email-already-registered` and `username-already-taken`. |
| S-12 | done | `docs/api/openapi.yaml` | `mise exec -- ./gradlew generateOpenApiDocs` exit 0. Port 8080 was held by a stale app instance; the user stopped it. |
| S-13 | done | `docs/api/openapi.yaml` | Diff is 33 added lines, only the new `/api/v1/users/{username}` path; no component change. |
| S-14 | done | all changed files | Commit `07273de` `feat(user): retrieve user by username`. |

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-1 `getUser_asOwner_withUsernameInAnyCase_returnsUser` | compile: `cannot find symbol: method getUser(Caller,String)` | P-1 verify |
| T-2 `getUser_asAdmin_returnsAnyUser` | compile: `cannot find symbol: method getUser(Caller,String)` | P-1 verify |
| T-3 `getUser_asOtherUser_throwsUserNotFoundAndDoesNotReadRepository` | compile: `cannot find symbol: class UserNotFoundException` | P-1 verify |
| T-4 `getUser_withUnknownUsername_throwsUserNotFoundException` | compile: `cannot find symbol: class UserNotFoundException` | P-1 verify |
| T-5 `getUser_returnsResultWithoutPasswordHash` | compile: `cannot find symbol: method getUser(Caller,String)` | P-1 verify |
| T-6 `getUser_returns200WithUserResponseWithoutPassword` | `[HTTP status code] expected: 200 but was: 404` | P-2 verify |
| T-7 `getUser_asRegularUser_passesCallerAndPathUsernameToService` | `[HTTP status code] expected: 200 but was: 404` | P-2 verify |
| T-8 `getUser_whenUserNotFound_returns404UserNotFound` | `expected: ".../problems.md#user-not-found" but was: "about:blank"` | P-2 verify |
| T-9 `getUser_withoutCredentials_returns401` | passed in the red run (401 is produced by the filter chain before the mapping; the test still passes with the operation) | P-2 verify |
| T-10 to T-16 (7 tests) | green on first run: the feature code landed in P-2, per plan order P-2 then P-3 | P-3 verify |
| T-17 `OpenApiSpecIntegrationTest`, T-18 `OpenApiConventionsTest` + `ArchitectureTest` | n/a (existing tests, unchanged) | P-4 verify (`./gradlew build`) |

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `./gradlew test --tests "*UserServiceTest"` | pass (16 tests, 0 failures) | 1 | `26ba24b` |
| P-2 | `./gradlew test --tests "*UserControllerTest"` | pass (24 tests, 0 failures) | 1 | `e567ef1` |
| P-3 | `./gradlew test --tests "*RetrieveUserIntegrationTest"` | pass (7 tests, 0 failures) | 1 | `c813920` |
| P-4 | `./gradlew spotlessApply` then `./gradlew build` | pass (165 tests, 0 failures) | 1 | `07273de` |

## Gate

| Check | Command | Exit code | Result |
|-------|---------|-----------|--------|
| Regenerate spec | `mise exec -- ./gradlew generateOpenApiDocs` | 0 | `docs/api/openapi.yaml` regenerated, +33 lines |
| Format (write) | `./gradlew spotlessApply` | 0 | reformatted 2 test files |
| Format (check) | `./gradlew spotlessCheck` | 0 | no issues |
| Lint | `./gradlew compileJava compileTestJava` | 0 | Error Prone clean, up to date after `build` |
| Tests | `./gradlew test` (run inside `./gradlew build`) | 0 | 165 tests, 0 failures, 0 errors |
| Build | `./gradlew build` | 0 | BUILD SUCCESSFUL |

Baseline before any change: `./gradlew test --rerun` exit 0.

## Changed files vs plan

| File | In plan |
|------|---------|
| `docs/api/openapi.yaml` | yes (S-12, S-13) |
| `docs/api/problems.md` | yes (S-11) |
| `src/main/java/com/pereira_a/sky/user/api/UserController.java` | yes (S-7, S-8) |
| `src/main/java/com/pereira_a/sky/user/service/UserNotFoundException.java` | yes (S-3, NEW) |
| `src/main/java/com/pereira_a/sky/user/service/UserResult.java` | yes (S-5) |
| `src/main/java/com/pereira_a/sky/user/service/UserService.java` | yes (S-4) |
| `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` | yes (S-10, NEW) |
| `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | yes (S-6, S-9) |
| `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | yes (S-2) |

No "Do not change" item was modified.

## Deviations

| ID   | Step | What happened | Needed |
|------|------|---------------|--------|
| none | | | |

Notes (not deviations):

- `.pi-token-usage.json` is an untracked harness config file that existed before this run; it was not staged or committed.
- P-4 and P-5 produced one commit (`07273de`) with the plan's S-14 subject `feat(user): retrieve user by username`, as the plan's S-14 commits all remaining changes in one commit.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation |
