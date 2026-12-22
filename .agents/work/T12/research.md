---
task_id: T12
phase: research
version: 2
based_on_ingest_version: 1
status: complete
gate: pass
blocking_questions: 0
contradicted_assumptions: 0
created_at: 2026-12-22T03:12:54Z
model: claude-opus-5-5
---

# Research: T12 - List external projects

## Summary

The change lands in the `externalproject` feature from T11: `ExternalProjectController` (one `POST` operation today), `ExternalProjectService` (one `addExternalProject` method today) and `ExternalProjectRepository`, which already declares `findByUserIdOrderByExternalIdAsc` with a repository slice test but no caller. The access rule pattern to follow is `UserService.getUser` (`caller.canAccess`, then lookup), and the user id comes from `UserService.getUserId`, as in T11. The most important constraints are the ADR-006/ADR-007 rule that another user's resources give the same `404` as an unknown user, the ADR-007 `{ "items": [ ... ] }` wrapper (no wrapper DTO exists in the codebase yet), and AC-5, which allows only this operation and the `ExternalProjectList` schema in the `openapi.yaml` diff.

## Project guidance

| Source | Relevant points |
|--------|-----------------|
| `AGENTS.md:50-63` | Unit tests `<ClassName>Test` with JUnit/Mockito/AssertJ; controller slice tests `@WebMvcTest` with security; integration tests `*IntegrationTest` on Testcontainers PostgreSQL; fixtures in `fixtures/`; one behavior per test; AssertJ only; no H2; every endpoint slice-tests success, domain errors and role rules; generic behavior is tested only in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. |
| `AGENTS.md:78-88` | DTOs are records; controllers never return entities, contain no business logic, call one service method; `@Transactional` on service methods only; `Optional` only as return type; Javadoc only where it adds context. |
| `AGENTS.md:95-100` | Only Accepted ADRs are binding and immutable; packages by feature; `api` → `service` → `persistence`; a feature never uses another feature's repositories. |
| `AGENTS.md:108-113` | Every endpoint documented in its controller (tag, `operationId`, summary, who can call it, every status, every DTO field with description, example, constraints); `openapi.yaml` is generated, never hand-edited; regenerate with `mise exec -- ./gradlew generateOpenApiDocs`; commit it in the same PR; the diff shows exactly the endpoint changes of the PR. |
| `AGENTS.md:132` | A caller can only read, change or delete their own user and their own external projects. |
| `AGENTS.md:138-150` | Branch `feature/<task-id>`, Conventional Commits `<type>(<scope>): <summary>`, PR title `<type>: <summary> (<task-id>)`, draft PR, template `.github/pull_request_template.md`. |
| ADR-005 `Decision Outcome` (`docs/decisions/ADR-005 - Identifiers.md:41-69`) | API requests and responses never contain internal ids; controller tests assert no body contains `id` or `user_id`. |
| ADR-006 `Decision Outcome` (`docs/decisions/ADR-006 - Authentication and authorization.md:58-127`) | FR-2 "A user adds and lists their own external projects" (line 20); ownership checked in the service against `Caller` (D1); admin can act on any user; anyone else gets the feature's not-found exception; admin is not a row in `tb_user` and has no external projects (line 93); services do not depend on Spring Security types (line 96). |
| ADR-007 `Decision Outcome` (`docs/decisions/ADR-007 - API conventions.md:56-121`) | Path `/users/{username}/external-projects`; lookups ignore case; `GET` → `200 OK` with the resource or collection; collections wrapped as `{ "items": [ ... ] }` (line 109); `403` only for role-gated operations; errors are `ProblemDetail`, `detail` never leaks internals. |
| ADR-008 `Decision Outcome` (`docs/decisions/ADR-008 - Testing strategy.md:48-111`) | Pyramid; service unit tests without Spring, constructor-built, strict stubs, `verify(..., never())` / no interactions for failure paths; slices with `MockMvcTester` and `@WithMockUser`; integration tests with `RestTestClient`, truncate before each test, no `@MockitoBean`; names "List external projects" as an example integration use case (line 63); derived Spring Data methods without custom logic are not tested (line 95). |
| ADR-009 `Decision Outcome` (`docs/decisions/ADR-009 - Test scope for endpoints.md:16-25`) | Supersedes the ADR-008 per-endpoint `415`/`406` requirement; slice tests per endpoint: success, validation, domain errors, not-found, role rules. |
| ADR status field | No ADR file in `docs/decisions/` has a status field (checked with `grep`); T01-T11 treated ADR-001 to ADR-009 as accepted. The project owner confirmed that ADR-005 to ADR-009 are accepted and binding (RQ-1, answered). |

## Acceptance criteria map

| AC   | Components and files | Behavior today | Notes |
|------|----------------------|----------------|-------|
| AC-1 | Build: `build.gradle.kts:63-71` (`-Werror`, JUnit Platform); `src/test/java/com/pereira_a/sky/ArchitectureTest.java:21-136`; `src/test/java/com/pereira_a/sky/common/openapi/OpenApiSpecIntegrationTest.java:151-159`; `src/test/java/com/pereira_a/sky/common/openapi/OpenApiConventionsTest.java:38-83` | Build passes on `main` at `5a4cb6e` (T11 merged). `OpenApiSpecIntegrationTest` compares the live `/v3/api-docs.yaml` with the committed file. `OpenApiConventionsTest` requires every operation to have `operationId`, tag, summary, description, a `401` response, problem+json error responses, and a description on every top-level property of request/response body schemas. | The new response schema's `items` property falls under `everyBodyField_hasDescription` (R-2). |
| AC-2 | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java:17-48`; `src/main/java/com/pereira_a/sky/user/service/UserService.java:57-76`; `src/main/java/com/pereira_a/sky/common/security/Caller.java:12-22`; `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepository.java:9`; `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | `ExternalProjectService` has only `addExternalProject`, gated by `caller.isSelf` (line 37) and resolving the id with `userService.getUserId` (line 40). `listExternalProjects` does not exist. `Caller.canAccess` returns true for the admin or a case-insensitive username match. `UserService.getUserId` throws `UserNotFoundException` for an unknown username (case-insensitive lookup). `findByUserIdOrderByExternalIdAsc` is declared but not called from main code. | New service method; pattern in `UserService.getUser`. |
| AC-3 | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java:24-75`; `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectResponse.java:10-21`; `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:27-38`; `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | Controller maps only `POST` on `/api/v1/users/{username}/external-projects`. No `GET` mapping, no `ExternalProjectList`. In the filter chain, `GET /api/v1/users/*/external-projects` matches no explicit rule and falls to `anyRequest().authenticated()` (line 37-38); the `ROLE_USER` rule is `POST`-only (line 35-36). `UserNotFoundException` maps to `404` with `type` `<base-uri>#user-not-found` via `GlobalExceptionHandler.java:41-47`. | New operation and new response record. |
| AC-4 | `src/test/java/com/pereira_a/sky/externalproject/api/AddExternalProjectIntegrationTest.java`; `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java:96-150`; `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java:12-16` | No `ListExternalProjectsIntegrationTest`. Helpers that create users (admin `POST /api/v1/users`) and add projects (`POST .../external-projects`) exist privately in `AddExternalProjectIntegrationTest.java:213-233`. | New test class; the scenarios mirror `RetrieveUserIntegrationTest` (other user, admin, admin username, 401). |
| AC-5 | `docs/api/openapi.yaml:124-177` (path item with `post` only), `:232-385` (schemas); `src/main/resources/application.yml:31` (`writer-with-order-by-keys: true`); `build.gradle.kts:74-85` (`openApi` plugin config) | The path item `/api/v1/users/{username}/external-projects` has only `post`. Schemas: `AddExternalProjectRequest`, `CreateUserRequest`, `ExternalProjectResponse`, `ProblemDetail`, `UserResponse`, `ValidationProblem`. The `External projects` tag description (`openapi.yaml:17-19`, from `ExternalProjectController.java:27-30`) mentions only adding. | A `get` key and an `ExternalProjectList` schema would be added; see RQ-2 about the tag text. |
| AC-6 | `AGENTS.md:135-151`; `.github/pull_request_template.md` | `main` is clean and up to date with `origin/main`; no `feature/T12` branch. | Delivery, handled by later phases. |

## Relevant code

