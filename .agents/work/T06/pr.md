---
task_id: T06
phase: pr
version: 1
based_on_verify_version: 1
status: complete
pr_url: https://github.com/pereira-a/sky-project/pull/4
pr_number: 4
state: draft
base: main
head: feature/T06
created_at: 2026-12-21T17:00:00Z
model: deepseek-flash
---

# PR: T06 - Error handling

## Conventions used

| Part | Source |
|------|--------|
| Title format | AGENTS.md |
| Description sections | repo PR template (`.github/pull_request_template.md`) |
| Labels | AGENTS.md (none) |
| Reviewers | AGENTS.md (none) |
| Base branch | AGENTS.md (`main`) |
| Draft policy | AGENTS.md (open as draft) |
| Task link format | AGENTS.md (none) |

## Title

`feat: add RFC 9457 error handling (T06)`

## Description (as submitted)

## Summary

Adds the shared RFC 9457 error handling for the API. Every error returns `application/problem+json` with `type`, `title`, `detail`, `status` and `instance`.

**Task file:** T06 - Error handling

## Key changes

- **error:** `ApiException` is the base exception for domain errors. Subclasses set status, slug, title and detail. `ProblemProperties` holds `sky.problems.base-uri`.
- **error:** `GlobalExceptionHandler` maps `ApiException`, validation failures, malformed JSON, unknown fields, wrong types and unexpected exceptions to `ProblemDetail`. It extends `ResponseEntityExceptionHandler` and normalizes Spring MVC errors such as 404, 405, 406 and 415.
- **error:** `ProblemDetailResponseWriter` writes a `ProblemDetail` to the servlet response. Its body and content type match the advice.
- **error:** Logs 4xx at `WARN` with the path and exception name. Logs 5xx at `ERROR` with the stack trace. Client details stay generic.
- **config:** `application.yml` enables ProblemDetails, fails on unknown JSON fields and sets `sky.problems.base-uri`.
- **docs:** `docs/api/problems.md` explains the format and how to add a catalogue entry.
- **tests:** `ArchitectureTest` rule, `@WebMvcTest` slice tests for every error path and unit tests for the response writer.

## How to verify

```bash
./gradlew spotlessCheck
./gradlew compileJava compileTestJava
./gradlew test
```

All three commands exit 0 and 60 tests pass. `./gradlew build` runs the same checks plus the Testcontainers tests and exits 0.

## Related ADRs and tasks

- **ADRs:** ADR-007, ADR-002, ADR-008
- **Tasks:** none

## Notes for reviewers

- `401` and `403` handlers belong to the security filter chain and are out of scope for T06.
- Slice tests run without Spring Security, per project owner decision.
- Feature exceptions are out of scope. Each feature task adds its own `ApiException` subclass.
- No new dependencies.

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened |
