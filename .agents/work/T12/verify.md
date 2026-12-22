---
task_id: T12
phase: verify
version: 1
based_on_plan_version: 2
based_on_implement_version: 2
status: complete
verdict: GO
skipped_by:
skip_reason:
blockers: 0
notes: 3
verified_commit: b0803f4
created_at: 2026-12-22T11:26:39Z
model: claude-opus-5-6
---

# Verify: T12 - List external projects

## Summary

GO. The endpoint does what the task asks at service, controller and HTTP level, and the gate passes in the working tree and in a clean clone (249 tests, 0 failures). There are no blockers. The tag description change in `openapi.yaml` goes beyond the literal text of AC-5, but the approved plan records the user's acceptance (DR-1).

## Gate (re-run)

| Check | Command | Exit code | Result | Matches implement.md |
|-------|---------|-----------|--------|----------------------|
| Format | `./gradlew spotlessCheck` | 0 | no issues | yes (`implement.md` ran `spotlessApply`) |
| Lint | `./gradlew compileJava compileTestJava --rerun-tasks` | 0 | no Error Prone warnings | yes |
| Tests | `./gradlew test --rerun` | 0 | 249 passed, 0 failed, 0 skipped | yes |
| Clean clone (AC-1) | `git clone` of `feature/T12` to a temporary folder, then `./gradlew spotlessCheck build --rerun-tasks --no-build-cache` | 0 | 249 passed, 0 failed, 0 skipped | yes |

## Acceptance criteria

Paths are below `src/{main,test}/java/com/pereira_a/sky/`. All the tests named here pass.

| AC   | Verdict | Test | Code | Notes |
|------|---------|------|------|-------|
| AC-1 | met | `ArchitectureTest` (15), `OpenApiSpecIntegrationTest` (2), `OpenApiConventionsTest` (5) | whole build | Run on a clean clone with Docker. |
| AC-2 | met | `externalproject/service/ExternalProjectServiceTest.java:177` (owner, any case), `:202` (admin), `:218` (other user, no repository or user service call), `:227` (unknown username, same exception), `:237` (empty list) | `externalproject/service/ExternalProjectService.java:58-67` | Each test asserts the result or the exact exception type. |
| AC-3 | met | `externalproject/api/ExternalProjectControllerTest.java:209` (`200`, no ids), `:226` (`items: []`), `:246` (`404 #user-not-found`), `:260` (`401`) | `externalproject/api/ExternalProjectController.java:98-104`, `externalproject/api/ExternalProjectList.java:12-24` | See V-3. |
| AC-4 | met | `externalproject/api/ListExternalProjectsIntegrationTest.java:47` (own, ordered), `:66` (same `externalId`), `:81` (admin), `:93` (empty), `:103` (same `404`), `:124` (admin username), `:135` (`401`) | `externalproject/service/ExternalProjectService.java:58-67`, `externalproject/persistence/ExternalProjectRepository.java:9` | Real HTTP, Basic authentication and PostgreSQL. The order test adds the projects out of order. |
| AC-5 | met, with an accepted exception | `OpenApiSpecIntegrationTest` | `docs/api/openapi.yaml:125-158`, `:325-337` | The diff also changes the tag description. Accepted by the user in `plan.md` (DR-1, S-14). See V-1. |
| AC-6 | met for this phase | none (delivery check) | `git branch --show-current`, `git log 5a4cb6e..HEAD` | The branch and the 5 commit messages are correct. The draft PR belongs to `pear-pr`. See V-2. |

## Plan adherence

- **Steps:** all 14 done. DV-1 (`examples` in place of `example`) and DV-2 (T-10 was green before the code) are recorded. S-7 also names an unused import, `java.util.List`; the step log records its omission.
- **Unplanned files:** none. The 7 changed files are all in the plan.
- **Do not change items:** untouched. `git diff --name-only 5a4cb6e..HEAD` lists only `docs/api/openapi.yaml` and `externalproject` files. The tag name is unchanged.
- **Off-limits paths:** untouched (same command).

