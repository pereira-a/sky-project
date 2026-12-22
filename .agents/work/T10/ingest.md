---
task_id: T10
phase: ingest
version: 1
source: "file:<redacted>/Projects/Sky Project/Tasks/T10 - Delete user.md"
status: complete
gate: pass
open_questions: 0
blocking_questions: 0
assumptions: 2
created_at: 2026-12-22T00:25:30Z
model: deepseek-flash
---

# Ingest: T10 - Delete user

## Summary

T10 adds `DELETE /api/v1/users/{username}` end to end, restricted to the admin in the security filter chain, so the admin can delete any user and any other caller gets `403` regardless of whether the username exists. Deleting a user removes the row in one transaction and the database cascade deletes the user's external projects; a missing user (including the admin username and a repeated delete) returns `404` with the `user-not-found` problem from T09. It covers the controller operation, `UserService.deleteUser(String username)`, the filter-chain rule, the OpenAPI documentation of the operation, the regenerated and committed `docs/api/openapi.yaml`, and unit, slice and integration tests.

## Acceptance criteria

Verbatim preamble from the task: "Run on a clean clone with Docker running:"

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew build` exits 0, including `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`. | yes | Build gate; run on a clean clone with Docker running. |
| AC-2 | Unit tests for `UserService.deleteUser` prove that:<br>- an existing user is deleted, with the username in any letter case;<br>- an unknown username throws `UserNotFoundException` and nothing is deleted. | yes | Nested bullets are represented with `<br>`; wording unchanged. |
| AC-3 | Controller slice tests for `DELETE /api/v1/users/{username}` prove:<br>- `204` with an empty body;<br>- `404` with type `#user-not-found` when the service throws `UserNotFoundException`;<br>- `401` without credentials;<br>- `403` for a regular user. | yes | Nested bullets are represented with `<br>`; wording unchanged. |
| AC-4 | `DeleteUserIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:<br>- the admin deletes a user, a later `GET` by the admin returns `404`, and the deleted user's credentials now get `401`;<br>- deleting a user removes their external projects from `tb_user_external_project`, and leaves other users' projects untouched;<br>- a regular user gets `403` when deleting their own user, another existing user or an unknown username, and no user is deleted;<br>- deleting the same user twice returns `204`, then `404`;<br>- the admin username returns `404`;<br>- a request without credentials returns `401`. | yes | Nested bullets are represented with `<br>`; wording unchanged. |
| AC-5 | The `docs/api/openapi.yaml` diff contains only this endpoint. | yes | Diff check. See A-1. |
| AC-6 | Branch `feature/T10`, Conventional Commits, draft PR with the template filled in. | yes | Delivery/review check. The source numbers this item `1.` and the next `2.` (a numbering typo continuing from the list above); text kept verbatim, IDs assigned in order. Changes no meaning. |

## Scope

**In scope:**
- `DELETE /api/v1/users/{username}`, `ROLE_ADMIN` only; enforced in the security filter chain before the controller.
- Path lookup ignores case; the path value is not validated, and any value that does not match a user returns `404`.
- Response `204 No Content` with no body.
- Error behavior: `401` without or with wrong credentials (`about:blank`); `403` when the caller is not the admin (`about:blank`), whether the username exists or not; `404` with type `#user-not-found` when the user does not exist.
- Deleting is not repeated silently: a second delete of the same user returns `404`.
- The admin is not a row in `tb_user`, so the admin username returns `404`.
- After a user is deleted, their credentials no longer authenticate.
- `common.security`: the filter chain gains `DELETE /api/v1/users/**` as `ROLE_ADMIN` only.
- `user.api`: `UserController` gains the operation.
- `user.service`: `UserService.deleteUser(String username)` in one transaction; it takes no `Caller` because the filter chain allows only the admin; it throws the `UserNotFoundException` from T09 when the user does not exist; external projects are removed by the database cascade (`fk_tb_user_external_project_tb_user`), not by the service.
- API documentation of the operation like the other user operations: `operationId`, summary, description stating that only the admin may call it and that the user's external projects are deleted too, every status with when it happens, and the `username` path parameter.
- `docs/api/openapi.yaml` regenerated; the diff adds only this operation.
- Unit tests for `UserService.deleteUser`, controller slice tests, and `DeleteUserIntegrationTest`.
- Branch `feature/T10`, Conventional Commits, draft PR with the template filled in.

