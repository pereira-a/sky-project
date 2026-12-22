---
task_id: T08
phase: research
version: 2
based_on_ingest_version: 2
status: complete
gate: pass
blocking_questions: 0
contradicted_assumptions: 0
created_at: 2026-12-21T19:15:51Z
model: deepseek-v4-flash
---

# Research: T08 - Create user

## Summary

T08 lands on top of the T05 persistence layer (`UserEntity`, `UserRepository`), the T06 error handling foundation (`ApiException`, `GlobalExceptionHandler`, `ProblemDetailResponseWriter`), and the T07 security setup (`SecurityConfiguration` already restricts `POST /api/v1/users` to `ROLE_ADMIN`, `PasswordEncoder` bean). There is no controller, no `UserService`, no `user.api` classes, no springdoc dependency and no `docs/api/openapi.yaml` yet; there is also no `updateOpenApiSpec` Gradle task. On `main`, the owner has added the `AGENTS.md` "API contract" section (naming `common.openapi` and `./gradlew updateOpenApiSpec`) and `ADR-009`, which narrows endpoint tests to feature behavior and role rules and leaves generic error cases in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. The strongest constraints remain the one-way feature layering (`ArchitectureTest`), the existing `ProblemDetail` error mapping and `docs/api/problems.md` catalogue format, the database unique indexes on `lower(username)` / `lower(email)` with translation on constraint name, and the ADR-008/ADR-009 test conventions.

## Project guidance

| Source | Relevant points |
|--------|-----------------|
| `AGENTS.md:92-103` | Feature packages `user`, `externalproject`, `common`; dependencies `api` to `service` to `persistence`; `service` and `persistence` never import `api`; `ArchitectureTest` enforces the rules. |
| `AGENTS.md:65-90` | Java 21 only, Spring Boot 4 APIs (`jakarta.*`, Jackson 3), constructor injection, restricted Lombok annotations, DTOs are records, no password or hash in responses, controllers have no business logic, `@Transactional` on service methods, Bean Validation + `@Valid`, one `@RestControllerAdvice`, Error Prone warnings fail the build. |
| `AGENTS.md:46-63` | Test pyramid, naming, AssertJ only, no H2, feature tests check feature behavior and do not repeat generic framework behavior; generic behavior is tested once in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`; every endpoint has slice tests for success, each validation rule, each domain error and role rules; new domain errors assert status and `ProblemDetail` including `type`. |
| `AGENTS.md:105-111` | "API contract" section already present: controller documentation rules; `io.swagger..` annotations only in `..api..` and `common.openapi`; `docs/api/openapi.yaml` generated with `./gradlew updateOpenApiSpec`; `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest` behavior. |
| `AGENTS.md:113-121` | Off-limits paths, including `AGENTS.md` itself ("only changed by the project owner"). |
| `AGENTS.md:123-130` | Security rules; new dependencies need a note in the PR description. |
| `AGENTS.md:132-148` | Git and PR conventions: `feature/<task-id>`, Conventional Commits, draft PR with `.github/pull_request_template.md`. |
| `AGENTS.md:40` | Commands table lists `./gradlew updateOpenApiSpec` (needs Docker). |
| `docs/decisions/ADR-002 - Architecture and quality gates.md:57-64` | Feature packages, one-way layering, one `ArchitectureTest`, Spotless + Error Prone gates. |
| `docs/decisions/ADR-002 - Architecture and quality gates.md:76-81` | Confirmation: deliberate violation is tried once when ArchUnit rules are added. |
| `docs/decisions/ADR-004 - Persistence and migrations.md:103-110` | `@Transactional` on public service methods only, `readOnly = true` for reads; unique-constraint violation translated in the service by constraint name; database decides races. |
| `docs/decisions/ADR-004 - Persistence and migrations.md:112-116` | Service takes command records and returns result records; controllers map DTOs; result records never contain the password hash. |
| `docs/decisions/ADR-006 - Authentication and authorization.md:79-97` | `POST /api/v1/users` requires `ROLE_ADMIN`; admin username in any case returns `409`; password rules 15-64 chars and max 72 UTF-8 bytes; `DelegatingPasswordEncoder` with `{bcrypt}`; admin is not a user row; controllers pass `Caller` to services. |
| `docs/decisions/ADR-006 - Authentication and authorization.md:114-126` | Confirmation: `401`/`403`/`201` on `POST /api/v1/users`, stored hash starts with `{bcrypt}`, admin username in any case gets `409`. |
| `docs/decisions/ADR-007 - API conventions.md:65-121` | `/api/v1`, `201` with `Location`, `ProblemDetail` contract, `about:blank` vs absolute `#slug` type, `errors` member, unknown fields rejected, null fields included, no passwords/hashes/internal ids. |
| `docs/decisions/ADR-007 - API conventions.md:136-142` | Confirmation: controller tests assert status, headers (`Location`, `Content-Type`) and problem body for every error path (refined to feature error paths by ADR-009). |
| `docs/decisions/ADR-008 - Testing strategy.md:56-111` | Test levels, tools, `@WebMvcTest` slice setup, `@SpringBootTest` integration setup, shared Testcontainers configuration, fixture builders, JaCoCo 80% floor. |
| `docs/decisions/ADR-009 - Test scope for endpoints.md:18-25` | Endpoint slice tests check success, validation rules, domain errors, `404` when applicable and role rules; integration tests check main flow, database failures and role rules; generic behavior tested once in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. Supersedes ADR-008's per-endpoint `415`/`406` rules. |
| `docs/api/problems.md:1-23` | Problem catalogue format, member descriptions, how to add an entry; catalogue table is currently empty. |
| `.agents/work/T08/spec.md:29-86` | T08 description, request table, error table, user feature, springdoc requirements and committed-spec requirements; refreshed in ingest v2. |
| `.agents/work/T08/spec.md:88-115` | T08 acceptance criteria, verbatim; AC-4 no longer lists per-endpoint generic `400`/`415` cases. |

## Acceptance criteria map

| AC   | Components and files | Behavior today | Notes |
|------|----------------------|----------------|-------|
| AC-1 | `build.gradle.kts:3-9,49-69` | `build` runs compilation with Error Prone `-Werror`, Spotless check, and JUnit tests; no JaCoCo plugin is configured (see R-1); no `updateOpenApiSpec` task exists. | Build gate. |
| AC-2 | `src/test/java/com/pereira_a/sky/ArchitectureTest.java:17-128`, `AGENTS.md:108` | Existing ArchUnit rules cover layers, feature boundaries, `@Entity` package, `ApiException` package, `jakarta.persistence` in `..api..`. No rule mentions `io.swagger..` and no swagger dependency exists (`build.gradle.kts:24-47`). | New rule required by `spec.md:93`; `AGENTS.md:108` names the allowed package `common.openapi`. |
| AC-3 | `src/main/java/com/pereira_a/sky/user/service/UserCredentialsService.java:13-25`, `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java:8-15`, `src/main/java/com/pereira_a/sky/user/persistence/UserEntity.java:45-49`, `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:46-49`, `src/main/resources/db/migration/V1__create_user_table.sql:11-12` | `user.service` has only `UserCredentialsService` (read-only lookup). `UserRepository` extends `JpaRepository`, so `save` exists. `UserEntity` has a public constructor `(email, username, passwordHash)` and `@Setter` on `name`, `email`, `passwordHash`; `username` has no setter. `PasswordEncoder` bean is `createDelegatingPasswordEncoder()`. Unique indexes `uk_tb_user_username` and `uk_tb_user_email` exist on `lower(...)`. No `UserService`, `CreateUserCommand`, `UserResult` or `UserException`. | Unique violations surface as `DataIntegrityViolationException` (`UserRepositoryIntegrationTest.java:51-73`). |
| AC-4 | `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:27-43`, `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:41-47,56-63,78-83,92-108`, `src/main/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriter.java:19-30`, `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:30-38,109-141,204-215` | No `UserController` and no `user.api` classes exist (`src/main/java/com/pereira_a/sky/user/api/.gitkeep`). The filter chain already requires `ROLE_ADMIN` for `POST /api/v1/users`; `401`/`403` are written as `application/problem+json` by the entry point and denied handler. `GlobalExceptionHandler` maps `ApiException` generically by status, slug, title and detail, validation errors to `400` with `errors`, unreadable body to `400`, unsupported content type to `415`. `GlobalExceptionHandlerTest` already covers malformed JSON, unknown fields, wrong types and `415` for the whole API. | AC-4 in ingest v2 lists success, validation rules, `401`/`403` and `409` only; generic cases are owned by `GlobalExceptionHandlerTest` per ADR-009. Request rules in `spec.md:36-41`, error table in `spec.md:46-53`. |
| AC-5 | `src/test/java/com/pereira_a/sky/common/security/AuthenticationIntegrationTest.java:33-71,113-136`, `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java:9-16`, `src/test/java/com/pereira_a/sky/fixtures/AdminFixtures.java:3-11`, `src/test/java/com/pereira_a/sky/fixtures/UserFixtures.java:6-53` | Existing full-context integration test uses `@SpringBootTest(RANDOM_PORT)`, `@AutoConfigureRestTestClient`, `RestTestClient`, Testcontainers PostgreSQL 18, `@TestPropertySource` admin properties, and truncates `tb_user` before each test; it already covers wrong credentials, `401` body and Basic challenge. No `CreateUserIntegrationTest` exists and no test uses concurrent requests. | Concurrency has no existing test pattern. |
| AC-6 | `docs/api/` (only `problems.md`), `build.gradle.kts:24-47`, `AGENTS.md:40,105-111` | `docs/api/openapi.yaml`, `OpenApiSpecIntegrationTest`, `OpenApiConventionsTest` and the `updateOpenApiSpec` Gradle task do not exist. springdoc is not a dependency and no springdoc artifact is in the local Gradle cache. `AGENTS.md` already documents the command `./gradlew updateOpenApiSpec` (needs Docker) and the `common.openapi` package. | `/v3/api-docs` is not matched by a specific rule today; it falls under `.anyRequest().authenticated()` (`SecurityConfiguration.java:33-34`). |
| AC-7 | same as AC-6 | No committed spec and no spec-comparison test exist. | Deliberate-break check. |
| AC-8 | `docs/api/problems.md:14-23` | Catalogue table has a header row only and no entries. Instructions for adding an entry are in `docs/api/problems.md:14-18`. | |
| AC-9 | `AGENTS.md:105-111`, `AGENTS.md:121` | The owner added the "API contract" section to `AGENTS.md` on `main` (commit `a0dc598`). `AGENTS.md` marks itself as off-limits ("only changed by the project owner"). | Already applied; the implementation only keeps the section valid and does not edit `AGENTS.md`. |
| AC-10 | `git` state; `.github/pull_request_template.md:1-28`; `AGENTS.md:130-148` | Working tree has new commits on `main`; local and remote branches `feature/T04` to `feature/T07` exist, no `feature/T08`. PR template has a "Notes for reviewers" section (`lines 26-28`). | Process/delivery check. |

## Relevant code

| Path | Role | Why it matters |
|------|------|----------------|
| `src/main/java/com/pereira_a/sky/user/persistence/UserEntity.java:15-70` | JPA user entity | Fields, constructor, setters and `toString()` shape the entity created by the service. |
| `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java:8-15` | Spring Data repository | `save` inherited from `JpaRepository`; case-insensitive findBy queries exist. |
| `src/main/java/com/pereira_a/sky/user/service/UserCredentialsService.java:13-25` | Existing user service | Example of `@Service`, constructor injection, `@Transactional`. |
| `src/main/java/com/pereira_a/sky/common/error/ApiException.java:7-28` | Base API exception | Constructor takes status, slug, title, detail and optional cause. |
| `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:32-145` | Single advice | Maps `ApiException`, validation, unreadable body, type mismatch, unexpected errors to `ProblemDetail` with `application/problem+json`. |
| `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:22-54` | Security filter chain | `POST /api/v1/users` and `GET /api/v1/users` require `ROLE_ADMIN`; health is public; everything else authenticated; `PasswordEncoder` and `UserDetailsService` beans. |
| `src/main/java/com/pereira_a/sky/common/security/SkyUserDetailsService.java:24-39` | Credentials lookup | Admin username matches ignoring case and gets `ROLE_ADMIN`; stored users get `ROLE_USER`. |
| `src/main/java/com/pereira_a/sky/common/security/CallerArgumentResolver.java:28-39` | `Caller` resolver | Resolves `Caller(username, admin)` from the authenticated principal. |
| `src/main/java/com/pereira_a/sky/common/security/Caller.java:6-15` | Caller record | `canAccess` compares username ignoring case or checks admin. |
| `src/main/resources/application.yml:17-27` | Configuration | Jackson rejects unknown properties; `sky.problems.base-uri` and admin properties are declared. |
| `docs/api/problems.md:20-23` | Problem catalogue | Empty table that AC-8 extends. |
| `src/test/java/com/pereira_a/sky/ArchitectureTest.java:17-128` | ArchUnit rules | Place for the new swagger-annotation rule. |
| `src/test/java/com/pereira_a/sky/TestCodeArchitectureTest.java:13-15` | Test-code rule | Forbids JUnit `Assertions` in tests. |

## Patterns to follow

| Pattern | Example | Applies to |
|---------|---------|------------|
| Service with constructor injection, `@Service`, `@Transactional` on method | `src/main/java/com/pereira_a/sky/user/service/UserCredentialsService.java:13-25` | AC-3 |
| Domain exception via `ApiException` subclass rendered by generic advice | `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:41-47`, test subclass `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:231-236` | AC-3, AC-4 |
| Validation error list and problem body | `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:56-63,111-120`, `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:73-94` | AC-4 |
| Generic unreadable body / unknown field / 415 problem responses | `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:78-83`, `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:109-141,204-215` | AC-4 (covered once for the whole API) |
| Generic wrong-credentials `401` and Basic challenge | `src/test/java/com/pereira_a/sky/common/security/AuthenticationIntegrationTest.java:89-136` | AC-5 |
| Admin-only route in the filter chain | `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:27-34` | AC-4, AC-5, AC-6 |
| `Caller` argument resolution | `src/main/java/com/pereira_a/sky/common/security/CallerArgumentResolver.java:28-39`, `src/main/java/com/pereira_a/sky/common/security/CallerWebMvcConfiguration.java:11-14` | AC-3, AC-4 |
| Controller slice test with security and problem writer | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:30-38` | AC-4 |
| Full-context integration test with `RestTestClient` and clean database | `src/test/java/com/pereira_a/sky/common/security/AuthenticationIntegrationTest.java:33-71` | AC-5 |
| Repository slice test against Testcontainers | `src/test/java/com/pereira_a/sky/user/persistence/UserRepositoryIntegrationTest.java:16-27` | AC-3, AC-5 |
| Fixture builders | `src/test/java/com/pereira_a/sky/fixtures/UserFixtures.java:6-53`, `src/test/java/com/pereira_a/sky/fixtures/AdminFixtures.java:3-11` | AC-3, AC-4, AC-5 |
| ArchUnit rule style | `src/test/java/com/pereira_a/sky/ArchitectureTest.java:109-117` | AC-2 |
| ProblemDetail JSON writing outside the advice | `src/main/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriter.java:19-30` | AC-4, AC-5 |
| Adding an entry to the problem catalogue | `docs/api/problems.md:14-18` | AC-8 |

## Tests

- **Framework:** JUnit 6, Mockito, AssertJ, Spring Boot test (`MockMvcTester`, `RestTestClient`), Testcontainers PostgreSQL 18, ArchUnit JUnit 6 (`AGENTS.md:48-53`, `build.gradle.kts:38-45`).
- **Location:** `src/test/java/com/pereira_a/sky/<feature>/<layer>/`, fixtures in `src/test/java/com/pereira_a/sky/fixtures/` (`AGENTS.md:49-53`).
- **Run:** `./gradlew test`; one class: `./gradlew test --tests "*ClassName"`; integration tests: `./gradlew test --tests "*IntegrationTest"`; regenerate spec: `./gradlew updateOpenApiSpec` (needs Docker) (`AGENTS.md:36-40`). Gate commands: `./gradlew spotlessApply`, `./gradlew compileJava compileTestJava`, `./gradlew test`; verify: `./gradlew spotlessCheck`, `./gradlew compileJava compileTestJava`, `./gradlew test` (`AGENTS.md:42-44`).
- **Not covered today:** no unit test for `UserService` (class absent), no slice test for an application controller (only a test controller in `GlobalExceptionHandlerTest`), no use-case integration test for creating a user, no OpenAPI spec or conventions tests, no concurrent-request test, no JaCoCo coverage configuration, no `updateOpenApiSpec` Gradle task. Generic `400`/`415` and `401` behavior is already covered in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`.

## Constraints

| ID  | Constraint | Source | Applies to |
|-----|------------|--------|------------|
| C-1 | Dependencies go one way: `api` to `service` to `persistence`; `service` and `persistence` never import `api`; a feature never uses another feature's persistence. | `AGENTS.md:95-100`, `src/test/java/com/pereira_a/sky/ArchitectureTest.java:20-67` | AC-2, AC-3, AC-4 |
| C-2 | Domain exceptions extend one base exception per feature, which extends `ApiException`, and reside in `..service..` or `common.error`; the single advice maps `ApiException` to `<base-uri>#<slug>`. | `AGENTS.md:83-84`, `src/test/java/com/pereira_a/sky/ArchitectureTest.java:112-117`, `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:41-47` | AC-3, AC-4, AC-8 |
| C-3 | Unique-constraint violations are translated in the service by constraint name (`uk_tb_user_username`, `uk_tb_user_email`); any other violation is not translated; the database decides races. | `docs/decisions/ADR-004 - Persistence and migrations.md:108-110`, `.agents/work/T08/spec.md:59-62` | AC-3, AC-5 |
| C-4 | `@Transactional` goes on public service methods only, with `readOnly = true` for reads; one service call is one transaction. | `AGENTS.md:81`, `docs/decisions/ADR-004 - Persistence and migrations.md:108` | AC-3 |
| C-5 | Passwords are hashed with `DelegatingPasswordEncoder` (`{bcrypt}`); the bean already exists. | `AGENTS.md:127`, `docs/decisions/ADR-006 - Authentication and authorization.md:90`, `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:46-49` | AC-3, AC-5 |
| C-6 | Password rules: 15 to 64 characters and at most 72 UTF-8 bytes; admin username in any case returns `409`; admin is not a row in `tb_user`. | `docs/decisions/ADR-006 - Authentication and authorization.md:91-93`, `.agents/work/T08/spec.md:38-41,51` | AC-3, AC-4, AC-5 |
| C-7 | Responses never contain password, hash or internal id; `UserResponse` has `username`, `email`, `name`; null fields are included. | `AGENTS.md:78-79`, `docs/decisions/ADR-007 - API conventions.md:108,111`, `.agents/work/T08/spec.md:43` | AC-3, AC-4, AC-5 |
| C-8 | Request and response DTOs are records; request validation uses Jakarta Bean Validation and `@Valid`; controllers validate, call one service method and map result records; no business logic in controllers; request DTOs map to service command records. | `AGENTS.md:77,80-82`, `docs/decisions/ADR-004 - Persistence and migrations.md:114-116`, `docs/decisions/ADR-007 - API conventions.md:106` | AC-4 |
| C-9 | Validation failures return `400` with one `errors` entry per invalid field; unknown fields and malformed JSON return `400` with a generic detail; non-JSON body returns `415`; all as `application/problem+json`. Generic cases are tested once for the whole API, not per endpoint. | `src/main/resources/application.yml:17-19`, `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:56-63,78-83,111-120`, `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:73-141,204-215`, `docs/decisions/ADR-009 - Test scope for endpoints.md:24` | AC-4 |
| C-10 | `POST /api/v1/users` requires `ROLE_ADMIN` in the filter chain; only health is public; everything else, including `/v3/api-docs`, requires authentication; `401` has a Basic challenge; `403` is a problem detail. | `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:27-43`, `docs/decisions/ADR-006 - Authentication and authorization.md:81-82,88-89`, `.agents/work/T08/spec.md:72`, `AGENTS.md:128` | AC-4, AC-5, AC-6 |
| C-11 | `type` is `about:blank` for plain HTTP errors and `<base-uri>#<slug>` for domain errors; `base-uri` is configured in `application.yml`. | `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:43-45,97-99`, `src/main/resources/application.yml:21-23`, `docs/decisions/ADR-007 - API conventions.md:117` | AC-4, AC-8 |
| C-12 | `docs/api/problems.md` catalogue rows carry slug, status, title and when it happens; the slug matches the anchor `#<slug>`. | `docs/api/problems.md:14-23`, `docs/decisions/ADR-007 - API conventions.md:117` | AC-8 |
| C-13 | `201 Created` with `Location: /api/v1/users/{username}` and the created resource body; error status table. | `docs/decisions/ADR-007 - API conventions.md:82-101`, `.agents/work/T08/spec.md:33-53` | AC-4, AC-5 |
| C-14 | `AGENTS.md` is off-limits to agents ("only changed by the project owner"); the owner has already added the "API contract" section (`AGENTS.md:105-111`, commit `a0dc598`), so AC-9 needs no agent edit. | `AGENTS.md:105-111,121`, `.agents/work/T08/ingest.md` (v2, Q-1, AC-9 note) | AC-9 |
| C-15 | New dependencies need a note in the PR description (template "Notes for reviewers"). | `AGENTS.md:130`, `.github/pull_request_template.md:26-28`, `.agents/work/T08/spec.md:115` | AC-1, AC-6, AC-10 |
| C-16 | Spotless palantir format and Error Prone with `-Werror`; Lombok limited to the allowed annotations; Javadoc only where it adds context. | `build.gradle.kts:49-65`, `AGENTS.md:71-73,87-89` | AC-1 |
| C-17 | Spring Boot 4 APIs only: `jakarta.*` and Jackson 3; no `javax.*`. | `AGENTS.md:69`, `src/test/java/com/pereira_a/sky/ArchitectureTest.java:86-88` | all |
| C-18 | Tests: AssertJ only (no JUnit assertions), one behavior per test, names describe the behavior, no H2, no mocked repositories in integration tests, fixture builders for data, feature tests do not repeat generic framework behavior, every controller endpoint has slice tests for success, each validation rule, each domain error and role rules; class naming `<ClassName>Test` / `<ClassName>IntegrationTest`. | `AGENTS.md:46-63`, `docs/decisions/ADR-008 - Testing strategy.md:67-110`, `src/test/java/com/pereira_a/sky/TestCodeArchitectureTest.java:13-15` | AC-3, AC-4, AC-5 |
| C-19 | Controller slice tests: `@WebMvcTest(UserController.class)` with security configuration and exception handler, service as `@MockitoBean`, `MockMvcTester`, `@WithMockUser`, assert `Location`, `Content-Type` and JSON body, and assert no response contains the password or hash. | `docs/decisions/ADR-008 - Testing strategy.md:84-89`, `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:30-38` | AC-4 |
| C-20 | Integration tests: `@SpringBootTest(webEnvironment = RANDOM_PORT)`, `RestTestClient`, Testcontainers, truncate before each test, not `@Transactional`, no `@MockitoBean`, admin credentials from test properties, same context configuration across integration tests. | `docs/decisions/ADR-008 - Testing strategy.md:99-104`, `src/test/java/com/pereira_a/sky/common/security/AuthenticationIntegrationTest.java:33-71` | AC-5 |
| C-21 | springdoc-openapi 3.x without Swagger UI; one OpenAPI configuration in `common` (package `common.openapi` per `AGENTS.md`) with title, version, description linking `docs/api/problems.md`, HTTP Basic security scheme, `ProblemDetail` and `ValidationProblem` schemas, reusable error responses for `400`, `401`, `403`, `404`, `409`, `415`, `500` as `application/problem+json`; `/v3/api-docs` authenticated. | `.agents/work/T08/spec.md:67-72`, `AGENTS.md:108` | AC-2, AC-6, AC-7 |
| C-22 | Controller API documentation: tag with description, operation `operationId`, summary, description of who may call it, every status listed with a description, every DTO field with description, example and constraints. | `.agents/work/T08/spec.md:73-77`, `AGENTS.md:107` | AC-6, AC-7 |
| C-23 | Documentation annotations (`io.swagger..`) only in `..api..` packages and `common.openapi`, enforced by a new `ArchitectureTest` rule for `io.swagger..`. | `.agents/work/T08/spec.md:78,93`, `AGENTS.md:108` | AC-2 |
| C-24 | Committed `docs/api/openapi.yaml` with stable ordering; `OpenApiSpecIntegrationTest` compares live spec to the file and its failure message says how to regenerate; `./gradlew updateOpenApiSpec` regenerates it; `OpenApiConventionsTest` checks `operationId`, tag, summary, description, documented `401`, `4xx`/`5xx` as `application/problem+json`, and body field descriptions. | `.agents/work/T08/spec.md:82-85,111-112`, `AGENTS.md:40,105-111` | AC-6, AC-7 |
| C-25 | Schema already contains unique indexes `uk_tb_user_username` and `uk_tb_user_email` on `lower(...)`; migrations on `main` are never edited. | `src/main/resources/db/migration/V1__create_user_table.sql:11-12`, `AGENTS.md:103`, `docs/decisions/ADR-004 - Persistence and migrations.md:80` | AC-3, AC-5 |
| C-26 | ADR-008 states JaCoCo fails the build below 80% line coverage, excluding configuration classes and the main class; the current build has no JaCoCo configuration (see R-1). | `docs/decisions/ADR-008 - Testing strategy.md:111`, `build.gradle.kts:3-9,49-69` | AC-1 |
| C-27 | Endpoint slice test scope is feature behavior and role rules only; ADR-009 supersedes ADR-008's per-endpoint `415` and `406` requirements and refines ADR-007's confirmation to feature error paths; generic behavior is tested once in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. | `docs/decisions/ADR-009 - Test scope for endpoints.md:18-25`, `AGENTS.md:60-62` | AC-4, AC-5 |
| C-28 | Git and PR conventions: branch `feature/T08`, Conventional Commits, draft PR with template filled. | `AGENTS.md:132-148`, `.agents/work/T08/spec.md:115` | AC-10 |

## Assumptions check

| Ingest ID | Status | Evidence |
|-----------|--------|----------|
| A-1 | unverified | The task fixes only the slugs, status and `type` (`.agents/work/T08/spec.md:46-53`); the catalogue is empty (`docs/api/problems.md:20-23`). Titles and details are not fixed before plan. |
| A-2 | unverified | `AGENTS.md:40,109` fixes the command name `./gradlew updateOpenApiSpec` (needs Docker); no such task exists in `build.gradle.kts:3-9,49-69`, no springdoc dependency is in `build.gradle.kts:24-47`, and no springdoc artifact is in the local Gradle cache; coordinates and mechanism are not present today. |
| A-3 | confirmed | `AGENTS.md:108` names `common.openapi` as the allowed package for `io.swagger..` annotations alongside `..api..`; `AGENTS.md:111` names `OpenApiConventionsTest` and `OpenApiSpecIntegrationTest`. |
| A-4 | unverified | No `docs/api/openapi.yaml` and no ordering mechanism exist today (`docs/api/` contains only `problems.md`). |
| A-5 | confirmed | `GlobalExceptionHandlerTest.java:109-141,204-215` already covers malformed JSON, unknown fields, wrong types and `415`; `AuthenticationIntegrationTest.java:89-136` already covers wrong credentials, `401` body and Basic challenge; `AGENTS.md:60-62` and `ADR-009:24` assign generic behavior to these tests. |

## Risks

| ID  | Risk | Evidence | Impact |
|-----|------|----------|--------|
| R-1 | ADR-008 requires a JaCoCo coverage report and an 80% line-coverage build floor, but the current build has no JaCoCo plugin or task. | `docs/decisions/ADR-008 - Testing strategy.md:111`, `build.gradle.kts:3-9,49-69` | medium |
| R-2 | springdoc-openapi 3.x is not a dependency and is not in the local Gradle cache; the exact coordinates and Spring Boot 4.2 compatibility must be resolved in plan/implementation, and `./gradlew updateOpenApiSpec` (needs Docker) has no Gradle task yet. | `build.gradle.kts:24-47`, `.agents/work/T08/spec.md:67`, `AGENTS.md:40,109` | medium |
| R-3 | Adding springdoc to the classpath can affect `@WebMvcTest` slices; the existing slice test imports only `SecurityConfiguration` and `ProblemDetailResponseWriter` and uses `@MockitoBean(types = CredentialsLookup.class)`. | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:30-38` | medium |
| R-4 | There is no application controller today and no endpoint slice test pattern for an application controller; `src/main/java/com/pereira_a/sky/user/api/` contains only `.gitkeep`. | `src/main/java/com/pereira_a/sky/user/api/.gitkeep`, `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:30-38` | low |
| R-5 | No test in the repository uses concurrent requests; AC-5 requires two concurrent requests to produce one `201` and one `409`. | `grep` finds no `concurrent`, `Executor` or `CompletableFuture` in `src/test`; `.agents/work/T08/spec.md:110` | medium |
| R-6 | `@WebMvcTest` contexts fail to start without `sky.security.admin.username` and password hash, because `SecurityConfiguration` enables `AdminProperties` validation; the existing slice test sets them with `@TestPropertySource`. | `src/main/java/com/pereira_a/sky/common/security/AdminProperties.java:8-19`, `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:17-20`, `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:38` | low |
| R-7 | The `type` URI in error responses includes the `problems.md` anchor derived from the slug; `GlobalExceptionHandlerTest` hardcodes the base URI, so slug spelling must match the catalogue row anchors. | `src/main/resources/application.yml:21-23`, `docs/api/problems.md:18`, `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:41` | low |
| R-8 | The repository is on `main` at commit `0290a55` and `feature/T08` does not exist yet; AC-10 requires that branch. | `git branch` output; `.agents/work/T08/spec.md:115` | low |
| R-9 | `AGENTS.md` is off-limits; `AGENTS.md:105-111` describes the spec package (`common.openapi`) and regeneration command (`./gradlew updateOpenApiSpec`), so the implementation must match those names without editing `AGENTS.md`. | `AGENTS.md:105-111,121` | low |

## Open questions

| ID   | Question | Blocking | Who can answer |
|------|----------|----------|----------------|
| RQ-1 | ADR-008 states the JaCoCo 80% line-coverage check runs in the build, but no JaCoCo configuration exists. Should the JaCoCo setup be part of T08, or is it tracked outside T08? | no | Project owner / plan reviewer |
| RQ-2 | ADR-008 says controller slice tests cover `406` for wrong media types, while AC-4 lists `201`, `400`, `401`, `403`, `409` and does not list `406`. Should the `UserController` slice tests include `406` as ADR-008 states? | resolved | Plan reviewer |
| RQ-3 | `docs/api/problems.md` lists reusable error responses including `404`, but `POST /api/v1/users` has no `404` case in the task error table. Is the reusable `404` response only part of the OpenAPI configuration for later endpoints? | no | Plan reviewer |

RQ-2 is resolved in version 2: `ADR-009 - Test scope for endpoints.md:18,24` supersedes the per-endpoint `415`/`406` rule of ADR-008; generic `406` behavior is tested once in `GlobalExceptionHandlerTest` (`GlobalExceptionHandlerTest.java:194-202`), not in `UserControllerTest`. `AGENTS.md:61-62` and ingest v2 AC-4 match ADR-009.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial research for T08, based on ingest version 2 (Q-1 and Q-2 resolved). Gate is `pass`; no blocking questions and no contradicted assumptions. |
| 2 | Re-run for the new ingestion (ingest v2 refreshed after owner commits `a0dc598` and `0290a55`). Applied: `AGENTS.md` line references and the existing "API contract" section (`AGENTS.md:105-111`), the `./gradlew updateOpenApiSpec` command (`AGENTS.md:40`), the `common.openapi` package name (`AGENTS.md:108`), and `ADR-009 - Test scope for endpoints`; updated AC-2/AC-4/AC-6/AC-9 notes, added A-5 (confirmed) and assumption status updates for A-2/A-3, updated constraints C-9/C-14/C-15/C-16/C-17/C-18/C-21/C-22/C-23/C-24/C-27/C-28, added R-9 rewrite, and marked RQ-2 resolved via ADR-009. Not applied: no changes to `AGENTS.md`, the ADRs, or `spec.md`; gate stays `pass`. |
