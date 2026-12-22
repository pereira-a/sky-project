---
task_id: T10
phase: implement
version: 1
based_on_plan_version: 1
status: complete
gate: pass
branch: feature/T10
base_commit: 504bbff
steps_total: 17
steps_done: 17
deviations: 0
created_at: 2026-12-22T00:47:00Z
model: deepseek-flash
---

# Implement: T10 - Delete user

## Summary

`DELETE /api/v1/users/{username}` is implemented end to end: `UserService.deleteUser`
finds the user ignoring letter case and deletes the row, `UserController` exposes and
documents the operation with `204` and no body, the filter chain allows only `ROLE_ADMIN`
on `DELETE /api/v1/users/**`, `DeleteUserIntegrationTest` covers the HTTP use case, and
`docs/api/openapi.yaml` is regenerated with only the new operation. The full gate
(spotlessCheck, compile with Error Prone, `./gradlew build`, 183 tests) passed. No
deviations.

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-1 | done | none | Branch `feature/T10` from `main` at `504bbff`. |
| S-2 | done | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | T-1 added. |
| S-3 | done | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | T-2 added, `never` import. |
| S-4 | done | `src/main/java/com/pereira_a/sky/user/service/UserService.java` | `@Transactional deleteUser(String)`. |
| S-5 | done | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | `deleteUser(String)` request helper. |
| S-6 | done | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | T-3 to T-7 added. |
| S-7 | done | `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` | `DELETE /api/v1/users/**` `hasRole("ADMIN")` after the `GET` rule, before `anyRequest()`. |
| S-8 | done | `src/main/java/com/pereira_a/sky/user/api/UserController.java` | `@DeleteMapping("/{username}") deleteUser` returns `204` no body. |
| S-9 | done | `src/main/java/com/pereira_a/sky/user/api/UserController.java` | `@Operation`, `@ApiResponse` 204/401/403/404/500, `@Parameter` on the path variable. |
| S-10 | done | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | Class annotations, constructor and `setUp()` copied from `RetrieveUserIntegrationTest`. |
| S-11 | done | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | Helpers `createUser`, `deleteUser`, `getUser`, `addExternalProject`, `userId`, `countUsers`, `countExternalProjects`. |
| S-12 | done | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | T-8 to T-14; 9 test executions, 0 failures. |
| S-13 | done | `docs/api/openapi.yaml` | `mise exec -- ./gradlew generateOpenApiDocs` exit 0. |
| S-14 | done | `docs/api/openapi.yaml` | Diff is +29 lines: only the `delete` operation under `/api/v1/users/{username}`, no other operation or component change. |
| S-15 | done | none | Condition not met: the diff contains only the new operation. |
| S-16 | done | `src/test/java/.../DeleteUserIntegrationTest.java`, `src/test/java/.../UserServiceTest.java` | `./gradlew spotlessApply` exit 0 (formatting and unused import). |
| S-17 | done | all files from S-2 to S-16 | Commit `7841c58` `feat(user): delete user by username`. `.pi-token-usage.json` not staged. |

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-1 `deleteUser_withUsernameInAnyCase_deletesUser` | compile: `cannot find symbol: method deleteUser(String)` | P-2 verify |
| T-2 `deleteUser_withUnknownUsername_throwsUserNotFoundAndDeletesNothing` | compile: `cannot find symbol: method deleteUser(String)` | P-2 verify |
| T-3 to T-7 (`UserControllerTest` delete tests) | compile: `cannot find symbol: method deleteUser(String)` on the helper | P-3 verify |
| T-6 `deleteUser_withoutCredentials_returns401` | passes in the red run once compiled: the filter chain returns 401 before the mapping | P-3 verify |
| T-8 to T-14 (9 test executions) | green on first run: the feature code landed in P-2 and P-3, per plan order P-2, P-3 then P-4 | P-4 verify |
| T-15 `ArchitectureTest`, `OpenApiSpecIntegrationTest`, `OpenApiConventionsTest` | n/a (existing tests, unchanged) | P-5 verify (`./gradlew build`) |

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `git branch --show-current` | `feature/T10` | 1 | n/a (branch) |
| P-2 | `./gradlew test --tests "*UserServiceTest"` | pass, exit 0 | 1 | `818219c` |
| P-3 | `./gradlew test --tests "*UserControllerTest"` | pass, exit 0 | 1 (the red run hit a test compile error; fixed `assertThat(result.bodyText())` to `result.bodyText()` before the code step) | `ebcbf83` |
| P-4 | `./gradlew test --tests "*DeleteUserIntegrationTest"` | pass, 9 tests, 0 failures | 1 | `b907b7e` |
| P-5 | `./gradlew spotlessCheck`, `./gradlew build` | pass, exit 0 | 1 | `7841c58` |

## Gate

| Check | Command | Exit code | Result |
|------|---------|-----------|--------|
| Regenerate spec | `mise exec -- ./gradlew generateOpenApiDocs` | 0 | `docs/api/openapi.yaml` +29 lines, only the `delete` operation |
| Baseline before change | `./gradlew test` | 0 | up to date, green |
| Format (write) | `./gradlew spotlessApply` | 0 | formatted 2 test files, removed 1 unused import |
| Format (check) | `./gradlew spotlessCheck` | 0 | no issues |
| Lint | `./gradlew compileJava compileTestJava` | 0 | Error Prone clean |
| Build and tests | `./gradlew build` | 0 | BUILD SUCCESSFUL, 183 tests, 0 failures, 0 errors, 0 skipped |

## Changed files vs plan

| File | In plan |
|------|---------|
| `docs/api/openapi.yaml` | yes (S-13, S-14) |
| `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` | yes (S-7) |
| `src/main/java/com/pereira_a/sky/user/api/UserController.java` | yes (S-8, S-9) |
| `src/main/java/com/pereira_a/sky/user/service/UserService.java` | yes (S-4) |
| `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` | yes (S-10 to S-12, NEW) |
| `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | yes (S-5, S-6) |
| `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | yes (S-2, S-3) |

No "Do not change" item was modified.

## Deviations

| ID   | Step | What happened | Needed |
|------|------|---------------|--------|
| none | | | |

Notes (not deviations):

- `.pi-token-usage.json` is an untracked harness file that existed before this run; it was not staged or committed.
- P-6's commit `7841c58` carries the plan's S-17 subject and holds the generated spec plus the spotless formatting; the earlier phases are committed one per phase as in T09.
- Port 8080 was held by a stale `bootRun` instance of the project; the user stopped it before `generateOpenApiDocs`.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation |
