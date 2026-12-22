---
task_id: T12
phase: implement
version: 2
based_on_plan_version: 2
status: complete
gate: pass
branch: feature/T12
base_commit: 5a4cb6e
steps_total: 14
steps_done: 14
deviations: 2
created_at: 2026-12-22T03:30:00Z
model: deepseek-flash
---

# Implement: T12 - List external projects

## Summary

T12 adds `GET /api/v1/users/{username}/external-projects` with `ExternalProjectService.listExternalProjects`, the `ExternalProjectList` response record, slot tests, integration tests and a regenerated `docs/api/openapi.yaml`. All 14 plan steps are done, the gate passed (`spotlessApply`, `compileJava compileTestJava`, `build`: 249 tests, 0 failures), and one user-approved deviation (DV-1) changed the array example annotation from `example` to `examples`.

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-1 | done | none | branch `feature/T12` created from `main` at `5a4cb6e` |
| S-2 | done | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | T-1 to T-5 |
| S-3 | done | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java` | `listExternalProjects` |
| S-4 | done | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java` | class Javadoc |
| S-5 | done | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | T-6 to T-10, helper `getProjects` |
| S-6 | done | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectList.java` (NEW) | as in plan, then `examples` per DV-1 |
| S-7 | done | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java` | `get` operation. The plan also named an import `java.util.List`, which the method does not use and was omitted (spotless `removeUnusedImports` would remove it) |
| S-14 | done | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java` | tag description |
| S-8 | done | `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` (NEW) | T-11 to T-17 |
| S-9 | done | `docs/api/openapi.yaml` | `mise exec -- ./gradlew generateOpenApiDocs` exit 0; diff has the `get` operation, `ExternalProjectList` (with `type: array`, `description` and `examples`) and the tag description |
| S-10 | done | `docs/api/openapi.yaml` | diff reviewed: only the `get` operation, the `ExternalProjectList` schema and the tag description (the tag also moved above `Users` in the generated tag list) |
| S-11 | done | `ExternalProjectController.java`, `ListExternalProjectsIntegrationTest.java`, `ExternalProjectServiceTest.java` | `./gradlew spotlessApply` exit 0, 3 files reformatted, committed as `style(externalproject): apply formatting` (`b0803f4`) |
| S-12 | done | none | `./gradlew compileJava compileTestJava` exit 0, no Error Prone warnings |
| S-13 | done | none | `./gradlew build` exit 0, 249 tests, 0 failures |

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-1 to T-5 `listExternalProjects_*` | `compileTestJava` failed: `error: cannot find symbol` for `listExternalProjects` at lines 193, 211, 221, 231, 242 (exit 1) | P-2 verify: `./gradlew test --tests "*ExternalProjectServiceTest"` exit 0 (18 tests) |
| T-6 `listExternalProjects_returns200WithItemsWithoutIds` | `FAILED` (exit 1) | P-3 verify: `./gradlew test --tests "*ExternalProjectControllerTest" --tests "*ArchitectureTest"` exit 0 |
| T-7 `listExternalProjects_withoutProjects_returns200WithEmptyItems` | `FAILED` (exit 1) | P-3 verify, exit 0 |
| T-8 `listExternalProjects_passesCallerAndPathUsernameToService` | `FAILED` (exit 1) | P-3 verify, exit 0 |
| T-9 `listExternalProjects_whenUserNotFound_returns404UserNotFound` | `FAILED` (exit 1) | P-3 verify, exit 0 |
| T-10 `listExternalProjects_withoutCredentials_returns401` | Passed before the code existed (DV-2) | P-3 verify, exit 0 |
| T-11 to T-17 `ListExternalProjectsIntegrationTest` | Not a red step in the plan (P-4 adds the integration test after the code) | P-4 verify: `./gradlew test --tests "*ListExternalProjectsIntegrationTest"` exit 0 (7 tests) |
| T-18 `OpenApi*` | n/a | P-5 verify: `./gradlew test --tests "*OpenApi*"` exit 0 (`OpenApiSpecIntegrationTest` 2 tests, `OpenApiConventionsTest` 5 tests) |
| T-19 architecture | n/a | P-6 verify: `./gradlew build` exit 0 (`ArchitectureTest` 15 tests, `TestCodeArchitectureTest` 1 test) |

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `git branch --show-current` | pass (`feature/T12`) | 1 | none |
| P-2 | `./gradlew test --tests "*ExternalProjectServiceTest"` | pass (exit 0) | 1 | `0c2ae3b` |
| P-3 | `./gradlew test --tests "*ExternalProjectControllerTest" --tests "*ArchitectureTest"` | pass (exit 0) | 1 | `5899cfe` |
| P-4 | `./gradlew test --tests "*ListExternalProjectsIntegrationTest"` | pass (exit 0) | 1 | `33b113d` |
| P-5 | `./gradlew test --tests "*OpenApi*"` | pass (exit 0) after DV-1 fix | 2 | `0ff56e6` |
| P-6 | `./gradlew build` | pass (exit 0, 249 tests, 0 failures) | 1 | `b0803f4` (style) |

## Gate

| Check | Command | Exit code | Result |
|-------|---------|-----------|--------|
| Format | `./gradlew spotlessApply` | 0 | 3 files reformatted and committed (`b0803f4`) |
| Lint | `./gradlew compileJava compileTestJava` | 0 | no warnings |
| Tests | `./gradlew build` | 0 | 249 tests, 0 failures, 0 errors, 0 skipped |

## Changed files vs plan

| File | In plan |
|------|---------|
| `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java` | yes (S-3, S-4) |
| `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | yes (S-2) |
| `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectList.java` | yes (S-6, NEW; `examples` per DV-1) |
| `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java` | yes (S-7, S-14) |
| `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | yes (S-5) |
| `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` | yes (S-8, NEW) |
| `docs/api/openapi.yaml` | yes (S-9) |

## Deviations

| ID   | Step | What happened | Needed |
|------|------|---------------|--------|
| DV-1 | S-6, S-9, S-10 | `@ArraySchema(arraySchema = @Schema(description = ..., example = "..."))` rendered the description and dropped the example in the OpenAPI 3.1 output, so `ExternalProjectList.items` had no example. The user fixed the annotation to use `examples` instead of `example` and told me to record it and move on. With `examples`, the generated spec has `items: { type: array, description: ..., examples: [[{externalId: sky-project, name: Sky project}]] }`. The fix is in commit `0ff56e6` together with `docs/api/openapi.yaml`. All `OpenApi*` tests pass. | None; resolved by the user. |
| DV-2 | S-5 | T-10 `listExternalProjects_withoutCredentials_returns401` passed before the endpoint existed, because Spring Security rejects anonymous requests with 401 before route mapping. No code was changed to make it pass. | None; recorded for the plan review. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation. Stopped at P-5 with `status: failed` (DV-1). |
| 2 | Feedback (verbatim): "I fixed the @Schema, should be \"examples\", not \"example\". Record as deviation and move on". Recorded DV-1 as resolved by the user, committed P-5 (`0ff56e6`), ran P-6 and the gate (`b0803f4`), set `status: complete` and `gate: pass`. |
