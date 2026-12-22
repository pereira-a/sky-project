---
task_id: T11
phase: ingest
version: 1
source: "file:<redacted>/Projects/Sky Project/Tasks/T11 - Add external project.md"
status: complete
gate: pass
open_questions: 0
blocking_questions: 0
assumptions: 4
created_at: 2026-12-22T01:20:07Z
model: deepseek-flash
---

# Ingest: T11 - Add external project

## Summary

T11 implements `POST /api/v1/users/{username}/external-projects` end to end, restricted to `ROLE_USER` in the security filter chain, so a user can add an external project only to their own user; the admin gets `403`, and any other username than the caller's own returns the same `404` as an unknown username. The service resolves the user through the user service, relies on the `(user_id, external_id)` unique constraint and the user foreign key to detect duplicates and a user deleted in between, and translates those violations into domain errors. The task also adds `Caller.isSelf`, the `ExternalProjectException` family, the `external-project-already-exists` problem entry, the controller documentation with a new `External projects` tag, the regenerated `docs/api/openapi.yaml`, and unit, controller slice and integration tests.

## Acceptance criteria

Verbatim preamble from the task: "Run on a clean clone with Docker running:"

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew build` exits 0, including `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`. | yes | Build gate; run on a clean clone with Docker running. |
| AC-2 | A unit test for `Caller.isSelf` proves it is true for the same username in any letter case, and false for another user and for the admin. | yes | |
| AC-3 | Unit tests for `ExternalProjectService.addExternalProject` prove that:<br>- a user adds a project to their own user, with the username in any letter case;<br>- a user adding to another user gets `UserNotFoundException`, the same exception as for an unknown username, and nothing is saved;<br>- an admin `Caller` gets `UserNotFoundException`, and nothing is saved;<br>- a violation of the unique constraint becomes `ExternalProjectAlreadyExistsException`, a violation of the foreign key becomes `UserNotFoundException`, and any other violation is rethrown unchanged. | yes | Nested bullets are represented with `<br>`; wording unchanged. |
| AC-4 | Controller slice tests for `POST /api/v1/users/{username}/external-projects` prove:<br>- `201` with `Location` and the response body, and the body has no internal id or user id;<br>- `400` with one `errors` entry per invalid field, for each rule in the request table;<br>- `400` for an unknown field and for malformed JSON;<br>- `401` without credentials;<br>- `403` for the admin;<br>- `404` with type `#user-not-found` and `409` with type `#external-project-already-exists`, when the service throws them;<br>- `415` for a body that is not JSON. | yes | Nested bullets are represented with `<br>`; wording unchanged. See A-1. |
| AC-5 | `AddExternalProjectIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:<br>- a user adds a project to their own user, and the row is stored with their user id;<br>- the admin gets `403` for an existing user, an unknown username and the admin username, and nothing is saved;<br>- adding the same `externalId` twice to one user returns `201`, then `409`;<br>- two users can each add the same `externalId`;<br>- an `externalId` that differs only in letter case is a different project;<br>- a user adding to another existing user gets a `404` with the same `type`, `title` and `detail` as for an unknown username, and nothing is saved;<br>- a request without credentials returns `401`;<br>- two concurrent requests with the same user and `externalId` return one `201` and one `409`. | yes | Nested bullets are represented with `<br>`; wording unchanged. |
| AC-6 | The `docs/api/openapi.yaml` diff contains only this endpoint and the components it needs. | yes | Diff check. |
| AC-7 | `docs/api/problems.md` lists `external-project-already-exists`. | yes | |
| AC-8 | Branch `feature/T11`, Conventional Commits, draft PR with the template filled in. | yes | Delivery/review check. |

## Scope

**In scope:**
- `POST /api/v1/users/{username}/external-projects`, `ROLE_USER` only; the role rule is enforced in the security filter chain before the controller.
- Path lookup ignores case; the path value is not validated, and any value that is not the caller's own username returns `404`.
- Request `AddExternalProjectRequest`: `externalId` (required, 1 to 200 characters, not blank) and `name` (required, 1 to 120 characters, not blank).
- Response `201 Created` with `Location: /api/v1/users/{username}/external-projects/{externalId}` (`externalId` percent-encoded) and an `ExternalProjectResponse` body with `externalId` and `name`; no internal id or user id.
- `externalId` is stored as given and compared exactly, matching the `(user_id, external_id)` unique constraint; two users can add the same `externalId`.
- Error behavior: `400` (`about:blank`, `errors` for invalid fields) for invalid or missing fields, unknown fields and malformed JSON; `401` (`about:blank`) for no or wrong credentials; `403` (`about:blank`) when the caller is the admin for any username, existing or not; `404` (`#user-not-found`) when the user does not exist or is not the caller, with the same body in both cases and a `detail` that does not repeat the username; `409` (`#external-project-already-exists`) when the user already has a project with this `externalId`; `415` (`about:blank`) when the body is not `application/json`.
- `common.security`: the filter chain gains `POST /api/v1/users/*/external-projects` as `ROLE_USER` only; `Caller` gains `isSelf(String username)`, true only when the username matches the caller's ignoring case and false for the admin.
- `externalproject.api`: `ExternalProjectController` mapped under `/api/v1/users/{username}/external-projects`, with `AddExternalProjectRequest`, `ExternalProjectResponse` and the mapping to the service records; `Caller` comes from the argument resolver.
- `externalproject.service`: `ExternalProjectService.addExternalProject(Caller, String username, AddExternalProjectCommand)` returns `ExternalProjectResult` in one transaction; throws `UserNotFoundException` when `caller.isSelf(username)` is false or the user does not exist and saves nothing; does not rely on the filter chain alone, so the admin is also refused here; resolves the user through the user service, never the user repository; the user service gains a method that returns a user's internal id by username and the id never leaves the service layer; translates a `uk_tb_user_external_project_user_id_external_id` violation into `ExternalProjectAlreadyExistsException` and an `fk_tb_user_external_project_tb_user` violation into `UserNotFoundException`, leaving any other violation untranslated; `ExternalProjectException` extends `ApiException` and `ExternalProjectAlreadyExistsException` extends it.
- `docs/api/problems.md` gains `external-project-already-exists`.
- API documentation: a new `External projects` tag with a resource description; the operation documented with `operationId`, summary, a description stating only a user may add projects to their own user, the admin gets `403`, `externalId` is unique per user and other users' resources return `404`, every status with when it happens, the `username` path parameter, and every request and response field with description, example and constraints.
- `docs/api/openapi.yaml` regenerated; the diff adds only this operation, its schemas, the tag and the `external-project-already-exists` reference.
- Unit tests for `Caller.isSelf` and `ExternalProjectService.addExternalProject`, controller slice tests, and `AddExternalProjectIntegrationTest`.
- Branch `feature/T11`, Conventional Commits, draft PR with the template filled in.

**Out of scope:**
- Listing external projects (T12).
- Retrieving, updating or deleting a single external project. The `Location` header points to a resource with no `GET` yet.

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| `T11 - Add external project.md` (task file, copied verbatim to `spec.md`) | The full task: description, endpoint, request table, error table, security and external project feature notes, API documentation notes, acceptance criteria, out of scope, dependencies and related ADRs. |
| ADR-004 - Persistence and migrations (`docs/decisions/`) | Named by the task; schema changes are new Flyway migrations. |
| ADR-005 - Identifiers (`docs/decisions/`) | Named by the task; identifiers and the client-chosen external project key. |
| ADR-006 - Authentication and authorization (`docs/decisions/`) | Named by the task; role rules in the security filter chain, the admin can act on any user, `404` when a caller asks for another user's resources, `403` for operations that need a role. |
| ADR-007 - API conventions (`docs/decisions/`) | Named by the task; user path `/users/{username}`, case-insensitive path lookups, status and error conventions, problem `type` forms. |
| ADR-008 - Testing strategy (`docs/decisions/`) | Named by the task; test levels and naming: unit tests with Mockito and AssertJ, `@WebMvcTest` slices, `@SpringBootTest` integration tests with real HTTP and Testcontainers. |
| ADR-009 - Test scope for endpoints (`docs/decisions/`) | Existing accepted ADR; endpoint tests cover feature behavior and role rules, generic behavior is tested once for the whole API. |
| `AGENTS.md` | Feature packages and one-way dependencies; `@Transactional` on service methods; controllers contain no business logic; one base exception per feature; `ProblemDetail` advice; API contract rules (every endpoint documented in its controller; `docs/api/openapi.yaml` generated with `mise exec -- ./gradlew generateOpenApiDocs` and committed in the same PR); `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`; branch, commit and PR conventions. |
| `.agents/work/T09/` (`ingest.md`, `pr.md`) | T09 delivered `GET /api/v1/users/{username}`, `UserNotFoundException` with the `user-not-found` problem entry, `Caller`, and the endpoint documentation style; T09 is merged to `main` (PR #7, merge commit `e6871dd`). |
| `.agents/work/T10/` (`ingest.md`) | T10 delivered `DELETE /api/v1/users/{username}` and is merged to `main` (PR #8, merge commit `a46a6b3`); shared OpenAPI error responses exist and the same tests/docs conventions apply. |
| `docs/api/problems.md` | Problem catalogue with `user-not-found`; this task adds `external-project-already-exists`. |
| `Planned Tasks and ADR.md` (vault planning note) | Named by the task. No additional requirement taken from it. |
| `Sky - Java Developer Exercise.pdf` | Named as related documentation by the task (not re-read in ingest). |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | T09 - Retrieve user (`UserNotFoundException`, `user-not-found` problem, case-insensitive lookup, `Caller`) | task | merged to `main` (PR #7, merge commit `e6871dd`) | no |
| D-2 | ADR-004, ADR-005, ADR-006, ADR-007, ADR-008 (and ADR-009 - Test scope for endpoints) | decision | in `docs/decisions/`, applied by T01-T10 | no |
| D-3 | PostgreSQL in Testcontainers and Docker for the integration test and `./gradlew build` | infra | available (used by T05, T07, T08, T09 and T10 tests) | no |

## Open questions

None.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-1 | Per ADR-009 and `AGENTS.md`, generic behavior (wrong credentials `401`, malformed JSON, unknown field, `415`) is tested once for the whole API in the existing shared test classes, while the slice tests of AC-4 cover the bullets it lists, including the endpoint's own validation rules, unknown field, malformed JSON and `415` because the task explicitly lists them. | `AGENTS.md` and ADR-009 assign generic behavior to shared classes; T08/T09/T10 ingests applied the same reading, and AC-4 names these cases explicitly. | low |
| A-2 | The username used in the `Location` header keeps the casing of the path as given (which equals the caller's username ignoring case). | The task says `Location: /api/v1/users/{username}/external-projects/{externalId}` without stating which casing to use; the path value is the natural source. | low |
| A-3 | The new user service method that returns a user's internal id by username follows the existing user service conventions for a missing user (throw `UserNotFoundException` or return `Optional`), as a purely internal design detail; the internal id never leaves the service layer. | The task fixes the behavior but not the signature; no public contract depends on it. | low |
| A-4 | `externalId` in the `Location` header is percent-encoded as a URI path segment, using the existing URI-building utilities of the project. | The task says "percent-encoded" without naming the encoding rule; path-segment encoding is the standard meaning. | low |

## Hints for research

- `common.security`: the `SecurityFilterChain` rules from T07-T10 (how `POST /api/v1/users` and `POST /api/v1/users/**` are expressed and how a role-only rule is written, and rule order for the new nested path), `Caller` and its `canAccess` method, the `Caller` argument resolver, and `AuthenticationIntegrationTest`.
- `user.api` and `user.service` from T08-T10: `UserController` and its documentation style, `UserService` lookup methods (case-insensitive), `UserResult`, `UserNotFoundException` and its `ProblemDetail` mapping, existing `Location` header construction, and the `UserService` unit tests.
- `externalproject` package and `src/main/resources/db/migration/`: the `tb_user_external_project` table, `uk_tb_user_external_project_user_id_external_id` and `fk_tb_user_external_project_tb_user` constraint names, the entity and repository, and existing tests/fixtures for external projects.
- `common.error`: the `ApiException` base class, the single `@RestControllerAdvice`, how SQL constraint violations are detected (`DataIntegrityViolationException` and constraint name extraction), and existing feature exception hierarchies (e.g. the user feature's base exception).
- `docs/api/problems.md`, `common.openapi` and `OpenApiConfiguration`: the `user-not-found` slug and `#user-not-found` type, the base-uri property, existing reusable error responses (`400`, `401`, `403`, `404`, `415`), the `username` path parameter documentation, the security requirement style, and the rules enforced by `OpenApiConventionsTest`.
- `docs/api/openapi.yaml` and the regeneration command in `AGENTS.md`: `mise exec -- ./gradlew generateOpenApiDocs` (needs Docker); the `OpenApiSpecIntegrationTest` failure message for the regeneration steps.
- Test infrastructure: Testcontainers configuration, fixtures in `fixtures/`, test admin properties, how `RetrieveUserIntegrationTest`/`DeleteUserIntegrationTest` perform real HTTP and Basic authentication, how problem `type` is asserted, and how concurrency is handled in existing tests (if any).
- `ArchitectureTest`: feature-layer rules (a feature never uses another feature's repository; `externalproject.service` calls `user.service`) and the Swagger annotation rule that the new documentation must satisfy.
- ADRs: ADR-004 (migrations, schema), ADR-005 (identifiers), ADR-006 (role rules in the filter chain, `403` vs `404`), ADR-007 (status table, problem details, case-insensitive paths), ADR-008 (test levels and naming), ADR-009 (test scope for endpoints).
- Repository state: `main` contains T09 and T10 (PR #7 and PR #8 merged); the working tree is on `main`. Implementation starts `feature/T11` from `main`.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest from spec `T11 - Add external project.md`. Gate is `pass`. |