| Path | Role | Why it matters |
|------|------|----------------|
| `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java:24-75` | Controller, tag, `addExternalProject` with full springdoc docs | Gains the `GET` operation; class-level `@RequestMapping` already is the target path (line 25). |
| `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectResponse.java:10-21` | Item DTO with `from(ExternalProjectResult)` | Item type of the list; has only `externalId` and `name`. |
| `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java:17-48` | Feature service; depends on `ExternalProjectRepository` and `UserService` | Gets `listExternalProjects`; class Javadoc says "Adds external projects to users." (line 14-16). |
| `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectResult.java:6` | Service result record `(externalId, name)` | Element type of the service list. |
| `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepository.java:9` | `List<ExternalProjectEntity> findByUserIdOrderByExternalIdAsc(Long userId)` | The read named by the task; exists already. |
| `src/main/java/com/pereira_a/sky/user/service/UserService.java:57-66` | `getUser(Caller, String)`: `canAccess` check, then lookup, `@Transactional(readOnly = true)` | Access-rule pattern for a read a regular user and the admin may call. |
| `src/main/java/com/pereira_a/sky/user/service/UserService.java:73-76` | `getUserId(String)`: case-insensitive lookup, throws `UserNotFoundException` | Resolves the internal id across features (also for the admin username, which has no row). |
| `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java:10-11` | `lower(u.username) = lower(:username)` | Source of case-insensitive lookup. |
| `src/main/java/com/pereira_a/sky/user/service/UserNotFoundException.java:10-13` | Slug `user-not-found`, title `User not found`, detail `The user does not exist.` | The `404` body; `detail` does not contain the username. |
| `src/main/java/com/pereira_a/sky/common/security/Caller.java:12-14` | `canAccess`: `admin || username.equalsIgnoreCase(...)` | The rule named by the task. |
| `src/main/java/com/pereira_a/sky/common/security/CallerArgumentResolver.java:27-39` | Builds `Caller` from the principal; `admin` from `ROLE_ADMIN` | Source of the `Caller` parameter. |
| `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:27-38` | Filter chain rules | `GET` on the path is covered by `authenticated()`; no rule names it. |
| `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:41-47` | Maps `ApiException` to `ProblemDetail` with `type` `<base-uri>#<slug>` | Produces the `404` body. |
| `src/main/java/com/pereira_a/sky/common/openapi/OpenApiConfiguration.java:69-72` | Reusable `NotFound` response ("does not exist, or belongs to a different user") | Referenced by `ref = "#/components/responses/NotFound"`. |
| `docs/api/problems.md:26` | `user-not-found` entry already covers "belongs to a different caller and the caller is not the admin" | No new problem entry needed. |
| `docs/api/openapi.yaml:124-177` | Committed path item for external projects | Diff target for AC-5. |

## Patterns to follow

| Pattern | Example | Applies to |
|---------|---------|------------|
| Read with ownership check: `if (!caller.canAccess(username)) throw new UserNotFoundException();` then lookup, `@Transactional(readOnly = true)` | `src/main/java/com/pereira_a/sky/user/service/UserService.java:57-66` | AC-2 |
| Cross-feature id resolution through the other feature's service | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java:40` | AC-2 |
| Service Javadoc with `@throws UserNotFoundException when ...` | `src/main/java/com/pereira_a/sky/user/service/UserService.java:51-56` | AC-2 |
| Documented `GET` operation: `@Operation(operationId, summary, description)`, `200` with `@Content(schema = @Schema(implementation = ...))`, `401`/`404`/`406`/`500` refs, hidden `Caller`, documented `username` path param | `src/main/java/com/pereira_a/sky/user/api/UserController.java:60-79` | AC-3, AC-5 |
| External project operation docs and `username` parameter wording | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java:35-66` | AC-5 |
| Response record with `@Schema(description, example)` per field and static `from(...)` mapper | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectResponse.java:9-21` | AC-3, AC-5 |
| Service unit test: constructor-built service, `@Mock` repository and `UserService`, parameterized username case | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java:43-66` | AC-2 |
| "Repository never read" on denied access: `verifyNoInteractions(...)` | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java:68-79`; `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java:154-159` | AC-2 |
| Slice test class setup (`@WebMvcTest`, imported security, `@MockitoBean CredentialsLookup`, admin properties, default `@WithMockUser alice`) | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java:37-54` | AC-3 |
| No ids in body: `bodyJson().extractingPath("$").asMap().containsOnlyKeys("externalId", "name")` | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java:70` | AC-3 |
| Slice `401` and `404 #user-not-found` assertions | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java:143-154`, `:171-185` | AC-3 |
| Entity fixture builder | `src/test/java/com/pereira_a/sky/fixtures/ExternalProjectFixtures.java:15-45` | AC-2 |
| Integration test class setup (RANDOM_PORT, `RestTestClient`, Testcontainers import, admin properties, truncate `tb_user ... cascade`) | `src/test/java/com/pereira_a/sky/externalproject/api/AddExternalProjectIntegrationTest.java:31-52` | AC-4 |
| Create user / add project through the API | `src/test/java/com/pereira_a/sky/externalproject/api/AddExternalProjectIntegrationTest.java:213-233` | AC-4 |
| Same `404` for other user and unknown user (compare `type`, `title`, `detail`) | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java:96-117` | AC-4 |
| Admin reads any user; admin username gives `404`; no credentials gives `401` | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java:120-150` | AC-4 |

## Tests

- **Framework:** JUnit 6 (Jupiter), Mockito (`MockitoExtension`, strict stubs), AssertJ, Spring `@WebMvcTest` + `MockMvcTester` + Spring Security Test, `@SpringBootTest(RANDOM_PORT)` + `RestTestClient`, Testcontainers `postgres:18`, ArchUnit.
- **Location:** `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java`, `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java`, `src/test/java/com/pereira_a/sky/externalproject/api/` (integration tests), `src/test/java/com/pereira_a/sky/fixtures/`, `src/test/java/com/pereira_a/sky/common/openapi/`.
- **Run:**
  - `./gradlew test --tests "*ExternalProjectServiceTest"`
  - `./gradlew test --tests "*ExternalProjectControllerTest"`
  - `./gradlew test --tests "*ListExternalProjectsIntegrationTest"` (Docker)
  - `./gradlew test --tests "*OpenApi*"` (Docker for `OpenApiSpecIntegrationTest`)
  - `./gradlew test --tests "*ArchitectureTest"`
  - Spec: `mise exec -- ./gradlew generateOpenApiDocs` (Docker; `AGENTS.md:40`)
  - Gate: `./gradlew spotlessApply`, `./gradlew compileJava compileTestJava`, `./gradlew test`; AC-1: `./gradlew build`
- **Not covered today:** no test for listing at any level. `findByUserIdOrderByExternalIdAsc` is covered by `ExternalProjectRepositoryIntegrationTest.java:85-117` (only-own rows, ascending order with lowercase ids).

## Constraints

| ID  | Constraint | Source | Applies to |
|-----|------------|--------|------------|
| C-1 | Another user's resources and an unknown username give the same `404`; ownership is checked in the service against `Caller` with the feature's not-found exception. | `docs/decisions/ADR-006 - Authentication and authorization.md:65,83`; `docs/decisions/ADR-007 - API conventions.md:76-78` | AC-2, AC-3, AC-4 |
| C-2 | The admin can act on any user; the admin is not a row in `tb_user` and has no external projects. | `docs/decisions/ADR-006 - Authentication and authorization.md:83,93`; `docs/decisions/ADR-007 - API conventions.md:76` | AC-2, AC-4 |
| C-3 | `403` only for operations that need a role; this endpoint is open to any authenticated caller, so no role rule exists for it. | `docs/decisions/ADR-007 - API conventions.md:78`; `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:35-38` | AC-3, AC-5 |
| C-4 | Collections are wrapped in an object `{ "items": [ ... ] }`. | `docs/decisions/ADR-007 - API conventions.md:109` | AC-3, AC-4, AC-5 |
| C-5 | Responses never contain internal ids (`id`, `user_id`). | `docs/decisions/ADR-005 - Identifiers.md:54,68`; `docs/decisions/ADR-007 - API conventions.md:111` | AC-3 |
| C-6 | `GET` returns `200 OK` with the collection. | `docs/decisions/ADR-007 - API conventions.md:85` | AC-3 |
| C-7 | Path lookups ignore case. | `docs/decisions/ADR-007 - API conventions.md:72`; `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java:10` | AC-2 |
| C-8 | `externalproject` never depends on `user.persistence`; `service`/`persistence` never import from `api`; layers go `api` → `service` → `persistence`. | `AGENTS.md:97-101`; `src/test/java/com/pereira_a/sky/ArchitectureTest.java:21-68` | AC-1, AC-2 |
| C-9 | Swagger annotations only in `..api..` and `common.openapi`. | `AGENTS.md:109`; `src/test/java/com/pereira_a/sky/ArchitectureTest.java:130-136` | AC-1, AC-5 |
| C-10 | Services do not depend on Spring Security types; `Caller` is a plain record in `common.security`. | `docs/decisions/ADR-006 - Authentication and authorization.md:96`; `src/main/java/com/pereira_a/sky/common/security/Caller.java:6` | AC-2 |
| C-11 | `@Transactional` on service methods only; controllers call one service method and map the result, never return entities; DTOs are records. | `AGENTS.md:78-82` | AC-2, AC-3 |
| C-12 | Every operation documents `operationId`, tag, summary, description with who may call it, every status, and every DTO field with description and example; every operation has `401`; error responses are `application/problem+json`; every top-level body schema property has a description. | `AGENTS.md:108`; `src/test/java/com/pereira_a/sky/common/openapi/OpenApiConventionsTest.java:43-83` | AC-1, AC-5 |
| C-13 | `docs/api/openapi.yaml` is generated, never hand-edited, committed in the same PR, and the committed file must equal the live spec. | `AGENTS.md:110-113`; `src/test/java/com/pereira_a/sky/common/openapi/OpenApiSpecIntegrationTest.java:151-159` | AC-1, AC-5 |
| C-14 | Unit tests: no Spring context, constructor-built class under test, strict stubs, AssertJ only, one behavior per test, parameterized variations, fixtures for data. | `docs/decisions/ADR-008 - Testing strategy.md:67-80`; `AGENTS.md:57-58`; `src/test/java/com/pereira_a/sky/TestCodeArchitectureTest.java:13-15` | AC-2 |
| C-15 | Slice tests cover success, domain errors, not-found and role rules; generic behavior (`406`, `415`, malformed input, wrong credentials) is not repeated per endpoint. | `AGENTS.md:62-63`; `docs/decisions/ADR-009 - Test scope for endpoints.md:22-24` | AC-3 |
| C-16 | Integration tests: real HTTP via `RestTestClient`, truncate before each test, no `@MockitoBean`, not `@Transactional`, PostgreSQL in Testcontainers, never H2. | `docs/decisions/ADR-008 - Testing strategy.md:97-104`; `AGENTS.md:59` | AC-4 |
| C-17 | Migrations on `main` and Accepted ADRs are immutable; `docs/tasks/`, `lombok.config`, `AGENTS.md` are off-limits. | `AGENTS.md:95,116-124` | all |
| C-18 | Lombok limited to `@RequiredArgsConstructor`, `@Slf4j`, `@Getter`, `@Setter`, `@NoArgsConstructor`; constructor injection only. | `AGENTS.md:71-73`; `src/test/java/com/pereira_a/sky/ArchitectureTest.java:98-101` | AC-1 |
| C-19 | Error Prone warnings fail the build (`-Werror`). | `AGENTS.md:90`; `build.gradle.kts:63-67` | AC-1 |
| C-20 | Never log email addresses, passwords or `Authorization` headers. | `AGENTS.md:129` | AC-2, AC-3 |
| C-21 | Branch `feature/T12`, Conventional Commits with scope (`externalproject`), draft PR with title `<type>: <summary> (T12)` and filled template. | `AGENTS.md:138-151`; `.github/pull_request_template.md` | AC-6 |

## Assumptions check

| Ingest ID | Status | Evidence |
|-----------|--------|----------|
| A-1 | confirmed | `ExternalProjectRepository.java:9` is a derived query with `OrderByExternalIdAsc`, so PostgreSQL sorts with the column's collation. `V2__create_user_external_project_table.sql:4` declares `external_id varchar(200)` with no `COLLATE`; no collation setting exists in `src/main/resources` or `compose.yaml`; tests use the default `postgres:18` image (`TestcontainersConfiguration.java:15`). The database default collation therefore decides the order (see R-3). |
| A-2 | confirmed | ADR-007 states only `{ "items": [ ... ] }` and that paging or totals can be added later (`docs/decisions/ADR-007 - API conventions.md:109`). No other collection DTO exists in `src/main/java` to compare against (`grep items` finds none). |
| A-3 | confirmed | `docs/decisions/ADR-009 - Test scope for endpoints.md:22-24` and `AGENTS.md:62-63` assign generic behavior to `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`; AC-3 and AC-4 list `401` explicitly. |

## Risks

| ID  | Risk | Evidence | Impact |
|-----|------|----------|--------|
| R-1 | The filter chain has no rule for `GET /api/v1/users/*/external-projects`; it relies on `anyRequest().authenticated()`. A later broad rule placed before it (for example `/api/v1/users/**`) would change this endpoint's access. The `POST` rule is method-specific, so it does not apply to `GET` today. | `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:29-38` | low |
| R-2 | `OpenApiConventionsTest.everyBodyField_hasDescription` requires a description on every top-level property of a response schema, so the `items` array property of `ExternalProjectList` must render with a description in the springdoc 3.3.0 / OpenAPI 3.1 output. How springdoc renders a description on a `List` record component was not checked. | `src/test/java/com/pereira_a/sky/common/openapi/OpenApiConventionsTest.java:75-83`; `build.gradle.kts:33`; `docs/api/openapi.yaml:1` | medium |
| R-3 | Ordering uses the database collation, not Java `String` order. With the default `postgres:18` locale (not `C`), mixed-case or punctuated `externalId` values can sort differently from a byte or `String.compareTo` order, so a test that builds the expected order in Java can disagree with the database. The existing repository test uses only lowercase ids. | `src/main/resources/db/migration/V2__create_user_external_project_table.sql:4`; `src/test/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java:85-117`; `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java:15` | low |
| R-4 | AC-5 allows only the new operation and `ExternalProjectList` in the spec diff. Text that is shared with the existing spec (the `External projects` tag description, the class-level `@Tag`, the reusable `NotFound` response in `OpenApiConfiguration`) also renders into `openapi.yaml`, so a change there widens the diff. The tag text today mentions only adding projects. | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java:27-30`; `docs/api/openapi.yaml:17-19`; `src/main/java/com/pereira_a/sky/common/openapi/OpenApiConfiguration.java:69-72` | low |
| R-5 | Under `UserService.getUserId`, the admin username has no row, so `getUserId` throws `UserNotFoundException`; the admin calling with the admin username gets `404`, which matches the task. A caller that passes `canAccess` but whose row was deleted concurrently also gets `404` from `getUserId`. No issue found, noted for test design. | `src/main/java/com/pereira_a/sky/user/service/UserService.java:73-76`; `docs/decisions/ADR-006 - Authentication and authorization.md:93` | low |
| R-6 | `getUserId` and the project read run as separate repository calls; `getUserId` has its own `@Transactional(readOnly = true)`. If the new method is read-only transactional, `getUserId` joins it (default propagation `REQUIRED`). No defect found. | `src/main/java/com/pereira_a/sky/user/service/UserService.java:73`; `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java:35-40` | low |

## Open questions

| ID   | Question | Blocking | Who can answer |
|------|----------|----------|----------------|
| RQ-1 | No ADR file has a status field, while `AGENTS.md:95` makes only Accepted ADRs binding. Are ADR-005 to ADR-009 accepted, as T01-T11 assumed? **Answered (v2): yes.** ADR-005 to ADR-009 are accepted and binding, so C-1 to C-7 and C-14 to C-16 stand, and the ADRs are immutable (C-17). | no | Project owner |
| RQ-2 | The `External projects` tag description says only "A user adds external projects to their own user". Should it stay unchanged to keep the AC-5 diff to this operation and `ExternalProjectList`, or may it mention listing (which adds a tag change to the diff)? | no | Project owner / task author |
| RQ-3 | The existing `ExternalProjectService` class Javadoc reads "Adds external projects to users." Is updating it in scope? It does not affect any contract. | no | Project owner |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial research |
| 2 | Feedback: RQ-1 answered "yes" (ADR-005 to ADR-009 are accepted). Changed: RQ-1 marked answered, and the ADR status row in Project guidance records the confirmation. Not changed: RQ-2 and RQ-3 stay open (not answered). Gate stays `pass`. |
