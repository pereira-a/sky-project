---
task_id: T08
phase: verify
version: 2
based_on_plan_version: 6
based_on_implement_version: 3
status: complete
verdict: GO
skipped_by:
skip_reason:
blockers: 0
notes: 5
verified_commit: 7596bd6aa27e024dee11631247889321d30d575e
created_at: 2026-12-21T23:15:56Z
model: claude-opus-5-6
---

# Verify: T08 - Create user

## Summary

GO. The gate passes, the acceptance criteria are covered by real tests, and both blockers from version 1 are resolved: the owner confirmed that several `errors` entries for one field are correct (V-1), and `AGENTS.md` now documents the command that exists (V-2). Five notes stay open. V-3 breaks an `AGENTS.md` security rule (email addresses in logs) and should be fixed before merge.

## Gate (re-run)

| Check | Command | Exit code | Result | Matches implement.md |
|-------|---------|-----------|--------|----------------------|
| Format | `mise exec -- ./gradlew spotlessCheck` | 0 | no issues | yes |
| Lint | `mise exec -- ./gradlew compileJava compileTestJava --rerun` | 0 | no Error Prone issues | yes |
| Tests | `mise exec -- ./gradlew build --rerun-tasks` | 0 | 147 tests, 0 skipped, 0 failures; compilation and `spotlessCheck` executed again | yes |

The gate was run again on `7596bd6` for version 2.

Extra checks, run in temporary clones that were deleted afterwards. All ran on `ee4db74` in version 1. Only `generateOpenApiDocs` was repeated on `7596bd6`, because that commit changes only `AGENTS.md`.

| Check | Result |
|-------|--------|
| `./gradlew build` on the clean clone | exit 0 |
| `mise exec -- ./gradlew generateOpenApiDocs` | `ee4db74`: exit 0 on port 8080; the generated file is byte-identical to the committed `docs/api/openapi.yaml`. `7596bd6`: exit 1, because another local process used port 8080. Repeated with the port changed to 8090 in the clone only: exit 0, byte-identical |
| Rename `email` to `emailAddress` in `UserResponse` | `liveSpec_matchesCommittedFile` fails with the regeneration message |
| Add `@Schema` to `UserResult` | `swaggerAnnotationsOnlyInApiAndOpenApiConfiguration` fails |
| Temporary probe test with extra request bodies | results in V-1, V-3 and V-4 |

## Acceptance criteria

Test paths are under `src/test/java/com/pereira_a/sky/`, main paths under `src/main/java/com/pereira_a/sky/`. All listed tests pass.

| AC   | Verdict | Test | Code | Notes |
|------|---------|------|------|-------|
| AC-1 | met | full build, also on a clean clone | `build.gradle.kts` | |
| AC-2 | met | `ArchitectureTest.swaggerAnnotationsOnlyInApiAndOpenApiConfiguration` | `ArchitectureTest.java:131` | Deliberate violation makes it fail |
| AC-3 | met | `user/service/UserServiceTest.java:50,62,75,85,97,109,119` | `user/service/UserService.java:35-68` | Every bullet has its own test |
| AC-4 | met | `user/api/UserControllerTest.java:57,98,122,134,145,158` | `user/api/UserController.java:46-53`, `user/api/CreateUserRequest.java:16-44` | Each table rule is tested with a value that breaks only that rule. A value that breaks several rules gives one entry per broken rule, which the owner confirmed as correct (V-1) |
| AC-5 | met | `user/api/CreateUserIntegrationTest.java:52,73,90,108,120,139,152` | `user/service/UserService.java:35-68` | Real HTTP, Basic authentication and PostgreSQL |
| AC-6 | met | `OpenApiSpecIntegrationTest` (2), `OpenApiConventionsTest` (5) | `docs/api/openapi.yaml` | |
| AC-7 | met | `OpenApiSpecIntegrationTest.liveSpec_matchesCommittedFile` | `user/api/UserResponse.java` | Break reproduced in this phase |
| AC-8 | met | none (docs check) | `docs/api/problems.md:24-25` | |
| AC-9 | met | none (docs check) | `AGENTS.md:106-114` | The section has the three required points and the correct command (`7596bd6`) |
| AC-10 | met | none (delivery check) | branch `feature/T08`, 9 Conventional Commits | The draft PR and the dependency notes belong to `pear-pr` and are not checked here. Two dependencies need a note: the springdoc starter and the springdoc Gradle plugin |

