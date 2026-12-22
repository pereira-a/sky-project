---
task_id: T09
phase: research
version: 1
based_on_ingest_version: 1
status: complete
gate: pass
blocking_questions: 0
contradicted_assumptions: 0
created_at: 2026-12-21T23:39:02Z
model: deepseek-flash
---

# Research: T09 - Retrieve user

## Summary

The change lands in the existing user feature: `UserController` gains a `GET /api/v1/users/{username}` operation, `UserService` gains `getUser(Caller, String)`, and a new `UserNotFoundException` joins the `UserException` hierarchy. The building blocks already exist: the case-insensitive repository lookup, `Caller.canAccess(String)`, the `CallerArgumentResolver`, the `ApiException`-to-`ProblemDetail` mapping, the `UserResponse` record, the shared `NotFound` OpenAPI response and the spec checks. The most important constraint is ADR-006: the ownership check runs in the service against `Caller` and a non-admin asking for another user gets the same `404` as a missing user, with the admin being no row in `tb_user`.

## Project guidance

| Source | Relevant points |
|--------|-----------------|
| `AGENTS.md:62-64` | Every endpoint has slice tests for success, validation, each domain error and role rules; every new domain error has a test asserting status and `ProblemDetail` body including `type`. |
| `AGENTS.md:79-85` | Controllers never return JPA entities; responses never contain the password or hash; `@Transactional` on service methods; one base exception per feature; one `@RestControllerAdvice`. |
| `AGENTS.md:108-114` | Every endpoint documented in its controller (tag, `operationId`, summary, description with who can call it and every status, DTO fields with description, example, constraints); `docs/api/openapi.yaml` generated, never edited by hand; regenerate with `mise exec -- ./gradlew generateOpenApiDocs` (needs Docker) and commit in the same PR. |
| `AGENTS.md:116-124` | Off-limits paths (migrations on `main`, accepted ADRs, `docs/tasks/`, `lombok.config`, `AGENTS.md`). |
| `docs/decisions/ADR-005 - Identifiers.md:41-54` | API requests and responses never contain table internal ids; username is the public identifier. |
| `docs/decisions/ADR-006 - Authentication and authorization.md:83-84` | For every `{username}` path the service checks the caller (admin, or matching username ignoring case); anyone else gets the feature's not-found exception; code never compares a username with the admin username. |
| `docs/decisions/ADR-006 - Authentication and authorization.md:93-96` | The admin is not a row in `tb_user` and has no user resource; controllers build a `Caller` record and pass it to the service; services do not depend on Spring Security types. |
| `docs/decisions/ADR-007 - API conventions.md:71-77` | Path is `/users/{username}`; path lookups ignore case; another caller's request returns `404` identical to an unknown username; `403` only for role-gated operations. |
| `docs/decisions/ADR-007 - API conventions.md:89-120` | Every created resource has a `GET`; status table; DTO records per operation; responses never contain passwords, hashes or internal ids; `type` is `about:blank` for plain HTTP errors and `<base-uri>#<slug>` for domain errors; `detail` is client-facing and leaks no internals. |
| `docs/decisions/ADR-008 - Testing strategy.md:58-89` | Test pyramid and tools; unit tests with constructor-injected class under test, strict stubs, one behaviour per test; slice tests with `@WebMvcTest(UserController.class)`, `MockMvcTester`, `@WithMockUser`, assert no password or hash in responses. |
| `docs/decisions/ADR-008 - Testing strategy.md:99-104` | Integration tests: `@SpringBootTest(RANDOM_PORT)`, `RestTestClient`, one class per use case named `<UseCase>IntegrationTest`, truncate before each test, no `@MockitoBean`, admin credentials from test properties, same context configuration. |
| `docs/decisions/ADR-009 - Test scope for endpoints.md:22-24` | Slice tests cover success, validation, domain errors, `404` on not-found and role rules (`401`, `403`); `406` and wrong credentials are tested once in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. |
| `docs/api/problems.md:14-25` | How to add an entry: concrete exception in the feature `service` package with status, slug, title, detail; row in the catalogue; slug matches anchor `#<slug>`. |
| `.agents/work/T08/` (`plan.md`, `implement.md`) | T08 delivered `UserResponse`, `UserException`, shared OpenAPI responses, both spec checks, the regeneration flow, and the slice-test setup (annotations, class default caller). |

## Acceptance criteria map

| AC | Components and files | Behavior today | Notes |
|----|----------------------|----------------|-------|
| AC-1 | `build.gradle.kts:64-79`; `src/test/java/com/pereira_a/sky/ArchitectureTest.java:18-137`; `src/test/java/com/pereira_a/sky/common/openapi/OpenApiConventionsTest.java:21-117`; `src/test/java/com/pereira_a/sky/common/openapi/OpenApiSpecIntegrationTest.java:20-59` | The build runs all tests, `spotlessCheck`, Error Prone; `ArchitectureTest` enforces layers and the Swagger-annotation package rule (`ArchitectureTest.java:130-137`); `OpenApiSpecIntegrationTest` compares the live `/v3/api-docs.yaml` with the committed `docs/api/openapi.yaml` (`OpenApiSpecIntegrationTest.java:34-42`) | No change needed to the build; the new code and spec must keep these green. |
| AC-2 | `src/main/java/com/pereira_a/sky/user/service/UserService.java:18-69`; `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java:10-11`; `src/main/java/com/pereira_a/sky/common/security/Caller.java:6-14`; `src/main/java/com/pereira_a/sky/user/service/UserResult.java:7`; `src/main/java/com/pereira_a/sky/user/service/UserException.java:9-19`; `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java:28-131` | `UserService` has only `createUser`, which builds `UserResult` from the saved entity without the hash (`UserService.java:43-44`). `UserRepository.findByUsername` already queries case-insensitively (`UserRepository.java:10-11`) and is covered (`UserRepositoryIntegrationTest.java:30-38`). `Caller.canAccess(username)` returns true for admin or case-insensitive username match (`Caller.java:12-14`). There is no `UserNotFoundException` and no `getUser` method | `getUser` does not exist; the exception does not exist. |
| AC-3 | `src/main/java/com/pereira_a/sky/user/api/UserController.java:21-53`; `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java:37-175`; `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:41-47` | `UserController` has only `createUser` (`POST`). `UserControllerTest` is a `@WebMvcTest(UserController.class)` slice importing `SecurityConfiguration` and `ProblemDetailResponseWriter`, with `@MockitoBean UserService` and class default `@WithMockUser(username = AdminFixtures.USERNAME, roles = "ADMIN")` (`UserControllerTest.java:37-42`). `GlobalExceptionHandler.handleApiException` maps any `ApiException` to `type = base-uri + "#" + slug`, its title and detail (`GlobalExceptionHandler.java:41-47`) | No `Caller`-taking handler exists today, so the slice does not yet exercise the `CallerArgumentResolver` wiring. |
| AC-4 | `src/test/java/com/pereira_a/sky/user/api/CreateUserIntegrationTest.java:28-191`; `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:27-34`; `src/main/java/com/pereira_a/sky/common/security/SkyUserDetailsService.java:22-34`; `src/test/java/com/pereira_a/sky/fixtures/UserFixtures.java:6-53`; `src/test/java/com/pereira_a/sky/fixtures/AdminFixtures.java:5-9` | `CreateUserIntegrationTest` is the only user HTTP integration test; it truncates `tb_user` before each test and authenticates with `RestTestClient` Basic auth. `POST` sets `Location: /api/v1/users/{username}` (`UserController.java:49-51`). The filter chain requires `ROLE_ADMIN` only for exact `POST`/`GET /api/v1/users`; any other request, including `GET /api/v1/users/{username}`, needs only authentication (`SecurityConfiguration.java:29-34`). `SkyUserDetailsService` returns the configured admin as `ROLE_ADMIN` and never reads `tb_user` for the admin (`SkyUserDetailsService.java:22-25`) | No `RetrieveUserIntegrationTest` exists; no `GET` operation exists to resolve `Location`. |
| AC-5 | `docs/api/openapi.yaml:17-59`; `src/main/java/com/pereira_a/sky/common/openapi/OpenApiConfiguration.java:33-135`; `build.gradle.kts:73-85`; `OpenApiSpecIntegrationTest.java:34-42` | The spec has one path `/api/v1/users` with `post`. Components already include `NotFound` with description "The resource or route does not exist, or belongs to a different user." (`OpenApiConfiguration.java:68-72`, `openapi.yaml:93-99`), `ProblemDetail`, `UserResponse` and all shared error responses. Spec generation runs the app via the springdoc plugin against `http://localhost:8080/v3/api-docs.yaml` with the local `sky:sky` admin from `mise.toml` (`build.gradle.kts:73-85`) | Per A-3 the new operation can reference the existing `NotFound` component; no new error component is expected to be needed. |
| AC-6 | `docs/api/problems.md:20-25` | The catalogue lists `email-already-registered` and `username-already-taken`; no `user-not-found` row | One row to add, following `problems.md:16-18`. |
| AC-7 | `git` state: branch `main` at `3f98631` (T08 merge), clean tree; `AGENTS.md:137-149` | No `feature/T09` branch exists; git conventions are in `AGENTS.md` | Ingest stated the tree was on `feature/T08` at the same commit; actual branch is `main` at `3f98631`. |

## Relevant code

| Path | Role | Why it matters |
|------|------|----------------|
| `src/main/java/com/pereira_a/sky/user/api/UserController.java` | User REST controller (`POST /api/v1/users`) | Entry point for AC-3; carries the documentation style to mirror (`UserController.java:29-45`). |
| `src/main/java/com/pereira_a/sky/user/api/UserResponse.java` | Response DTO `username`, `email`, `name` | Response body of the new operation (AC-5, ADR-007). |
| `src/main/java/com/pereira_a/sky/user/service/UserService.java` | User business logic | Target of `getUser` (AC-2). |
| `src/main/java/com/pereira_a/sky/user/service/UserResult.java` | Service-layer user view without hash | Return type of `getUser`. |
| `src/main/java/com/pereira_a/sky/user/service/UserException.java` | Base exception for user domain errors | Base of `UserNotFoundException` (`ArchitectureTest.java:113-118` keeps it in `..service..`). |
| `src/main/java/com/pereira_a/sky/user/service/UsernameAlreadyTakenException.java` | 409 domain exception | Style reference for the new exception (status, slug, title, detail constants). |
| `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java` | JPA repository | Already has case-insensitive `findByUsername` (`UserRepository.java:10-11`). |
| `src/main/java/com/pereira_a/sky/user/persistence/UserEntity.java` | JPA entity | Source of `username`, `email`, `name`; `passwordHash` must not leave the service. |
| `src/main/java/com/pereira_a/sky/common/security/Caller.java` | Authenticated caller record | Already exposes `canAccess(String)` (`Caller.java:12-14`). |
| `src/main/java/com/pereira_a/sky/common/security/CallerArgumentResolver.java` | Resolves controller `Caller` parameters | Builds `Caller` from the principal; throws `IllegalStateException` when unauthenticated (`CallerArgumentResolver.java:33-38`). |
| `src/main/java/com/pereira_a/sky/common/security/CallerWebMvcConfiguration.java` | Registers the resolver as a `WebMvcConfigurer` | Needed so slice tests can resolve `Caller` (`CallerWebMvcConfiguration.java:8-14`). |
| `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` | Filter chain | `GET /api/v1/users/{username}` falls under `.anyRequest().authenticated()` (`SecurityConfiguration.java:27-34`). |
| `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java` | Maps `ApiException` to `ProblemDetail` | Sets `type` from the slug and `about:blank` fallback (`GlobalExceptionHandler.java:41-47,97-103`). |
| `src/main/java/com/pereira_a/sky/common/openapi/OpenApiConfiguration.java` | Reusable OpenAPI responses and schemas | `NotFound`, `ProblemDetail`, `UserResponse` already declared (`OpenApiConfiguration.java:43-88`). |
| `docs/api/problems.md` | Problem catalogue | Row for `user-not-found` (AC-6). |
| `docs/api/openapi.yaml` | Committed OpenAPI spec | Regenerated file; currently only `POST /api/v1/users`. |
| `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | Slice tests | Pattern and setup for AC-3. |
| `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | Unit tests | Pattern and setup for AC-2. |
| `src/test/java/com/pereira_a/sky/user/api/CreateUserIntegrationTest.java` | HTTP integration tests | Pattern and setup for AC-4. |

## Patterns to follow

| Pattern | Example | Applies to |
|---------|---------|------------|
| Domain exception with status, slug, title, detail constants and a cause constructor | `src/main/java/com/pereira_a/sky/user/service/UsernameAlreadyTakenException.java:8-22` | AC-2, AC-6 |
| Spring Data query method that ignores case | `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java:10-11` | AC-2 |
| Read-only transactional service method | `src/main/java/com/pereira_a/sky/user/service/UserCredentialsService.java:19-25` | AC-2 |
| Ownership check against `Caller` | `src/main/java/com/pereira_a/sky/common/security/Caller.java:12-14` | AC-2 |
| Controller operation with full springdoc annotations | `src/main/java/com/pereira_a/sky/user/api/UserController.java:29-52` | AC-3, AC-5 |
| Entity to `UserResult` mapping in the service | `src/main/java/com/pereira_a/sky/user/service/UserService.java:43-44` | AC-2 |
| Slice test for a user endpoint with mocked service | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java:37-175` | AC-3 |
| Service unit test with mocks and constructor injection | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java:28-131` | AC-2 |
| HTTP integration test with Truncate-before-each and real Basic auth | `src/test/java/com/pereira_a/sky/user/api/CreateUserIntegrationTest.java:28-191` | AC-4 |
| Entity fixture builder | `src/test/java/com/pereira_a/sky/fixtures/UserFixtures.java:6-53` | AC-2, AC-4 |
| Shared OpenAPI error response reference | `src/main/java/com/pereira_a/sky/common/openapi/OpenApiConfiguration.java:68-72` | AC-5 |

## Tests

- **Framework:** JUnit 6 (Jupiter), Mockito, AssertJ, ArchUnit; `@WebMvcTest` + `MockMvcTester` + Spring Security Test for controller slices; `@SpringBootTest(RANDOM_PORT)` + `RestTestClient` + Testcontainers PostgreSQL 18 for integration tests; `@DataJpaTest` for repository slices.
- **Location:** `src/test/java/com/pereira_a/sky/` mirroring main packages: `user/api/`, `user/service/`, `user/persistence/`, `common/`, `fixtures/`, root `src/test/java/com/pereira_a/sky/`.
- **Run:** all tests `./gradlew test`; single class `./gradlew test --tests "*ClassName"`; integration tests `./gradlew test --tests "*IntegrationTest"`; the full gate for AC-1 is `./gradlew build` (needs Docker). Format `./gradlew spotlessApply` / `./gradlew spotlessCheck`. Spec regeneration: `mise exec -- ./gradlew generateOpenApiDocs` (needs Docker and the `mise.toml` env).
- **Not covered today:**
  - No controller in a `@WebMvcTest` slice takes a `Caller` parameter, so the `CallerArgumentResolver` registration inside the slice context is not exercised today (`UserControllerTest.java:37-42` imports only `SecurityConfiguration` and `ProblemDetailResponseWriter`).
  - `GET /api/v1/users/{username}` has no endpoint, slice, integration or OpenAPI entry.
  - `GeneratorTest`/no other test covers case-insensitive retrieval through HTTP; only the repository slice covers case-insensitive `findByUsername` (`UserRepositoryIntegrationTest.java:30-38`).
  - No test asserts that a non-admin requesting another user's `GET` gets the identical `404` body as an unknown username; ADR-007 Confirmation (`ADR-007 - API conventions.md:141`) names this check.

## Constraints

| ID | Constraint | Source | Applies to |
|----|------------|--------|------------|
| C-1 | Feature dependencies go one way: `api` → `service` → `persistence`; `service` and `persistence` never import `api`; no feature uses another feature's repository. | `ArchitectureTest.java:22-68`, `AGENTS.md:98-101` | AC-2, AC-3 |
| C-2 | API exception classes extend `ApiException` and live in `..service..` or `common.error`. | `ArchitectureTest.java:113-118`, `AGENTS.md:84` | AC-2, AC-6 |
| C-3 | Swagger annotations are only used in `..api..` and `common.openapi`. | `ArchitectureTest.java:130-137`, `AGENTS.md:109` | AC-3, AC-5 |
| C-4 | Ownership is checked in the service against `Caller`; anyone other than the admin or the username owner gets the feature's not-found exception; authorization never compares usernames with the admin username. | `ADR-006 - Authentication and authorization.md:83-84` | AC-2, AC-4 |
| C-5 | The admin is not a row in `tb_user` and has no user resource; `SkyUserDetailsService` serves the admin without the repository. | `ADR-006 - Authentication and authorization.md:93`, `SkyUserDetailsService.java:22-25` | AC-4 |
| C-6 | Services do not depend on Spring Security types; controllers pass the resolved `Caller` to the service. | `ADR-006 - Authentication and authorization.md:96` | AC-2, AC-3 |
| C-7 | Path lookups ignore case; another user's request returns `404` identical to an unknown username; `403` only for role-gated operations. | `ADR-007 - API conventions.md:71-78`, `spec.md:43` | AC-2, AC-4 |
| C-8 | Responses never contain passwords, hashes or internal ids. | `ADR-007 - API conventions.md:111`, `AGENTS.md:80` | AC-2, AC-3, AC-4 |
| C-9 | Domain errors use `type = <base-uri>#<slug>` and `about:blank` for plain HTTP errors; `detail` is client-facing and leaks no internals, and per task does not repeat the username. | `ADR-007 - API conventions.md:117-120`, `GlobalExceptionHandler.java:41-47`, `spec.md:43` | AC-3, AC-4, AC-6 |
| C-10 | Every domain error has a test asserting status and the `ProblemDetail` body, including `type`. | `AGENTS.md:64` | AC-3 |
| C-11 | Slice tests cover success, each validation rule, each domain error and role rules (`401`, `403` per disallowed role); generic `406` and wrong credentials stay in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. | `AGENTS.md:62`, `ADR-009 - Test scope for endpoints.md:22-24`, `GlobalExceptionHandlerTest.java:194-202`, `AuthenticationIntegrationTest.java:114-136` | AC-3 |
| C-12 | Service unit tests mock collaborators, construct the class under test directly, keep strict stubs, one behaviour per test, AssertJ only, no JUnit assertions. | `ADR-008 - Testing strategy.md:69-75`, `TestCodeArchitectureTest.java:10-15` | AC-2 |
| C-13 | Integration tests use `@SpringBootTest(RANDOM_PORT)`, `RestTestClient`, Testcontainers PostgreSQL, truncate before each test, no `@MockitoBean`, admin test properties, same context configuration. | `ADR-008 - Testing strategy.md:97-105`, `TestcontainersConfiguration.java:9-17`, `AdminFixtures.java:5-9` | AC-4 |
| C-14 | Every endpoint documented in its controller: tag, `operationId`, summary, description with who may call it and every status, DTO fields with description, example and constraints; path parameter with description and example. | `AGENTS.md:108`, `spec.md:57` | AC-3, AC-5 |
| C-15 | `docs/api/openapi.yaml` is generated from code with `mise exec -- ./gradlew generateOpenApiDocs` and committed; never edited by hand; `OpenApiSpecIntegrationTest` fails when it is stale. | `AGENTS.md:110-114`, `OpenApiSpecIntegrationTest.java:34-42` | AC-1, AC-5 |
| C-16 | Problem catalogue row format and slug-to-anchor rule. | `docs/api/problems.md:14-25` | AC-6 |
| C-17 | `@Transactional` on service methods, never on controllers; request DTOs validated with Bean Validation; constructor injection only; allowed Lombok annotations only. | `AGENTS.md:82-83`, `AGENTS.md:71-72` | AC-2, AC-3 |
| C-18 | Branch `feature/T09`, Conventional Commits, draft PR with the template filled in. | `AGENTS.md:137-149`, `spec.md:83` | AC-7 |
| C-19 | Never edit accepted ADRs, migrations on `main`, `docs/tasks/` or `AGENTS.md`. | `AGENTS.md:116-124` | All |

## Assumptions check

| Ingest ID | Status | Evidence |
|-----------|--------|----------|
| A-1 | confirmed | `spec.md` and `docs/api/problems.md:14-18` fix the slug, status `404` and that `detail` must not repeat the username, not the wording; T08 chose its own title and detail in `UsernameAlreadyTakenException.java:10-13` and `EmailAlreadyRegisteredException.java:10-13`. |
| A-2 | confirmed | `ADR-009 - Test scope for endpoints.md:22-24` and `AGENTS.md:62` assign `406` and wrong credentials to shared tests; both exist in `GlobalExceptionHandlerTest.java:194-202` and `AuthenticationIntegrationTest.java:114-136`; AC-3 lists only `200`, `404`, `401` without credentials (`ingest.md` AC-3). |
| A-3 | confirmed | `OpenApiConfiguration.java:68-72` and `docs/api/openapi.yaml:93-99` already define the shared `NotFound` response; `OpenApiConfiguration.java:73-81` defines `Conflict`; a new operation has an existing `#/components/responses/NotFound` component to reference; `Conflict` is already shared the same way (`openapi.yaml:50-51`). |

## Risks

| ID | Risk | Evidence | Impact |
|----|------|----------|--------|
| R-1 | The slice context may not resolve the `Caller` parameter: no current slice imports `CallerWebMvcConfiguration`, and only `SecurityConfiguration` and `ProblemDetailResponseWriter` are imported in `UserControllerTest.java:38`. If the resolver is absent, the slice fails or binds `Caller` incorrectly; if the principal is missing, `CallerArgumentResolver` throws `IllegalStateException`. | `UserControllerTest.java:37-42`, `CallerWebMvcConfiguration.java:8-14`, `CallerArgumentResolver.java:33-38` | medium |
| R-2 | The negative path must throw `UserNotFoundException` before returning any repository result and must produce the same `title` and `detail` for "unknown user" and "another user" so integration assertions on equal bodies pass. | `spec.md:43`, `ADR-006 - Authentication and authorization.md:83` | medium |
| R-3 | An admin requesting the admin username authenticates as the admin (`SkyUserDetailsService.java:22-25`), passes `Caller.canAccess`, and then finds no row; it must still return `404`. | `SkyUserDetailsService.java:22-25`, `UserRepository.java:10-11` | low |
| R-4 | Spec regeneration starts the app on port 8080 through the springdoc plugin with local `sky:sky` credentials and needs Docker and `mise` env; a stale committed spec fails `OpenApiSpecIntegrationTest`. | `build.gradle.kts:73-85`, `OpenApiSpecIntegrationTest.java:34-42`, `AGENTS.md:110-114` | medium |
| R-5 | The shared `NotFound` response description does not mention `#user-not-found`; the slug must appear in the operation documentation so clients can find it, and no test enforces this (only `AGENTS.md:108` and review). | `OpenApiConfiguration.java:68-72`, `OpenApiConventionsTest.java:38-83` | low |
| R-6 | `Error Prone` warnings fail the build with `-Werror` and formatting is enforced by spotless; both gate commands must exit 0. | `build.gradle.kts:64-70`, `AGENTS.md:42-45` | low |

## Open questions

| ID | Question | Blocking | Who can answer |
|----|----------|----------|----------------|
| RQ-1 | Where exactly should the OpenAPI diff carry the `#user-not-found` reference: in the operation description (as `createUser` does for `#username-already-taken` at `UserController.java:29-33`), in a description of the operation's `404` response, or both, given that the shared `NotFound` component is generic and other operations also use it? | no | Maintainer / plan phase; A-3 already fixes that no new 404 component is added and AC-5 bounds the diff. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial research |
