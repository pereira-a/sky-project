---
task_id: T09
phase: ingest
version: 1
source: "file:<redacted>/Projects/Sky Project/Tasks/T09 - Retrieve user.md"
status: complete
gate: pass
open_questions: 0
blocking_questions: 0
assumptions: 3
created_at: 2026-12-21T23:35:28Z
model: deepseek-flash
---

# Ingest: T09 - Retrieve user

## Summary

T09 adds `GET /api/v1/users/{username}` to the existing user feature, so a user can read their own user and the admin can read any user, while every other request gets the same `404` as an unknown username. It covers the controller operation, the service method with the ownership check, the `UserNotFoundException` problem slug in `docs/api/problems.md`, the full OpenAPI documentation of the operation, the regenerated and committed `docs/api/openapi.yaml`, and unit, slice and integration tests. `UserResponse` and the endpoint conventions come from T08.

## Acceptance criteria

Verbatim preamble from the task: "Run on a clean clone with Docker running:"

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew build` exits 0, including `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`. | yes | Build gate; run on a clean clone with Docker running. |
| AC-2 | Unit tests for `UserService.getUser` prove that:<br>- a user gets their own user, with the username in any letter case;<br>- the admin gets any user;<br>- a user asking for another user gets `UserNotFoundException`, the same exception as for an unknown username, and the repository result is never returned;<br>- the result never contains the password hash. | yes | Nested bullets are represented with `<br>`; wording unchanged. |
| AC-3 | Controller slice tests for `GET /api/v1/users/{username}` prove:<br>- `200` with the `UserResponse` body, and the body never contains `password`;<br>- `404` with type `#user-not-found` when the service throws `UserNotFoundException`;<br>- `401` without credentials; | yes | Nested bullets are represented with `<br>`; wording unchanged. The source bullet list ends with `;`. |
| AC-4 | `RetrieveUserIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:<br>- the `Location` returned by `POST /api/v1/users` resolves to `200` for the admin;<br>- a user gets their own user, also with the username in another letter case;<br>- a user asking for another existing user gets a `404` with the same `type`, `title` and `detail` as for an unknown username;<br>- the admin gets any user;<br>- the admin username returns `404`;<br>- a request without credentials returns `401`. | yes | Nested bullets are represented with `<br>`; wording unchanged. The source numbers this item `1.` (a numbering typo for 4); text kept verbatim. Changes no meaning. |
| AC-5 | The `docs/api/openapi.yaml` diff contains only this endpoint and the components it needs. | yes | Diff check. See A-3 about the `404` response component. |
| AC-6 | `docs/api/problems.md` lists `user-not-found`. | yes | Docs check. |
| AC-7 | Branch `feature/T09`, Conventional Commits, draft PR with the template filled in. | yes | Delivery/review check. |

## Scope

**In scope:**
- `GET /api/v1/users/{username}`, any authenticated caller.
- Path lookup ignores case; the path value is not validated, and any value that does not match a user the caller may see returns `404`.
- Response `200 OK` with the `UserResponse` from T08: `username`, `email`, `name`. No id, password or hash.
- Error behavior: `401` without or with wrong credentials (`about:blank`); `404` with type `#user-not-found` when the user does not exist or belongs to another user and the caller is not the admin, with the same body in both cases and a `detail` that does not repeat the username; `406` when the client does not accept `application/json` (`about:blank`).
- The admin is not a row in `tb_user`, so the admin username returns `404`, even for the admin.
- `user.api`: `UserController` gains the operation; the `Caller` comes from the argument resolver.
- `user.service`: `UserService.getUser(Caller, String username)` returning `UserResult` in a read-only transaction; throws `UserNotFoundException` when the user does not exist or `caller.canAccess(username)` is false, using the username from the path; both cases throw the same exception; `UserNotFoundException` extends `UserException`.
- `docs/api/problems.md` gains `user-not-found`.
- API documentation of the operation like `POST /users`: `operationId`, summary, description stating who may call it and that other users' resources return `404`, every status with when it happens, the `username` path parameter with a description and an example.
- `docs/api/openapi.yaml` regenerated; the diff adds only this operation, the `404` response and the `user-not-found` reference.
- Unit tests for `UserService.getUser`, controller slice tests, and `RetrieveUserIntegrationTest`.
- Branch `feature/T09`, Conventional Commits, draft PR with the template filled in.

**Out of scope:**
- Listing all users (`GET /api/v1/users`).
- Updating and deleting users (T13, T10).

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| `T09 - Retrieve user.md` (task file, copied verbatim to `spec.md`) | The full task: description, endpoint and error table, feature notes, documentation notes, acceptance criteria, out of scope, dependencies and related ADRs. |
| ADR-005 - Identifiers (`docs/decisions/`) | Usernames are the public identifier of a user; no table internal ids in requests or responses. |
| ADR-006 - Authentication and authorization (`docs/decisions/`) | Ownership is enforced in the service layer against `Caller`: the admin, or the user whose username matches ignoring case; anyone else gets the feature's not-found exception, so the response equals a missing user. Authorization always checks the role and code never compares a username with the admin username. The admin is not a row in `tb_user`. Every `{username}` path is checked in the service. A request without credentials returns `401` with `WWW-Authenticate: Basic` and a problem detail body. |
| ADR-007 - API conventions (`docs/decisions/`) | User path `/users/{username}`; path lookups ignore case; another user's resources return `404` identical to an unknown username; `403` only for operations that need a role. Status table (`200`, `401`, `404`, `406`). Domain error `type` is `<base-uri>#<slug>`; plain HTTP errors use `about:blank`; `detail` is client-facing and never leaks internals; responses never contain passwords, hashes or internal ids; `UserResponse` shape. |
| ADR-008 - Testing strategy (`docs/decisions/`) | Test levels and naming: `UserService` unit tests with Mockito and AssertJ, `@WebMvcTest` slices with `MockMvcTester`, `@SpringBootTest` integration tests with `RestTestClient` and Testcontainers, fixtures. |
| ADR-009 - Test scope for endpoints (`docs/decisions/`) | Endpoint tests cover feature behavior and role rules; generic behavior (`406`, wrong credentials, unknown routes, `405`, `415`, `500`) is tested once for the whole API in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. |
| `AGENTS.md` | Feature packages `user.api`, `user.service`, `user.persistence` and one-way dependencies; one base exception per feature; one `@RestControllerAdvice` mapping to `ProblemDetail`; no JPA entities returned by controllers; responses never contain the password or hash; API contract rules: every endpoint documented in its controller (tag, `operationId`, summary, description with who can call it and every status, every DTO field with description, example and constraints); `docs/api/openapi.yaml` generated from code with `mise exec -- ./gradlew generateOpenApiDocs` and committed in the same PR; `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`; every controller endpoint has slice tests for success, validation rules, domain errors and role rules (`401` without credentials, `403` per disallowed role); branch, commit and PR conventions. |
| `docs/api/problems.md` | Problem catalogue format, "How to add an entry" steps (base exception in the feature's `service` package states HTTP status, slug, title and client-facing detail; row in the table; slug matches anchor `#<slug>`), existing `409` rows. |
| `.agents/work/T08/` (`ingest.md`, `plan.md`, `pr.md`) | Prior pipeline artifact conventions; T08 delivered `UserResponse`, reusable OpenAPI error responses (`400`, `401`, `403`, `404`, `409`, `415`, `500`), `OpenApiSpecIntegrationTest`/`OpenApiConventionsTest`, and the spec regeneration flow; T08 recorded that problem titles and client-facing details are chosen by the implementation (T08 A-1). |
| Git history and PR #6 | T08 is merged to `main` (merge commit `3f98631`); the working tree is on `feature/T08` at that same commit. |
| `Planned Tasks and ADR.md` (vault planning note, created 2026-12-19) | Named by the task. The row for T09 in this note is an older plan (`GET /users/{id}`, `404` and `403`); it is superseded by the task spec and the accepted ADRs on `/users/{username}` and `404` for other users' resources. No other requirement taken from it. |
| `docs/Sky - Java Developer Exercise.pdf` | Named as related documentation by the task (not re-read in ingest). |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | T08 - Create user (provided `UserResponse`, `UserException`, OpenAPI configuration, spec checks and regeneration flow) | task | merged to `main` (PR #6, merge commit `3f98631`) | no |
| D-2 | ADR-005, ADR-006, ADR-007, ADR-008 (and ADR-009 - Test scope for endpoints) | decision | accepted | no |
| D-3 | PostgreSQL 18 in Testcontainers and Docker for the integration test and `./gradlew build` | infra | available (used by T05, T07 and T08 tests) | no |

## Open questions

None.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-1 | The title and the exact client-facing `detail` of `user-not-found` are chosen by the implementation, for example a title like "User not found" and one detail used for both the unknown-user and the wrong-owner case. The task fixes the slug, the status `404`, that the `detail` does not repeat the username, and that both cases have the same body. | The task and `docs/api/problems.md` fix the slug, status and what the `detail` must not contain, not the exact wording; same reading as T08 A-1. | low |
| A-2 | Per ADR-009 and `AGENTS.md`, generic behavior is tested once for the whole API. The `406` and wrong-credentials `401` rows of the task's error table stay covered by `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`; the slice tests of AC-3 cover only its three bullets (`200`, `404`, `401` without credentials), and AC-4 keeps the endpoint-level `401` without credentials. | `AGENTS.md` and ADR-009 assign generic behavior to the shared test classes; T08's ingest applied the same reading, and AC-3 does not list `406`. | low |
| A-3 | T08 already added reusable OpenAPI error responses including `404`. If a shared `404` response exists in `docs/api/openapi.yaml`, the diff adds only the operation, its reference to that response, and the `user-not-found` component; the task's "the `404` response" is read as the operation's `404` entry, bounded by AC-5 ("only this endpoint and the components it needs"). | The task description was written without reference to the exact components already committed by T08; research confirms which components exist. | low |

## Hints for research

- `user.api` and `user.service` from T08: `UserController`, `UserResponse`, `UserService`, `UserResult`, `UserException` and its subclasses, `UserRepository` lookup methods (check whether case-insensitive lookup already exists), `UserEntity` mapping, and the exception-to-`ProblemDetail` wiring of the existing `409` domain errors.
- `common.security` from T07: `Caller` (whether it already has `canAccess(String username)` and its exact semantics), the argument resolver that injects `Caller` into controllers, the `SecurityFilterChain` rule for `GET /api/v1/users/{username}` (authenticated, no role rule), and `AuthenticationIntegrationTest`.
- `common.error` from T06: `ApiException`, `GlobalExceptionHandler`, `sky.problems.base-uri`, how a domain exception maps to `type`, `title`, `status` and `detail`; check the generic `406` coverage in `GlobalExceptionHandlerTest`.
- `common.openapi` and `OpenApiConfiguration`: reusable error responses (whether `404` already exists), `UserResponse` schema, security scheme, and the documentation rules enforced by `OpenApiConventionsTest` (`operationId` pattern, summary/description requirements, path parameter documentation); the existing documentation of `POST /api/v1/users` as the style reference.
- `docs/api/problems.md`: the "How to add an entry" steps and the catalogue row format; the anchor `#user-not-found`.
- `docs/api/openapi.yaml` and the regeneration command in `AGENTS.md`: `mise exec -- ./gradlew generateOpenApiDocs` (needs Docker); `OpenApiSpecIntegrationTest` failure message for the regeneration steps.
- Test infrastructure: `@WebMvcTest` slices in `user.api` with `MockMvcTester`, `@SpringBootTest` integration tests with `RestTestClient` and real HTTP, shared Testcontainers configuration, fixtures in `fixtures/`, test admin properties from `mise.toml`/test properties, and how the T08 test checks the `Location` header.
- `ArchitectureTest`: existing feature-layer rules and the Swagger annotation rule that the new documentation must satisfy.
- ADRs: ADR-005 (no ids in the API), ADR-006 (authorization rules for `{username}` paths, admin not a row), ADR-007 (`404` for other users' resources, case-insensitive path lookups, status table, problem details), ADR-008 (test levels and naming), ADR-009 (test scope for endpoints).
- Repository state: `main` contains T08 (PR #6 merged); the working tree is on branch `feature/T08` at the merge commit. Implementation starts `feature/T09` from `main`.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest from spec `T09 - Retrieve user.md`. Gate is `pass`. |
