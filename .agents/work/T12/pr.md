---
task_id: T12
phase: pr
version: 1
based_on_verify_version: 1
status: complete
pr_url: https://github.com/pereira-a/sky-project/pull/10
pr_number: 10
state: draft
base: main
head: feature/T12
created_at: 2026-12-22T12:25:34Z
model: deepseek-flash
---

# PR: T12 - List external projects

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

`feat: add list external projects endpoint (T12)`

## Description (as submitted)

## Summary

Add `GET /api/v1/users/{username}/external-projects` for any authenticated caller. A user lists their own external projects, and the admin lists any existing user's. Any other request returns the same `404` as an unknown username.

**Task file:** T12 - List external projects

## Key changes

- **api:** Add `ExternalProjectList` and the `GET` operation to `ExternalProjectController`.
- **service:** Add `ExternalProjectService.listExternalProjects` in a read-only transaction, with the same access rule as `UserService.getUser`.
- **service:** Make the `ExternalProjectService` class Javadoc generic.
- **docs:** Regenerate `docs/api/openapi.yaml`, including a generic `External projects` tag description.
- **tests:** Add unit tests, controller slice tests and `ListExternalProjectsIntegrationTest`.

## How to verify

1. Start with a clean clone and Docker running.
2. Run `mise exec -- ./gradlew build` and check it exits `0`.
3. Run `mise exec -- ./gradlew test --tests "*ExternalProjectControllerTest"` and check all tests pass.
4. Run `mise exec -- ./gradlew test --tests "*ListExternalProjectsIntegrationTest"` and check all tests pass.

## Related ADRs and tasks

- **ADRs:** ADR-005, ADR-006, ADR-007, ADR-008, ADR-009
- **Tasks:** depends on T11

## Notes for reviewers

- The `docs/api/openapi.yaml` diff also changes the `External projects` tag description and moves that tag above `Users`. The user accepted this exception to AC-5 during plan review.
- The array example on `items` uses `examples` instead of `example`. The user accepted this annotation deviation during plan review.
- The slice tests check the exact keys of `items[0]` only. The integration tests compare whole response bodies, and both items use the same record.

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened |
