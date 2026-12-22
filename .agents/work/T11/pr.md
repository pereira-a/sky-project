---
task_id: T11
phase: pr
version: 1
based_on_verify_version: 3
status: complete
pr_url: https://github.com/pereira-a/sky-project/pull/9
pr_number: 9
state: draft
base: main
head: feature/T11
created_at: 2026-12-22T02:50:00Z
model: deepseek-flash
---

# PR: T11 - Add external project

## Conventions used

| Part | Source |
|------|--------|
| Title format | AGENTS.md (`<type>: <summary> (<task-id>)`) |
| Description sections | repo PR template (`.github/pull_request_template.md`) |
| Labels | AGENTS.md (none) |
| Reviewers | AGENTS.md (none) |
| Base branch | AGENTS.md (`main`) |
| Draft policy | AGENTS.md (open as draft) |

## Title

`feat: add external project endpoint (T11)`

## Description (as submitted)

## Summary

Add `POST /api/v1/users/{username}/external-projects` for `ROLE_USER`. A user can add an external project to their own user only. The admin gets `403`. Any other username returns the same `404` as an unknown username.

**Task file:** T11 - Add external project

## Key changes

- **api:** Add `ExternalProjectController`, `AddExternalProjectRequest` and `ExternalProjectResponse`.
- **service:** Add `ExternalProjectService` with its command, result and exception family.
- **service:** Add `Caller.isSelf` and `UserService.getUserId`.
- **security:** Allow `POST /api/v1/users/*/external-projects` for `ROLE_USER` only.
- **docs:** Add the `external-project-already-exists` problem entry and regenerate `docs/api/openapi.yaml`.

## How to verify

1. Start with a clean clone and Docker running.
2. Run `mise exec -- ./gradlew build` and check it exits `0`.
3. Run `mise exec -- ./gradlew test --tests "*ExternalProjectControllerTest"` and check all tests pass.
4. Run `mise exec -- ./gradlew test --tests "*AddExternalProjectIntegrationTest"` and check all tests pass.

## Related ADRs and tasks

- **ADRs:** ADR-004, ADR-005, ADR-006, ADR-007, ADR-008, ADR-009
- **Tasks:** depends on T09 and T10, unblocks T12

## Notes for reviewers

- AC-4 is partly met by design. Per ADR-009 (plan DR-3), the slice tests for an unknown field, malformed JSON and `415` are omitted. `GlobalExceptionHandlerTest` covers this generic behavior once for the whole API.
- This endpoint gives the admin `403`, as the task requires. ADR-006 and ADR-007 say an admin can act on any user. A superseding ADR is advisable (plan DR-4).
- The service also refuses the admin through `Caller.isSelf`, so it does not rely on the filter chain alone.

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened |
