---
task_id: T08
phase: ingest
version: 2
source: "file:<redacted>/Projects/Sky Project/Tasks/T08 - Create user.md"
status: complete
gate: pass
open_questions: 0
blocking_questions: 0
assumptions: 5
created_at: 2026-12-21T19:05:12Z
model: deepseek-v4-flash
---

# Ingest: T08 - Create user

## Summary

T08 implements the first endpoint of the API, `POST /api/v1/users`, for the admin only, end to end from the controller through the user service to the database: request validation, response body with `Location`, the two new problem slugs in `docs/api/problems.md`, and unit, slice and integration tests. It also adds springdoc-openapi without Swagger UI, an OpenAPI configuration in `common.openapi` with reusable schemas and error responses, a committed `docs/api/openapi.yaml` kept in sync by tests and regenerated with `./gradlew updateOpenApiSpec`, and an ArchUnit rule restricting Swagger annotations. The project owner has already added the "API contract" section and regeneration command to `AGENTS.md`; this task implements behavior that matches them. Per ADR-009, endpoint tests cover feature behavior and role rules, while generic error behavior is tested once for the whole API.

## Acceptance criteria

Run on a clean clone with Docker running:

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew build` exits 0. | yes | Build gate; run on a clean clone with Docker running. |
| AC-2 | `ArchitectureTest` passes, including a new rule: `io.swagger..` annotations are only used in `..api..` packages and the OpenAPI configuration. | yes | Test gate. `AGENTS.md` names the OpenAPI configuration package `common.openapi`. |
| AC-3 | Unit tests for `UserService` prove that:<br>- the password is hashed before saving, and the result never contains the hash;<br>- the admin username, in any letter case, is rejected and nothing is saved;<br>- a violation of `uk_tb_user_username` becomes `UsernameAlreadyTakenException`, and of `uk_tb_user_email` becomes `EmailAlreadyRegisteredException`;<br>- any other data integrity violation is rethrown unchanged. | yes | Nested bullets are represented with `<br>`; wording is unchanged. |
| AC-4 | Controller slice tests for `POST /api/v1/users` prove:<br>- `201` with `Location` and the response body, and the body never contains `password`;<br>- `400` with one `errors` entry per invalid field, for each rule in the request table;<br>- `401` without credentials and `403` for a regular user;<br>- `409` with the right `type` for each domain exception. | yes | Nested bullets are represented with `<br>`; wording is unchanged. Updated in v2: the per-endpoint `400` unknown field/malformed JSON and `415` bullets were removed from the spec, per ADR-009. |
| AC-5 | `CreateUserIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:<br>- the admin creates a user, the row stores a `{bcrypt}` hash, and the new user can authenticate with their password;<br>- a username or email that differs only in letter case returns `409`;<br>- the admin username returns `409`;<br>- a regular user gets `403`, and a request without credentials gets `401`;<br>- two concurrent requests with the same username return one `201` and one `409`. | yes | Nested bullets are represented with `<br>`; wording is unchanged. |
| AC-6 | `docs/api/openapi.yaml` is committed. `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest` pass. | yes | Test gate plus committed file check. |
| AC-7 | Changing a documented field, for example renaming `email` in `UserResponse`, makes `OpenApiSpecIntegrationTest` fail until the spec is regenerated. | yes | Deliberate-break check during implementation. |
| AC-8 | `docs/api/problems.md` lists `username-already-taken` and `email-already-registered`. | yes | Docs check. |
| AC-9 | `AGENTS.md` gains an "API contract" section: every endpoint is documented in its controller, the spec is regenerated and committed in the same PR, and the `openapi.yaml` diff shows exactly the endpoint changes. | yes | Already applied by the project owner in `AGENTS.md` on `main` (commit `a0dc598`). Agents do not edit `AGENTS.md`; the implementation keeps the section valid. |
| AC-10 | Branch `feature/T08`, Conventional Commits, draft PR with the template filled in, and the new dependencies listed under "Notes for reviewers". | yes | Delivery/review check; the template has a "Notes for reviewers" section. |

## Scope

