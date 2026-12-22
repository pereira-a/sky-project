---
task_id: T09
phase: pr
version: 1
based_on_verify_version: 2
status: complete
pr_url: https://github.com/pereira-a/sky-project/pull/7
pr_number: 7
state: draft
base: main
head: feature/T09
created_at: 2026-12-22T00:19:06Z
model: deepseek-flash
---

# PR: T09 - Retrieve user

## Conventions used

| Part | Source |
|------|--------|
| Title format | AGENTS.md (`<type>: <summary> (<task-id>)`) |
| Description sections | repo PR template (`.github/pull_request_template.md`), plus an "Acceptance criteria" section from the skill default |
| Labels | AGENTS.md (none) |
| Reviewers | AGENTS.md (none) |
| Base branch | AGENTS.md (`main`) |
| Draft policy | AGENTS.md (open as draft) |

## Title

`feat: retrieve user by username (T09)`

## Description (as submitted)

## Summary

Adds `GET /api/v1/users/{username}` so a user can read their own user and the admin can read any user. Any other request returns the same `404` as an unknown username. Documents the operation in the problem catalogue and the OpenAPI spec.

**Task file:** T09 - Retrieve user

## Key changes

- **api**: `UserController` gains `GET /api/v1/users/{username}` with springdoc annotations. The response is `UserResponse`, without password or hash.
- **service**: `UserService.getUser` checks the caller with `Caller.canAccess` before reading the user. `UserNotFoundException` gives the same `404` for an unknown user and for another caller's user.
- **docs**: `user-not-found` in `docs/api/problems.md` and the regenerated `docs/api/openapi.yaml`.
- **tests**: unit tests in `UserServiceTest`, slice tests in `UserControllerTest` and `RetrieveUserIntegrationTest`.

## Acceptance criteria

| Criterion | Proven by |
|-----------|-----------|
| AC-1 `./gradlew build` exits 0 | full build, 165 tests |
| AC-2 `UserService.getUser` unit tests | `UserServiceTest` (5 new tests) |
| AC-3 controller slice tests | `UserControllerTest` (4 new tests) |
| AC-4 `RetrieveUserIntegrationTest` | `RetrieveUserIntegrationTest` (7 tests) |
| AC-5 spec diff adds only the endpoint | `OpenApiSpecIntegrationTest` |
| AC-6 `docs/api/problems.md` lists `user-not-found` | `docs/api/problems.md` |
| AC-7 branch, commits and draft PR | branch `feature/T09` |

## How to verify

1. Run `mise exec -- ./gradlew build`. Expect exit 0 and 165 tests.
2. When the app is not running, run `mise exec -- ./gradlew bootRun`.
3. Create a user with `curl -i -u sky:sky -X POST http://localhost:8080/api/v1/users -H 'Content-Type: application/json' -d '{"username":"alice","email":"alice@example.com","password":"correct-horse-battery","name":"Alice"}'`. Expect `201`.
4. Read the user with `curl -i -u alice:correct-horse-battery http://localhost:8080/api/v1/users/alice`. Expect `200` and a body without `password`.
5. Read the user again with `curl -i -u alice:correct-horse-battery http://localhost:8080/api/v1/users/ALICE`. Expect `200`.
6. To check the spec, run `mise exec -- ./gradlew generateOpenApiDocs` with Docker running and port 8080 free. Expect exit 0 and no diff in `docs/api/openapi.yaml`.

## Related ADRs and tasks

- **ADRs:** ADR-005, ADR-006, ADR-007, ADR-008, ADR-009
- **Tasks:** depends on T08

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened as draft (#7); "Notes for reviewers" section removed on user request |
