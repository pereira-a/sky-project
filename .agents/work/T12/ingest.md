---
task_id: T12
phase: ingest
version: 1
source: "file:<redacted>/Projects/Sky Project/Tasks/T12 - List external projects.md"
status: complete
gate: pass
open_questions: 0
blocking_questions: 0
assumptions: 3
created_at: 2026-12-22T02:56:31Z
model: deepseek-flash
---

# Ingest: T12 - List external projects

## Summary

T12 implements `GET /api/v1/users/{username}/external-projects` end to end, from controller to database. Any authenticated caller may list the external projects of the user named in the path: a user can list only their own (username lookup ignores case), the admin can list any existing user's, and any other request — another user's resources or an unknown username, including the admin username — gets the same `404` (`#user-not-found`) whose `detail` does not repeat the username. The response is `200` with an `ExternalProjectList` body `{ "items": [ ... ] }` of `ExternalProjectResponse` items ordered by `externalId` ascending, with no pagination, and the operation is documented in the controller and regenerated in `docs/api/openapi.yaml`.

## Acceptance criteria

Verbatim preamble from the task: "Run on a clean clone with Docker running:"

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew build` exits 0, including `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`. | yes | Build gate; run on a clean clone with Docker running. |
| AC-2 | Unit tests for `ExternalProjectService.listExternalProjects` prove that:<br>- a user lists their own projects, with the username in any letter case;<br>- the admin lists any user's projects;<br>- a user listing another user's projects gets `UserNotFoundException`, the same exception as for an unknown username, and the repository is never read for that user;<br>- a user with no projects gets an empty list. | yes | Nested bullets are represented with `<br>`; wording unchanged. |
| AC-3 | Controller slice tests for `GET /api/v1/users/{username}/external-projects` prove:<br>- `200` with an `items` array, and no item has an internal id or user id;<br>- `200` with `items: []` when the service returns an empty list;<br>- `404` with type `#user-not-found` when the service throws `UserNotFoundException`;<br>- `401` without credentials. | yes | Nested bullets are represented with `<br>`; wording unchanged. |
| AC-4 | `ListExternalProjectsIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:<br>- a user lists exactly the projects they added through `POST .../external-projects`, ordered by `externalId`;<br>- the list contains only that user's projects, even when another user has projects with the same `externalId`;<br>- the admin lists any user's projects;<br>- a user with no projects gets `items: []`;<br>- a user listing another existing user's projects gets a `404` with the same `type`, `title` and `detail` as for an unknown username;<br>- the admin username returns `404`;<br>- a request without credentials returns `401`. | yes | Nested bullets are represented with `<br>`; wording unchanged. |
| AC-5 | The `docs/api/openapi.yaml` diff contains only this endpoint and the `ExternalProjectList` schema. | yes | Diff check. |
| AC-6 | Branch `feature/T12`, Conventional Commits, draft PR with the template filled in. | yes | Delivery/review check. |

## Scope

**In scope:**
- `GET /api/v1/users/{username}/external-projects`, any authenticated caller.
- Path lookup ignores case; the path value is not validated, and any value that does not match a user the caller may see returns `404`.
- Response `200 OK` with an `ExternalProjectList` body `{ "items": [ ... ] }`; each item is the `ExternalProjectResponse` from T11 with `externalId` and `name`, and no internal id or user id.
- Items are ordered by `externalId`, ascending. A user with no projects gets `200` with `items: []`; an unknown user gets `404`, never an empty list. No pagination: the full list is returned.
- Error behavior: `401` (`about:blank`) for no or wrong credentials; `404` (`#user-not-found`) when the user does not exist or belongs to another user and the caller is not the admin, with the same body in both cases and a `detail` that does not repeat the username. The admin is not a row in `tb_user`, so the admin username returns `404`, even for the admin.
- `externalproject.api`: `ExternalProjectController` gains the operation, `ExternalProjectList` wraps the items, and the `Caller` comes from the argument resolver.
- `externalproject.service`: `ExternalProjectService.listExternalProjects(Caller, String username)` returns a list of `ExternalProjectResult` in a read-only transaction; it throws the user feature's `UserNotFoundException` when `caller.canAccess(username)` is false or the user does not exist; it resolves the user's internal id through the user service, as in T11, and reads with `findByUserIdOrderByExternalIdAsc`.
- API documentation: the operation is documented like `POST .../external-projects` with `operationId`, summary, a description stating who may call it, the order of the items, that an empty list means the user has no projects, and that other users' resources return `404`, every status with when it happens, the `username` path parameter, and the `items` field with a description and an example.
- `docs/api/openapi.yaml` regenerated; the diff adds only this operation and the `ExternalProjectList` schema.
- Unit tests for `ExternalProjectService.listExternalProjects`, controller slice tests, and `ListExternalProjectsIntegrationTest`.
- Branch `feature/T12`, Conventional Commits, draft PR with the template filled in.

**Out of scope:**
- Pagination, filtering and sorting parameters.
- Retrieving, updating or deleting a single external project.

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| `T12 - List external projects.md` (task file, copied verbatim to `spec.md`) | The full task: description, endpoint behavior, error table, external project feature notes, API documentation notes, acceptance criteria, out of scope, dependencies and related ADRs. |
| ADR-005 - Identifiers (`docs/decisions/`) | Named by the task; primary keys never appear in the API and external projects are keyed by the client-supplied `externalId`. |
| ADR-006 - Authentication and authorization (`docs/decisions/`) | Named by the task; every endpoint except health needs authentication, the admin can act on any user, `404` when a caller asks for another user's resources, `403` only for operations that need a role. |
| ADR-007 - API conventions (`docs/decisions/`) | Named by the task; user path `/users/{username}`, case-insensitive path lookups, collections wrapped as `{ "items": [ ... ] }` so paging can be added later, status and problem `type` conventions. |
| ADR-008 - Testing strategy (`docs/decisions/`) | Named by the task; test levels and naming: unit tests with Mockito and AssertJ, `@WebMvcTest` slices, `@SpringBootTest` integration tests with real HTTP and Testcontainers. |
| ADR-009 - Test scope for endpoints (`docs/decisions/`) | Existing ADR; endpoint tests cover feature behavior, and generic behavior is tested once for the whole API. |
| `AGENTS.md` | Feature packages and one-way dependencies; a feature calls another feature's service, never its repository; `@Transactional` on service methods; controllers contain no business logic and never return entities; `ProblemDetail` advice; API contract rules (every endpoint documented in its controller; `docs/api/openapi.yaml` generated with `mise exec -- ./gradlew generateOpenApiDocs` and committed in the same PR); `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`; branch, commit and PR conventions. |
| `.agents/work/T11/` (`ingest.md`, `pr.md`) | T11 delivered `POST /api/v1/users/{username}/external-projects`, `ExternalProjectService`, `ExternalProjectResponse`, `ExternalProjectController`, the `external-project-already-exists` problem entry and its tests and docs; merged to `main` (PR #9, merge commit `5a4cb6e`). |
| `.agents/work/T09/` and `.agents/work/T10/` (`ingest.md`) | `GET /api/v1/users/{username}` and `DELETE /api/v1/users/{username}` delivered `UserNotFoundException` with the `user-not-found` problem entry, case-insensitive username lookup, `Caller`, and shared OpenAPI error responses; both merged to `main` (PR #7 and PR #8). |
| `docs/api/problems.md` | Problem catalogue already lists `user-not-found` (404, "User not found"), the slug this endpoint returns; no new entry is needed. |
| `Planned Tasks and ADR.md` (vault planning note) | Named by the task. No additional requirement taken from it. |
| `Sky - Java Developer Exercise.pdf` | Named as related documentation by the task (not re-read in ingest). |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | T11 - Add external project (`POST .../external-projects`, `ExternalProjectResponse`, `ExternalProjectService`, `externalproject` feature packages; task frontmatter `FINISHTOSTART`) | task | merged to `main` (PR #9, merge commit `5a4cb6e`) | no |
| D-2 | ADR-005, ADR-006, ADR-007, ADR-008 (and ADR-009 - Test scope for endpoints) | decision | present in `docs/decisions/`, applied by T01-T11 | no |
| D-3 | PostgreSQL in Testcontainers and Docker for the integration test and `./gradlew build` | infra | available (used by T05, T07, T08, T09, T10 and T11 tests) | no |

## Open questions

None.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-1 | The ascending order of `externalId` follows the PostgreSQL database collation, because the task names the repository read as `findByUserIdOrderByExternalIdAsc` and states no collation or case rule for the order. | The task fixes the sort field and direction and names the repository method; no collation rule is stated, and `externalId` comparison is exact per T11. | low |
| A-2 | `ExternalProjectList` is a response record with a single `items` field of `ExternalProjectResponse` items and no other members (no count, totals or links). | The task states the body is `{ "items": [ ... ] }` and names the schema `ExternalProjectList`; ADR-007 says paging or totals can be added later without breaking clients. | low |
| A-3 | Per ADR-009, generic HTTP behavior (`406`, `415`, malformed input) is not repeated for this endpoint beyond what AC-2 to AC-4 list, while the `401` cases are tested because the ACs list them explicitly. | ADR-009 assigns generic behavior to shared test classes; AC-3 and AC-4 explicitly require the `401` cases. | low |

## Hints for research

- `externalproject` package from T11: `ExternalProjectController` and its documentation style (tag, `operationId`, summary, description, statuses, parameter and field annotations), `ExternalProjectResponse`, the mapping between service records and DTOs, `ExternalProjectService` and its dependency on the user service, the repository and existing derived query methods.
- `externalproject.service` error handling from T11: how `UserNotFoundException` is thrown for an unknown user and for another user's resources, and how the user's internal id is resolved through the user service without leaving the service layer.
- `common.security`: `Caller` and `canAccess` (the admin and own-username rules, case-insensitive username match), the `Caller` argument resolver, and the `SecurityFilterChain` rules — whether `GET /api/v1/users/*/external-projects` needs an explicit rule or is covered by the authenticated default.
- `user.api` and `user.service`: `UserService` lookup methods (case-insensitive), `UserResult`, `UserNotFoundException` and its `ProblemDetail` mapping to `#user-not-found`, and the existing `GET`/`DELETE` user endpoint documentation.
- `common.error`: the single `@RestControllerAdvice` and how `UserNotFoundException` becomes the `404` body with the `detail` that does not repeat the username.
- `common.openapi` and `OpenApiConfiguration`: reusable error responses, the `username` path parameter documentation, security requirement style, collection-schema conventions, and the rules enforced by `OpenApiConventionsTest`.
- `docs/api/openapi.yaml` and `docs/api/problems.md`: the committed spec state after T11, and the regeneration command `mise exec -- ./gradlew generateOpenApiDocs` (needs Docker) from `AGENTS.md`.
- Test infrastructure: Testcontainers configuration, fixtures in `fixtures/` (user and external project builders), test admin properties, how `AddExternalProjectIntegrationTest` and `RetrieveUserIntegrationTest` perform real HTTP and Basic authentication and assert `ProblemDetail` `type`, `title` and `detail`, and `ExternalProjectControllerTest`/`ExternalProjectServiceTest` for the existing unit and slice test patterns.
- `ArchitectureTest`: feature-layer rules (`externalproject.service` calls `user.service`, never `user.persistence`) and the Swagger annotation rule that the new documentation must satisfy.
- ADRs: ADR-005 (no internal ids in the API), ADR-006 (authentication required, admin acts on any user, `404` for other users' resources, `403` only for role-gated operations), ADR-007 (wrapped collections, status and problem details, case-insensitive paths), ADR-008 (test levels and naming), ADR-009 (test scope for endpoints).
- Repository state: `main` contains T11 (PR #9 merged, merge commit `5a4cb6e`); the working tree is clean on `main`. Implementation starts `feature/T12` from `main`.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest from spec `T12 - List external projects.md`. Gate is `pass`. |
