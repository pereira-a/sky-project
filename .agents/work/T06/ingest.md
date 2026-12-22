---
task_id: T06
phase: ingest
version: 2
source: "file:<redacted>/Projects/Sky Project/Tasks/T06 - Error handling.md"
status: complete
gate: pass
open_questions: 0
blocking_questions: 0
assumptions: 1
created_at: 2026-12-21T15:31:05Z
model: mistral-5-nano
---

# Ingest: T06 - Error handling

## Summary

T06 defines the reusable error-handling foundation in `common.error`: the required configuration, `ApiException` extension point, ProblemDetail advice and servlet response writer, problem catalogue, architecture rule and tests. The owner clarified that feature exception coverage is deferred to feature tasks, with at most one example exception if needed; T03 is non-blocking for T06 and the required ADRs are approved.

## Acceptance criteria

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew build` exits 0. | yes | Build gate. |
| AC-2 | `ArchitectureTest` passes, including the new rule. | yes | Test gate. |
| AC-3 | Controller slice tests, using a controller that exists only in the test sources, prove that:<br>- a thrown `ApiException` subclass returns its status, `type` built from the base URI and slug, title, detail and `instance`;<br>- a body that fails validation returns `400` with one `errors` entry per invalid field;<br>- malformed JSON, an unknown field and a wrong type each return `400` with a generic detail;<br>- an unknown route returns `404`, an unsupported method `405`, a wrong `Accept` `406` and a wrong `Content-Type` `415`;<br>- an unexpected exception returns `500` with a generic detail and no exception class name or message;<br>- every error response is `application/problem+json` and has `instance` set to the request path. | yes | Nested bullets are represented with `<br>`; wording is unchanged. |
| AC-4 | A unit test proves that the servlet response writer produces the same body and content type as the controller advice. | yes | Unit test. |
| AC-5 | Adding a new `ApiException` subclass in a test needs no change to the handler to be rendered correctly. | yes | Extensibility test. |
| AC-6 | `docs/api/problems.md` exists and explains how to add an entry. | yes | Documentation/review check. |
| AC-7 | Production code changes only in `common.error`, `application.yml` and `docs/api/problems.md`. | yes | File-scope review check. |
| AC-8 | Branch `feature/T06`, Conventional Commits, draft PR with the template filled in. | yes | Delivery/review check. |

## Scope

**In scope:**
- The common error-handling mechanism in `common.error`, following ADR-007 and RFC 9457 `ProblemDetail` as `application/problem+json`.
- The configuration in `application.yml`: `spring.mvc.problemdetails.enabled: true`, `spring.jackson.deserialization.fail-on-unknown-properties: true`, and `sky.problems.base-uri` with the catalogue URI stated in the task.
- The `ApiException` extension point, its problem-type format, and the `docs/api/problems.md` catalogue with an explanation and an empty list.
- One `@RestControllerAdvice` and the servlet response writer with the source mappings, response fields, content type, logging and sensitive-detail restrictions stated in the task.
- The `ArchitectureTest` rule and the tests described by AC-2 through AC-5.
- The build, documentation and delivery requirements in AC-1 and AC-6 through AC-8.

**Out of scope:**
- Feature exceptions such as user not found or email already registered. Each feature task adds its own.
- The `401` and `403` handlers of the security filter chain.
- Translating database exceptions into domain exceptions. That happens in the services.

**Owner clarification (Q-1):** T06 is foundation only. It does not need to cover future feature exceptions; if an example is needed, create only one exception.

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| `T06 - Error handling.md` (verbatim copy: `.agents/work/T06/spec.md`) | Task description, configuration, extension point, handler mappings, out-of-scope statements, acceptance criteria and dependencies. |
| `T03 - API contract.md` | Initially treated as a blocker; the owner confirmed in v2 that T03 is non-blocking for T06. T03 remains `open` with acceptance criteria `_To be refined._`. |
| `ADR-007 - API conventions.md` (vault copy and `docs/decisions/`) | RFC 9457 error format, configuration, problem-type and `instance` conventions, and error-handling constraints. The updated vault note records `decision: approved`; the repo copy contains the decision. The planning document's `Proposed` label is stale. |
| `ADR-002 - Architecture and quality gates.md` | Feature-package boundaries, `ArchitectureTest` enforcement and quality-gate context. The updated vault note records `decision: approved`. |
| `ADR-008 - Testing strategy.md` | Unit-test and controller-slice-test levels, tools and expectations. The updated vault note records `decision: approved`. |
| `Planned Tasks and ADR.md` | Execution order and an older T06 summary that names feature exceptions; its `Proposed` ADR labels are stale after owner approval. |
| `Sky - Java Developer Exercise.pdf` | Original brief covering exception handling, REST API design, response formats and unit testing. |
| `docs/api/problems.md` | Catalogue target named by T06; it is not present at ingest and is to be created by this task. |
| `AGENTS.md` | Only Accepted ADRs are binding; task, branch, PR and `.agents/work/` conventions. |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | T03 - API contract | task | Non-blocking for T06 per owner clarification (v2); the source body still lists it | no |
| D-2 | ADR-007 - API conventions | ADR (decision) | Approved in the updated vault note; repo decision present | no |

The current T06 frontmatter no longer lists T03, while its body still does; the owner confirmed that T03 is non-blocking for T06. ADR-002 and ADR-008 are related approved material, not additional T06 blockers. No service, team, feature-flag or infrastructure dependency is stated.

## Open questions

| ID  | Question | Blocking | Who can answer |
|-----|----------|----------|----------------|
| Q-1 | `Planned Tasks and ADR.md` lists T06 as including `UserNotFound`, `EmailAlreadyExists` and `ExternalProjectAlreadyExists`, but the T06 spec explicitly says that this task defines no feature exceptions and lists them as out of scope. Which scope is authoritative? | resolved | Project owner / task owner (Human) |
| Q-2 | T03 - API contract is a FINISHTOSTART blocker but is still `open` with acceptance criteria `_To be refined._`. Must T03 be completed before T06, or may T06 start without the finalized API contract? | resolved | Project owner / T03 owner (Human) |
| Q-3 | ADR-007 - API conventions is a FINISHTOSTART blocker and is `Proposed` in the planning document (the task note says `done` / `decision: proposed`). Has it been accepted, or must T06 wait for acceptance? | resolved | Project owner / ADR-007 owner |

Q-1 is resolved in version 2: T06 is foundation only, with at most one example exception if needed.

Q-2 is resolved in version 2: the owner confirmed that T03 is non-blocking for T06; the mention of T04 was a typo. The task source was not edited.

Q-3 is resolved in version 2: ADR-007 and the related ADRs are approved, and their decisions are present in the repo ADR folder. The planning document still says `Proposed` and was not edited.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|------|---------------|
| A-1 | The owner-confirmed approved ADR notes are treated as the approved/accepted ADRs required by AGENTS.md, notwithstanding stale `Proposed` labels in Planned Tasks and ADR.md and missing status fields in repo copies. | The owner explicitly confirmed approval, and the ADR decisions are present in `docs/decisions/`. | low |

## Hints for research

- T03's finalized API contract and `docs/api/problems.md` when they become available.
- `common.error`, `application.yml`, `ArchitectureTest`, the existing security filter chain and test-only controller patterns.
- ADR-007 error conventions; ADR-002 architecture and quality gates; ADR-008 unit and controller-slice testing.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest |
| 2 | Applied owner feedback: Q-1 foundation-only scope with at most one example exception if needed; Q-2 confirmed T03 is non-blocking for T06 (the T04 mention was a typo); Q-3 recorded the ADRs as approved and present in the repo ADR folder. Updated `spec.md` from the current T06 source, changed the gate to `pass`, and retained resolved questions for traceability. Not applied: did not edit the task source or the stale `Planned Tasks and ADR.md`; its remaining T03 entry and `Proposed` ADR labels were left unchanged.