## Plan adherence

- **Steps:** all done, S-38 removed in plan v5. S-20 differs from the plan: the operation description lost three planned facts in `df39412` (V-5).
- **Unplanned files:** `common/error/GlobalExceptionHandlerTest.java` (deviation DV-1, recorded as an owner change in `d865a95`).
- **Do not change items:** the only one touched is `GlobalExceptionHandlerTest`, by DV-1. One line changed, the `@WebMvcTest` controller list. No test or assertion changed. All commits have the same git author, so git cannot confirm that the owner made the change; `implement.md` quotes the owner's message.
- **Off-limits paths:** only `AGENTS.md`, in `7596bd6`. The owner confirmed this change in chat, and the plan lists it under "Human changes".
- **Human changes:** the open `AGENTS.md` item is applied in `7596bd6`.

## Constraints

| ID  | Verdict | Evidence |
|-----|---------|----------|
| C-1 | honored | `ArchitectureTest` passes |
| C-2 | honored | `UserException.java` extends `ApiException`; both domain exceptions extend it |
| C-3 | honored | `UserService.java:50-68`; `UserServiceTest.java:85-126` |
| C-4 | honored | `@Transactional` only on `UserService.createUser` |
| C-5 | honored | `UserService.java:40`; stored hash checked in `CreateUserIntegrationTest.java:52` |
| C-6 | honored | `CreateUserRequest.java:38-40`, `UserService.java:36-38` |
| C-7 | honored | `UserResponse.java`; `UserControllerTest.java:57,72` |
| C-8 | honored | DTOs are records; `UserController.createUser` validates, calls one service method and maps |
| C-9 | honored | Validation errors give `400` with an `errors` entry for each broken rule. The owner stated that this is correct and that the wording of C-9 in `research.md` is wrong (V-1) |
| C-10 | honored | `SecurityConfiguration` unchanged; `apiDocs_withoutCredentials_returns401` passes |
| C-11 | honored | `UserControllerTest` asserts `about:blank` and both absolute problem URIs |
| C-12 | honored | `docs/api/problems.md:24-25` |
| C-13 | honored | `UserControllerTest.java:57` asserts `201` and `Location` |
| C-14 | honored | `AGENTS.md` changed only in `7596bd6`, by the owner |
| C-15 | honored | Nothing to check before the PR; carry it to `pear-pr` |
| C-16 | honored | `spotlessCheck` and compilation exit 0; only `@RequiredArgsConstructor` added |
| C-17 | honored | `jakarta.*` imports and `tools.jackson` in the diff |
| C-18 | honored | AssertJ, fixtures and naming as required; `TestCodeArchitectureTest` passes |
| C-19 | honored | `UserControllerTest.java:36-53` |
| C-20 | honored | `CreateUserIntegrationTest.java:27-48`; no `@MockitoBean` |
| C-21 | honored | `build.gradle.kts` uses the `-api` starter, no Swagger UI; `OpenApiConfiguration.java` |
| C-22 | honored | `UserController.java:24-45` and the DTO `@Schema` annotations; see note V-5 |
| C-23 | honored | New `ArchitectureTest` rule |
| C-24 | honored | The command is now `generateOpenApiDocs`, as in plan v6 and `AGENTS.md:40,110-112`. The committed file matches the live spec |
| C-25 | honored | No migration in the diff |
| C-26 | honored | Not part of T08 by approved decision DR-3. The JaCoCo gap existed before this change |
| C-27 | honored | No generic `406`, `415` or malformed JSON tests in the endpoint tests |
| C-28 | honored | Branch name and commit subjects (longest is 66 characters); the PR is pending |

## Weakened checks

None found. The only removed line in the diff is the old `@WebMvcTest` in `GlobalExceptionHandlerTest` (DV-1). No disabled tests, no lint suppressions and no CI changes.

## Conventions

- Email addresses in logs (V-3).
- No `TODO`, `FIXME`, debug output or commented-out code in the diff.

## Findings

| ID  | Severity | Finding | Evidence | Returns to |
|-----|----------|---------|----------|------------|
| V-1 | resolved (was blocker) | Resolved in version 2: the owner confirmed the behavior. Original finding: One invalid field can give several `errors` entries. C-9 requires one entry per invalid field, and the plan states that one invalid value gives one entry. `username: ""` gives 3 entries, `username: "$"` gives 2, and a password of 65 `é` gives 2. The slice test uses only values that break one rule. If one entry per broken rule is the intent, the owner can clarify the requirement instead of changing code. | `CreateUserRequest.java:20-22,38-40`, `GlobalExceptionHandler.java:59`, `UserControllerTest.java:113`; probe requests against the running application | pear-plan (the fix can touch `GlobalExceptionHandler`, a "Do not change" item), or pear-ingest to clarify the requirement |
| V-2 | resolved (was blocker) | Resolved in version 2 by `7596bd6`. Original finding: The documented regeneration command does not exist. The approved plan v6 replaced it with `generateOpenApiDocs`, on the condition that the owner updates `AGENTS.md` before `pear-verify`. That update is missing. | `AGENTS.md:40,109`; `./gradlew updateOpenApiSpec` fails with "Task not found"; `plan.md`, "Human changes" | Project owner: apply the open "Human changes" item from pear-plan. No code change |
| V-3 | note | A duplicate email writes the email address to the application log at WARN. `AGENTS.md` forbids email addresses in logs. Hibernate logs the PostgreSQL error detail, and this endpoint is the first production path that triggers it. This is not in the blocker list because no C-n covers it. Fix it before merge. | `UserService.java:43`; log of `CreateUserIntegrationTest`: `org.hibernate.orm.jdbc.error : ... Key (lower(email::text))=(alice@example.com) already exists.` | pear-plan |
| V-4 | note | A `name` with a NUL character (`\u0000`) passes validation and gives `500`, because PostgreSQL rejects it. The task has no rule for this input. | `CreateUserRequest.java:43-44`; probe request | pear-plan |
| V-5 | note | The operation description has a typo, "email password" without a comma. It also no longer says what the operation returns, which the task asks for, or that the admin username is reserved. `df39412` removed this text, and `implement.md` does not record it as a deviation from S-20. | `UserController.java:29-33`, `docs/api/openapi.yaml` | pear-implement (then regenerate the spec) |
| V-6 | note | The spec declares `UserResponse.name` as a plain `string`, but the API returns `null` when it is not set. Only the description mentions it, so generated clients can treat it as non-null. | `UserResponse.java:17-18`, `docs/api/openapi.yaml` (`UserResponse`) | pear-implement |
| V-7 | note | The first `api` class now exists, so the comment that asks to remove `allowEmptyShould` applies. The plan lists this under "Not planned". | `ArchitectureTest.java:127-128` | none, follow-up |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial verification |
| 2 | Re-verified `7596bd6` after owner feedback: "V-1: the behaviour is actually correct, the phrasing of C-9 is wron" and "V-2: updated". V-1 and V-2 resolved, C-9 and C-24 changed to honored, verdict changed to GO. The gate was re-run. `research.md` and `plan.md` keep the old wording of C-9, because this phase changes only `verify.md`. V-3 to V-7 are unchanged. |