**Out of scope:**
- Updating users (T13).
- Soft delete or recovery of deleted users.

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| `T10 - Delete user.md` (task file, copied verbatim to `spec.md`) | The full task: description, endpoint and error table, security and user feature notes, API documentation notes, acceptance criteria, out of scope and dependencies. |
| ADR-004 - Persistence and migrations (`docs/decisions/`) | Named by the task; schema changes are new Flyway migrations (`fk_tb_user_external_project_tb_user` is the cascade mechanism stated by the task). |
| ADR-006 - Authentication and authorization (`docs/decisions/`) | Named by the task; role rules in the security filter chain, the admin is not a row in `tb_user`, `401` with `WWW-Authenticate: Basic`, `403` for operations that need a role the caller does not have. |
| ADR-007 - API conventions (`docs/decisions/`) | Named by the task; user path `/users/{username}`, case-insensitive path lookups, status table, domain error `type` is `<base-uri>#<slug>` and plain HTTP errors use `about:blank`, no internal ids in requests or responses. |
| ADR-008 - Testing strategy (`docs/decisions/`) | Named by the task; test levels and naming: `UserService` unit tests with Mockito and AssertJ, `@WebMvcTest` slices, `@SpringBootTest` integration tests with real HTTP and Testcontainers, fixtures. |
| ADR-009 - Test scope for endpoints (`docs/decisions/`) | Endpoint tests cover feature behavior and role rules; generic behavior is tested once for the whole API in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. |
| `AGENTS.md` | Feature packages and one-way dependencies; `@Transactional` on service methods; controllers contain no business logic; one base exception per feature; `ProblemDetail` advice; API contract rules (every endpoint documented in its controller with tag, `operationId`, summary, description with who can call it and every status, every DTO field with description, example and constraints); `docs/api/openapi.yaml` generated with `mise exec -- ./gradlew generateOpenApiDocs` and committed in the same PR; `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`; every controller endpoint has slice tests for success, validation, domain errors and role rules (`401` without credentials, `403` per disallowed role); branch, commit and PR conventions. |
| `.agents/work/T09/` (`ingest.md`, `pr.md`) | T09 delivered `GET /api/v1/users/{username}`, `UserNotFoundException` with the `user-not-found` problem entry, `Caller`, and the endpoint documentation style; T09 is merged to `main` (PR #7, merge commit `e6871dd`). |
| `docs/api/problems.md` | Problem catalogue with `user-not-found` from T09, reused unchanged by this task. |
| `Planned Tasks and ADR.md` (vault planning note) | Named by the task. No additional requirement taken from it. |
| `docs/Sky - Java Developer Exercise.pdf` | Named as related documentation by the task (not re-read in ingest). |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | T09 - Retrieve user (`UserNotFoundException`, `user-not-found` problem, case-insensitive lookup) | task | merged to `main` (PR #7, merge commit `e6871dd`) | no |
| D-2 | ADR-004, ADR-006, ADR-007, ADR-008 (and ADR-009 - Test scope for endpoints) | decision | accepted | no |
| D-3 | PostgreSQL 18 in Testcontainers and Docker for the integration test and `./gradlew build` | infra | available (used by T05, T07, T08 and T09 tests) | no |

## Open questions

None.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-1 | The shared OpenAPI error responses (`401`, `403`, `404`) already committed by T08/T09 are reused, so the `docs/api/openapi.yaml` diff adds the operation and its references to existing components only, with no new components. "Only this endpoint" in AC-5 is read as the operation plus the components it needs, as in T09 A-3. | The task description was written without reference to the exact components already committed; research confirms which components exist. | low |
| A-2 | Per ADR-009 and `AGENTS.md`, generic behavior is tested once for the whole API: the wrong-credentials `401` row of the task's error table stays covered by `AuthenticationIntegrationTest`, and the slice tests of AC-3 cover the four bullets listed (`204`, `404`, `401` without credentials, `403` for a regular user) without duplicating generic cases. The `403` role rule is endpoint-specific and is covered in AC-3 and AC-4. | `AGENTS.md` and ADR-009 assign generic behavior to the shared test classes; T08 and T09 ingest applied the same reading. | low |

## Hints for research

- `user.service` from T08/T09: `UserService`, `UserResult`, `UserNotFoundException` and its `ProblemDetail` mapping, existing case-insensitive lookup methods on `UserRepository`, `@Transactional` usage on existing service methods, and the `UserService` unit tests.
- `user.api` from T08/T09: `UserController` and its existing operations, `Caller` argument resolver usage, and the `@WebMvcTest` slice tests for `GET` and `POST /api/v1/users`.
- `common.security` from T07: the `SecurityFilterChain` rules (check how `GET`/`POST` on `/api/v1/users/**` are expressed and how a role-only rule is written), `Caller`, and `AuthenticationIntegrationTest`.
- `externalproject` persistence and `src/main/resources/db/migration/`: verify that `fk_tb_user_external_project_tb_user` is defined with `ON DELETE CASCADE`, how external projects are created in tests (fixtures or API), and whether the mapping/entity relationships affect deletion (`user_id` column, table `tb_user_external_project`).
- `common.error` and `docs/api/problems.md`: the `user-not-found` slug, `#user-not-found` type, and status mapping from `UserNotFoundException`.
- `common.openapi` and `OpenApiConfiguration`: existing reusable error responses (`401`, `403`, `404`), the `username` path parameter documentation, the security requirement style, and the rules enforced by `OpenApiConventionsTest`; the existing documentation of `GET /api/v1/users/{username}` as the style reference.
- `docs/api/openapi.yaml` and the regeneration command in `AGENTS.md`: `mise exec -- ./gradlew generateOpenApiDocs` (needs Docker); `OpenApiSpecIntegrationTest` failure message for the regeneration steps.
- Test infrastructure: Testcontainers configuration, fixtures in `fixtures/`, test admin properties from `mise.toml`/test properties, how `RetrieveUserIntegrationTest` performs real HTTP and Basic authentication, and how tests assert problem `type`.
- `ArchitectureTest`: feature-layer rules and the Swagger annotation rule that the new documentation must satisfy.
- Authentication after deletion: how Basic authentication resolves credentials on each request (`UserDetailsService` or equivalent) to confirm a deleted user gets `401` without extra work.
- ADRs: ADR-004 (migrations, schema), ADR-006 (role rules in the filter chain, admin not a row, `403` vs `404`), ADR-007 (status table, problem details, case-insensitive paths), ADR-008 (test levels and naming), ADR-009 (test scope for endpoints).
- Repository state: `main` contains T09 (PR #7 merged, `e6871dd`); the working tree is on `main`. Implementation starts `feature/T10` from `main`.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest from spec `T10 - Delete user.md`. Gate is `pass`. |
