---
task_id: T10
phase: pr
version: 1
based_on_verify_version: 1
status: complete
pr_url: https://github.com/pereira-a/sky-project/pull/8
pr_number: 8
state: draft
base: main
head: feature/T10
created_at: 2026-12-22T01:16:04Z
model: deepseek-flash
---

# PR: T10 - Delete user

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

`feat: delete user by username (T10)`

## Description (as submitted)

## Summary

Adds `DELETE /api/v1/users/{username}` so the admin can delete a user and all external projects of that user. Any other caller gets `403`. A missing user returns `404` with the `user-not-found` problem.

**Task file:** T10 - Delete user

## Key changes

- **api**: `UserController` gains `DELETE /api/v1/users/{username}` with springdoc annotations. The response is `204` with no body.
- **security**: `SecurityConfiguration` allows only `ROLE_ADMIN` on `DELETE /api/v1/users/**`.
- **service**: `UserService.deleteUser` finds the user ignoring letter case and deletes the row in one transaction. The database cascade deletes the external projects.
- **docs**: regenerated `docs/api/openapi.yaml`, with only the new operation.
- **tests**: unit tests in `UserServiceTest`, slice tests in `UserControllerTest` and `DeleteUserIntegrationTest`.

## Acceptance criteria

| Criterion | Proven by |
|-----------|-----------|
| AC-1 `./gradlew build` exits 0 | full build, 183 tests |
| AC-2 `UserService.deleteUser` unit tests | `UserServiceTest` (2 new tests) |
| AC-3 controller slice tests | `UserControllerTest` (5 new tests) |
| AC-4 `DeleteUserIntegrationTest` | `DeleteUserIntegrationTest` (9 tests) |
| AC-5 spec diff adds only the endpoint | `OpenApiSpecIntegrationTest` |
| AC-6 branch, commits and draft PR | branch `feature/T10` |

## How to verify

1. Run `mise exec -- ./gradlew build`. Expect exit 0 and 183 tests.
2. When the app is not running, run `mise exec -- ./gradlew bootRun`.
3. Create a user with `curl -i -u sky:sky -X POST http://localhost:8080/api/v1/users -H 'Content-Type: application/json' -d '{"username":"alice","email":"alice@example.com","password":"correct-horse-battery","name":"Alice"}'`. Expect `201`.
4. As a regular user, delete `alice` with `curl -i -u alice:correct-horse-battery -X DELETE http://localhost:8080/api/v1/users/alice`. Expect `403`.
5. As the admin, delete `alice` with `curl -i -u sky:sky -X DELETE http://localhost:8080/api/v1/users/alice`. Expect `204` with an empty body.
6. As the admin, read `alice` with `curl -i -u sky:sky http://localhost:8080/api/v1/users/alice`. Expect `404` with type `#user-not-found`.
7. To check the spec, run `mise exec -- ./gradlew generateOpenApiDocs` with Docker running and port 8080 free. Expect exit 0 and no diff in `docs/api/openapi.yaml`.

## Related ADRs and tasks

- **ADRs:** ADR-004, ADR-006, ADR-007, ADR-008, ADR-009
- **Tasks:** depends on T09

## Notes for reviewers

- Deleting external projects relies on the existing `on delete cascade`; this PR adds no migration.

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened as draft (#8) |