## Constraints

| ID  | Verdict | Evidence |
|-----|---------|----------|
| C-1 | honored | `ExternalProjectService.java:60-62`; `ListExternalProjectsIntegrationTest.java:103` |
| C-2 | honored | `Caller.canAccess`; `ListExternalProjectsIntegrationTest.java:81`, `:124` |
| C-3 | honored | `SecurityConfiguration` not in the diff; no `403` on the operation (`ExternalProjectController.java:77-97`) |
| C-4 | honored | `ExternalProjectList.java:12-19`; `ExternalProjectControllerTest.java:218` |
| C-5 | honored | `ExternalProjectResponse` has only `externalId` and `name`; `ExternalProjectControllerTest.java:220` |
| C-6 | honored | `ExternalProjectControllerTest.java:209` asserts `200` |
| C-7 | honored | `Caller.canAccess` and `UserService.getUserId` ignore case; `ExternalProjectServiceTest.java:177` |
| C-8 | honored | `ExternalProjectService.java:63` calls `UserService`; `ArchitectureTest` passes |
| C-9 | honored | Swagger imports only in `externalproject.api`; `ArchitectureTest` passes |
| C-10 | honored | `ExternalProjectService` has no Spring Security import |
| C-11 | honored | `ExternalProjectService.java:58` is transactional; `ExternalProjectController.java:103` calls one service method and maps the result to a record |
| C-12 | honored | `ExternalProjectController.java:77-97`, `ExternalProjectList.java:11-19`; `OpenApiConventionsTest` passes |
| C-13 | honored | `OpenApiSpecIntegrationTest` passes: the committed file equals the live spec |
| C-14 | honored | `ExternalProjectServiceTest.java:175-245`: mocks, fixtures, AssertJ, parameterized case; `TestCodeArchitectureTest` passes |
| C-15 | honored | The slice tests cover success, the domain error and `401`; no generic `406` or `415` tests added |
| C-16 | honored | `ListExternalProjectsIntegrationTest.java:23-44`: random port, Testcontainers, truncate; no `@MockitoBean` or `@Transactional` |
| C-17 | honored | No off-limits path in `git diff --name-only 5a4cb6e..HEAD` |
| C-18 | honored | No new Lombok annotation or field injection in the main code diff |
| C-19 | honored | Lint re-run exit 0, no warnings |
| C-20 | honored | No log call in the diff |
| C-21 | honored for this phase | Branch `feature/T12`; 5 Conventional Commits, scope `externalproject`, subjects of 70 characters or fewer. PR pending (V-2) |

## Weakened checks

None found. The only Java lines removed are the old tag description and the old class Javadoc. No test, assertion, suppression, CI or build configuration change.

## Conventions

No violations found. No `TODO`, `FIXME`, debug output, suppression or commented-out code in the added lines.

## Findings

| ID  | Severity | Finding | Evidence | Returns to |
|-----|----------|---------|----------|------------|
| V-1 | note | The spec diff also changes the `External projects` tag description and moves that tag above `Users`. The user accepted the tag change, so state it in the PR description: `AGENTS.md` says the diff shows exactly the endpoint changes. | `docs/api/openapi.yaml:14-19`; `plan.md` DR-1 | pear-pr |
| V-2 | note | The branch is not pushed and no draft PR exists yet. This is expected before `pear-pr`, and it completes AC-6. | `git branch -r`; `gh pr list --head feature/T12 --state all` | pear-pr |
| V-3 | note | The slice test checks the exact keys of `items[0]` only, not of `items[1]`. The gap is covered: the integration tests compare whole bodies, and both items use the same record. | `ExternalProjectControllerTest.java:220`; `ListExternalProjectsIntegrationTest.java:56-62` | pear-implement |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial verification |