**In scope:**
- `POST /api/v1/users`, `ROLE_ADMIN` only (enforced by the filter chain from T07), with `CreateUserRequest` validation rules, `201 Created`, `Location: /api/v1/users/{username}`, and a `UserResponse` body (`username`, `email`, `name`), no id, password or hash.
- Error behavior: `400` (`about:blank`, `errors` for invalid fields), `401`, `403`, `409` with `#username-already-taken` and `#email-already-registered`, `415` (`about:blank`). Per ADR-009 and `AGENTS.md`, generic `400` cases (malformed JSON, unknown fields, wrong types) and `415` are covered once in `GlobalExceptionHandlerTest`, not per endpoint.
- `user.api`: `UserController`, `CreateUserRequest`, `UserResponse`, and mapping to and from the service records.
- `user.service`: `UserService.createUser(CreateUserCommand)` returning `UserResult`; password hashing with the `PasswordEncoder`; one transaction; admin username rejected before saving; unique index violations (`uk_tb_user_username`, `uk_tb_user_email`) translated to domain exceptions; any other violation not translated; `UserException extends ApiException` with `UsernameAlreadyTakenException` and `EmailAlreadyRegisteredException`.
- `docs/api/problems.md` gains both slugs.
- springdoc-openapi 3.x for Spring Boot 4 without Swagger UI; one OpenAPI configuration in `common.openapi` (title, version, description with link to `docs/api/problems.md`; HTTP Basic security scheme for every operation; `ProblemDetail` and `ValidationProblem` schemas; reusable error responses for `400`, `401`, `403`, `404`, `409`, `415`, `500` as `application/problem+json`).
- `/v3/api-docs` stays behind authentication.
- Full OpenAPI documentation on the controller (tag with description, `operationId`, summary, description of who may call it, every status listed, every DTO field with description, example and constraints).
- Documentation annotations only in `..api..` packages and `common.openapi`, enforced by a new `ArchitectureTest` rule.
- Generated spec committed as `docs/api/openapi.yaml` with stable ordering; `OpenApiSpecIntegrationTest` compares the live spec to the committed file and its failure message says how to regenerate it; the documented command `./gradlew updateOpenApiSpec` (needs Docker, listed in `AGENTS.md`) regenerates the file; `OpenApiConventionsTest` enforces the documentation rules listed in the task.
- Test scope follows ADR-009: endpoint slice tests cover success, each request validation rule, each domain error and the role rules; generic behavior stays in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`.

**Out of scope:**
- `GET /api/v1/users/{username}`. The `Location` header points to it, and T09 adds it.
- Swagger UI and the `.http` collection (T19).
- Per-endpoint tests for generic behavior (malformed JSON, unknown fields, wrong types, `415`), per ADR-009.
- Editing `AGENTS.md` (off-limits; the project owner already applied the "API contract" section and the `./gradlew updateOpenApiSpec` command row).

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| `T08 - Create user.md` (task file, copied verbatim to `spec.md`) | The full task: description, request and error tables, scope, acceptance criteria, dependencies. Refreshed in v2. |
| `AGENTS.md` (updated by the owner, commit `a0dc598`) | New "API contract" section: documentation rules, `common.openapi` as the allowed package for `io.swagger..` annotations, `docs/api/openapi.yaml` generated from code, regeneration command `./gradlew updateOpenApiSpec` (needs Docker). Updated testing strategy: generic behavior tested once in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. |
| `docs/decisions/ADR-009 - Test scope for endpoints.md` (commit `0290a55`) | Endpoint tests check feature behavior and role rules; generic behavior (`400` malformed JSON/unknown fields/wrong types, `404` unknown routes, `405`, `406`, `415`, `500`, wrong credentials) is tested once for the whole API. |
| `docs/decisions/ADR-002 - Architecture and quality gates.md` | Feature packages `api`/`service`/`persistence`, one-way dependencies, `ArchitectureTest` as the place for executable rules. |
| `docs/decisions/ADR-004 - Persistence and migrations.md` | Service command and result records (no entities or hashes in results), unique-constraint translation on constraint name, `@Transactional` on service methods. |
| `docs/decisions/ADR-006 - Authentication and authorization.md` | Basic auth flow, `ROLE_ADMIN` on `POST /api/v1/users`, admin username from `sky.security.admin.username`, `DelegatingPasswordEncoder` with `{bcrypt}`, password rules (15 to 64 characters, at most 72 UTF-8 bytes), admin username rejected with `409` in any case, only health is public, `Caller` for service ownership checks. |
| `docs/decisions/ADR-007 - API conventions.md` | `/api/v1` paths, `201` with `Location`, `ProblemDetail` contract, `type` `about:blank` for plain errors and absolute URI `<base-uri>#<slug>` for domain errors, `errors` member, unknown fields rejected, null fields included, no password or hash in responses. |
| `docs/decisions/ADR-008 - Testing strategy.md` | Test levels and naming: `@WebMvcTest` slices with `MockMvcTester`, `@SpringBootTest` integration tests with `RestTestClient` and Testcontainers, `UserService` unit tests with Mockito and AssertJ, fixtures, JaCoCo floor. |
| `docs/api/problems.md` | Problem catalogue format, slug anchors, steps for adding a domain error. |
| `src/main/resources/db/migration/V1__create_user_table.sql` | Existing unique indexes `uk_tb_user_username` and `uk_tb_user_email` on `lower(...)` already exist in the schema on `main` (schema only, no new migration expected). |
| `.github/pull_request_template.md` | The template has a "Notes for reviewers" section for new dependencies (AC-10). |
| `.agents/work/T07/` | T07 is merged to `main` (PR #5, merge commit `b3385b1`); prior pipeline artifact conventions. |
| `docs/Sky - Java Developer Exercise.pdf` | Named by the task as related documentation (not re-read in ingest). |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | T07 - Basic auth | task | merged to `main` (PR #5) | no |
| D-2 | ADR-006, ADR-007, ADR-008 | decision | accepted (done) | no |
| D-3 | ADR-002, ADR-004 | decision | accepted (done) | no |
| D-4 | ADR-009 - Test scope for endpoints | decision | accepted, committed to `main` (`0290a55`) | no |
| D-5 | PostgreSQL 18 in Testcontainers and Docker for the integration tests and `./gradlew updateOpenApiSpec` | infra | available (used by T05 and T07 tests) | no |

## Open questions

| ID  | Question | Blocking | Who can answer |
|-----|----------|----------|----------------|
| Q-1 | AC-9 requires `AGENTS.md` to gain an "API contract" section, but `AGENTS.md` lists itself as off-limits ("this file, only changed by the project owner"). How should AC-9 be delivered: does the project owner grant an exception for this PR, does the owner edit `AGENTS.md` themselves from a section text prepared by the implementation, or is AC-9 dropped or changed? | resolved | Project owner |
| Q-2 | "One documented command regenerates `docs/api/openapi.yaml`": where must that command be documented, given that `AGENTS.md` (the commands table) is off-limits (see Q-1)? For example in `docs/api/`, in the build script or a script header, or in `AGENTS.md` if an exception is granted. | resolved | Project owner |

Q-1 is resolved in version 2: the project owner added the "API contract" section to `AGENTS.md` themselves (commit `a0dc598`). Agents do not edit `AGENTS.md`; the implementation only keeps the section valid.

Q-2 is resolved in version 2: the command is `./gradlew updateOpenApiSpec` (needs Docker) and it is documented in the `AGENTS.md` Commands table by the owner.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-1 | The titles and client-facing details of `UsernameAlreadyTakenException` and `EmailAlreadyRegisteredException` are chosen by the implementation (for example "Username already taken" and "Email already registered"), with details that reveal nothing internal; AC-8 only requires the slugs in `docs/api/problems.md`. | The task fixes the slugs, status and `type`, not the human-readable title and detail. | low |
| A-2 | The exact springdoc 3.x artifact, version and internal spec-generation mechanism (how `./gradlew updateOpenApiSpec` fetches `/v3/api-docs`, for example a Gradle task running against a started app or an integration test writer) are internal choices for research and plan, as long as the command name and its "needs Docker" behavior match `AGENTS.md`. | The task and `AGENTS.md` fix the command name and behavior, not the coordinates or the mechanism. | low |
| A-3 | The new `ArchitectureTest` rule allows `io.swagger..` annotations in `..api..` packages and in the OpenAPI configuration package `common.openapi`, as named by the updated `AGENTS.md`; the task description says "the OpenAPI configuration" generically. | `AGENTS.md` names `common.openapi` as the package; the task's AC-2 wording is generic. | low |
| A-4 | "Stable ordering so that diffs only show real changes" means deterministic ordering of paths, operations, schemas and tags in the generated YAML; the exact ordering mechanism is a design decision for plan. | The task states the outcome, not the mechanism. | low |
| A-5 | The existing `GlobalExceptionHandlerTest` already covers malformed JSON, unknown fields, wrong types and `415` for the whole API, so this task adds no per-endpoint tests for those cases (ADR-009); the endpoint still returns those statuses, and `UserControllerTest` covers only the four bullets of AC-4. | `AGENTS.md` and ADR-009 assign generic behavior to `GlobalExceptionHandlerTest`; research confirms the existing coverage. | low |

## Hints for research

- `user.api`, `user.service`, `user.persistence` packages from T05 and T07: existing `UserEntity`, `UserRepository`, `UserService` and the `CredentialsLookup` implementation.
- `common.error` from T06: existing `ApiException`, `GlobalExceptionHandler`, `ProblemDetailResponseWriter`, `sky.problems.base-uri` property and validation error format to reuse; check existing `GlobalExceptionHandlerTest` coverage of generic `400`/`415` cases (ADR-009).
- `common.security` from T07: `SecurityFilterChain` rules (`POST /api/v1/users` already requires `ROLE_ADMIN`), `Caller` and its argument resolver, and `AuthenticationIntegrationTest` for generic `401` behavior.
- `docs/api/problems.md`: catalogue table and slug anchor convention; add rows for both slugs.
- springdoc-openapi 3.x for Spring Boot 4.2 without Swagger UI (the `-api` artifact line, not `-ui`); how to keep `/v3/api-docs` authenticated in the existing filter chain; deterministic YAML output ordering.
- `ArchitectureTest`: existing rule style for package and dependency rules; new rule forbidding `io.swagger..` annotations outside `..api..` packages and `common.openapi`, and the rule message.
- `build.gradle.kts`: dependencies, existing tasks, how to add `updateOpenApiSpec` (needs Docker), Spotless configuration (whether `docs/api/openapi.yaml` is formatted or excluded), Error Prone warnings-as-errors, JaCoCo floor and its exclusions for configuration classes.
- `src/main/resources/application.yml`: Jackson `fail-on-unknown-properties`, problem details settings, `sky.*` properties.
- Test infrastructure from T05 and T07: shared Testcontainers `@TestConfiguration`, `RestTestClient`, `MockMvcTester`, fixtures in `src/test/java/.../fixtures/`, test admin properties from `mise.toml` / test properties.
- Task T09 and T19 for how later endpoints and Swagger UI extend the generated spec and documentation.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest from spec `T08 - Create user.md`. Gate is `block` because of Q-1 and Q-2. |
| 2 | Applied the updated task spec, `AGENTS.md` and new ADR-009. Refreshed `spec.md`: AC-4 no longer lists per-endpoint tests for `400` unknown field/malformed JSON and `415`. `AGENTS.md` (owner commit `a0dc598`) now has the "API contract" section, the `common.openapi` package name, generic test rules and the `./gradlew updateOpenApiSpec` command; added `ADR-009 - Test scope for endpoints` (commit `0290a55`). Marked Q-1 and Q-2 resolved, added D-4/D-5 and A-5, updated AC-4 and AC-9 notes, scope and hints, and changed the gate to `pass`. Not applied: agents still do not edit `AGENTS.md` or `docs/tasks/`, and no per-endpoint tests for generic errors are added, per ADR-009. |
