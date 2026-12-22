---
task_id: T11
phase: implement
version: 1
based_on_plan_version: 2
status: complete
gate: pass
branch: feature/T11
base_commit: a46a6b3
steps_total: 22
steps_done: 22
deviations: 0
created_at: 2026-12-22T01:50:00Z
model: deepseek-flash
---

# Implement: T11 - Add external project

## Summary

Implemented `POST /api/v1/users/{username}/external-projects` for `ROLE_USER` only: `Caller.isSelf`, `UserService.getUserId`, the `externalproject.service` layer with its exception family and constraint-name translation, the controller and its DTOs, the filter-chain rule, the problem catalogue row and the regenerated OpenAPI spec. Unit, controller slice and integration tests cover T-1 to T-18 and T-21 to T-33 (T-19, T-20 and T-25 dropped by plan v2, DR-3). Gate passed: formatter, linter and all 230 tests exit 0. No deviations.

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-1 | done | none | `git checkout -b feature/T11` from `main` at `a46a6b3` |
| S-2 | done | `src/test/java/com/pereira_a/sky/common/security/CallerTest.java` | T-1, T-2, T-3 |
| S-3 | done | `src/main/java/com/pereira_a/sky/common/security/Caller.java` | |
| S-4 | done | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | T-4, T-5 |
| S-5 | done | `src/main/java/com/pereira_a/sky/user/service/UserNotFoundException.java` | cause constructor |
| S-6 | done | `src/main/java/com/pereira_a/sky/user/service/UserService.java` | `getUserId` after `getUser` |
| S-7 | done | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectException.java` (new), `ExternalProjectAlreadyExistsException.java` (new) | |
| S-8 | done | `src/main/java/com/pereira_a/sky/externalproject/service/AddExternalProjectCommand.java` (new), `ExternalProjectResult.java` (new) | |
| S-9 | done | `src/test/java/com/pereira_a/sky/fixtures/AddExternalProjectRequestFixtures.java` (new) | |
| S-10 | done | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` (new) | T-6 to T-13 |
| S-11 | done | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java` (new) | |
| S-12 | done | `src/main/java/com/pereira_a/sky/externalproject/api/AddExternalProjectRequest.java` (new), `ExternalProjectResponse.java` (new) | |
| S-13 | done | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` (new) | T-14 to T-18, T-21 to T-24 (DR-3) |
| S-14 | done | `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` | `POST` rule after the `DELETE` rule, before `anyRequest().authenticated()` |
| S-15 | done | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java` (new) | |
| S-16 | done | `src/test/java/com/pereira_a/sky/externalproject/api/AddExternalProjectIntegrationTest.java` (new) | T-26 to T-33 |
| S-17 | done | `docs/api/problems.md` | row after `email-already-registered` |
| S-18 | done | `docs/api/openapi.yaml` | `mise exec -- ./gradlew generateOpenApiDocs`, exit 0 |
| S-19 | done | `docs/api/openapi.yaml` | diff: tag `External projects`, path operation `addExternalProject`, schemas `AddExternalProjectRequest` and `ExternalProjectResponse` only (+91 lines, 0 deletions) |
| S-20 | done | `docs/api/openapi.yaml` | no other operation or component changed |
| S-21 | done | formatting of the new/changed Java files | `mise exec -- ./gradlew spotlessApply`, exit 0 |
| S-22 | done | none | `git diff --name-only main` matches the plan file list exactly |

<Status: pending | done | deviation>

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-1 to T-3 `CallerTest` (`isSelf_*`) | `compileTestJava`: `cannot find symbol: method isSelf(String)` | P-2 verify |
| T-4 to T-5 `UserServiceTest` (`getUserId_*`) | `compileTestJava`: `cannot find symbol: method getUserId(String)` | P-3 verify |
| T-6 to T-13 `ExternalProjectServiceTest` | `compileTestJava`: `cannot find symbol: class ExternalProjectService` | P-4 verify |
| T-14 to T-18, T-21 to T-24 `ExternalProjectControllerTest` | `compileTestJava`: `cannot find symbol: class ExternalProjectController` | P-5 verify |
| T-26 to T-33 `AddExternalProjectIntegrationTest` | not applicable: plan order puts the test (P-6) after the endpoint (P-5); passed on first run | P-6 verify |
| T-34 `ArchitectureTest`, `OpenApiSpecIntegrationTest`, `OpenApiConventionsTest` | not applicable (existing tests); passed in P-4, P-5 verify and in the gate | gate |

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `git branch --show-current` | pass (`feature/T11`) | 1 | none (branch setup) |
| P-2 | `mise exec -- ./gradlew test --tests "*CallerTest"` | pass (exit 0) | 1 | `760f5ef` |
| P-3 | `mise exec -- ./gradlew test --tests "*UserServiceTest"` | pass (exit 0) | 1 | `a3e4b17` |
| P-4 | `mise exec -- ./gradlew test --tests "*ExternalProjectServiceTest" --tests "*ArchitectureTest"` | pass (exit 0) | 1 | `6c98015` |
| P-5 | `mise exec -- ./gradlew test --tests "*ExternalProjectControllerTest" --tests "*UserControllerTest" --tests "*ArchitectureTest"` | pass (exit 0, 16 controller tests) | 2 (first attempt: missing `assertThat` import in the new test, fixed) | `dcf07c0` |
| P-6 | `mise exec -- ./gradlew test --tests "*AddExternalProjectIntegrationTest"` | pass (exit 0, 10 tests) | 1 | `38edea3` |
| P-7 | `mise exec -- ./gradlew spotlessCheck`, then `mise exec -- ./gradlew build` | pass (both exit 0) | 1 | `b2f7fdf` |

Baseline before any change: `mise exec -- ./gradlew test --rerun-tasks` exit 0 (a first attempt hit a transient "Gradle build daemon disappeared" and a rerun passed). Final suite has 230 tests; the task adds 47 test invocations, so the baseline is 183.

## Gate

| Check | Command | Exit code | Result |
|-------|---------|-----------|--------|
| Format | `mise exec -- ./gradlew spotlessApply` | 0 | no changes (already formatted in S-21) |
| Lint | `mise exec -- ./gradlew compileJava compileTestJava` | 0 | no warnings (Error Prone `-Werror`) |
| Tests | `mise exec -- ./gradlew test --rerun-tasks` | 0 | 230 tests, 0 skipped, 0 failures, 0 errors |
| Spec regeneration (API change) | `mise exec -- ./gradlew generateOpenApiDocs` | 0 | `docs/api/openapi.yaml` regenerated and committed |

## Changed files vs plan

| File | In plan |
|------|---------|
| `docs/api/openapi.yaml` | yes (S-18) |
| `docs/api/problems.md` | yes (S-17) |
| `src/main/java/com/pereira_a/sky/common/security/Caller.java` | yes (S-3) |
| `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` | yes (S-14) |
| `src/main/java/com/pereira_a/sky/externalproject/api/AddExternalProjectRequest.java` | yes (S-12, NEW) |
| `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java` | yes (S-15, NEW) |
| `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectResponse.java` | yes (S-12, NEW) |
| `src/main/java/com/pereira_a/sky/externalproject/service/AddExternalProjectCommand.java` | yes (S-8, NEW) |
| `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectAlreadyExistsException.java` | yes (S-7, NEW) |
| `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectException.java` | yes (S-7, NEW) |
| `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectResult.java` | yes (S-8, NEW) |
| `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java` | yes (S-11, NEW) |
| `src/main/java/com/pereira_a/sky/user/service/UserNotFoundException.java` | yes (S-5) |
| `src/main/java/com/pereira_a/sky/user/service/UserService.java` | yes (S-6) |
| `src/test/java/com/pereira_a/sky/common/security/CallerTest.java` | yes (S-2) |
| `src/test/java/com/pereira_a/sky/externalproject/api/AddExternalProjectIntegrationTest.java` | yes (S-16, NEW) |
| `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | yes (S-13, NEW) |
| `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | yes (S-10, NEW) |
| `src/test/java/com/pereira_a/sky/fixtures/AddExternalProjectRequestFixtures.java` | yes (S-9, NEW) |
| `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | yes (S-4) |

`.pi-token-usage.json` stays untracked and is not in any commit.

## Deviations

| ID   | Step | What happened | Needed |
|------|------|---------------|--------|
| none | | | |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation |
