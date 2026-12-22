---
task_id: T06
phase: research
version: 2
based_on_ingest_version: 2
status: complete
gate: pass
blocking_questions: 0
contradicted_assumptions: 0
created_at: 2026-12-21T16:30:00Z
model: deepseek-flash
---

# Research: T06 - Error handling

## Summary

T06 lands in the empty `common` package, `src/main/resources/application.yml` and a new `docs/api/problems.md`, with test-only support code in `src/test/java/com/pereira_a/sky/`. No error handling, `ApiException`, `ProblemDetail` advice, servlet response writer or Spring Security configuration exists today, and `docs/api/` does not exist yet. The binding constraints come from ADR-007 (RFC 9457 format, explicit `instance`, catalogue URI, sensitive-detail rules), ADR-002 (`common` package and `ArchitectureTest` enforcement), ADR-008 (unit and `@WebMvcTest` slice tests with AssertJ and `MockMvcTester`) and the T06 spec itself (configuration keys, extension point, handler mappings, file-scope limit). Per owner feedback on RQ-1, security is a separate follow-up task independent of T06, so T06 slice tests run without Spring Security and no security dependency is added.

## Project guidance

| Source | Relevant points |
|--------|-----------------|
| `AGENTS.md` (Testing strategy, `:43-58`) | Unit tests with JUnit 6, Mockito, AssertJ, named `<ClassName>Test.java` (`:46`); controller slice tests are `@WebMvcTest`, named `<ControllerName>Test.java` (`:47`); architecture tests in `ArchitectureTest.java` (`:49`); AssertJ only (`:54`); no H2 (`:55`); every new error path has a test asserting status and `ProblemDetail` body (`:58`) |
| `AGENTS.md` (Code conventions, `:62-84`) | Java 21 only (`:62`); Spring Boot 4 APIs, `jakarta.*`, Jackson 3 (`:64`); constructor injection (`:65`); domain errors are custom exceptions extending one base exception per feature (`:78`); one `@RestControllerAdvice` maps every exception to a `ProblemDetail` (`:79`); SLF4J placeholders, no `System.out` (`:81`); Error Prone warnings fail the build (`:83`) |
| `AGENTS.md` (Architecture, `:88-94`) | Only Accepted ADRs are binding (`:88`); packages by feature, `common` for cross-cutting code, `ArchitectureTest` enforces boundaries (`:90-94`) |
| `AGENTS.md` (Security, `:112`) | Never log passwords, password hashes, email addresses or `Authorization` headers |
| `AGENTS.md` (Git / Pull requests, `:120-133`) | Base branch `main` (`:120`); branch `feature/<task-id>` (`:121`); Conventional Commits (`:122`); draft PR using `.github/pull_request_template.md` with every section filled (`:129-133`) |
| `docs/decisions/ADR-007 - API conventions.md` | Decision A1 `ProblemDetail` (`:56-63`); errors section `:115-121`; confirmation `:136-142`; 401/403 need their own handlers because they come from the security filter chain (`:134`) |
| `docs/decisions/ADR-002 - Architecture and quality gates.md` | `common` holds cross-cutting code such as error handling (`:59`); `ArchitectureTest` rules run with the test task (`:63`); Spotless palantir-java-format and Error Prone `-Werror` (`:64-65`); `common` must not depend on features (`:72`) |
| `docs/decisions/ADR-008 - Testing strategy.md` | Unit tests have no Spring context, Mockito extension, AssertJ (`:67-80`); controller slice tests use `@WebMvcTest`, `MockMvcTester`, `@MockitoBean` (`:82-89`); shared `@TestConfiguration` for the PostgreSQL container (`:106-109`); `ArchitectureTest` runs with unit tests (`:110`) |
| `docs/decisions/ADR-006 - Authentication and authorization.md` | `AuthenticationEntryPoint` and `AccessDeniedHandler` write `401` and `403` as `application/problem+json` (`:89`); `401` includes `WWW-Authenticate: Basic realm="sky"` (`:77`) |
| `.agents/work/T06/spec.md` | Configuration keys (`:27-29`), `ApiException` extension point and `type` format (`:33-35`), `docs/api/problems.md` (`:36`), handler mapping table and logging rules (`:40-53`), servlet response writer (`:55-57`), architecture rule (`:59-61`), acceptance criteria (`:65-78`) |

## Acceptance criteria map

| AC   | Components and files | Behavior today | Notes |
|------|----------------------|----------------|-------|
| AC-1 | `build.gradle.kts:24-66`, `./gradlew build` | Build runs `spotlessCheck` (palantir-java-format), `compileJava`/`compileTestJava` with Error Prone `-Werror`, and `test` (JUnit Platform). Docker is needed because `DatabaseMigrationIntegrationTest`, `SkyApplicationIntegrationTest`, repository slice tests use Testcontainers. No JaCoCo config is present although ADR-008 mentions it | Gate command |
| AC-2 | `src/test/java/com/pereira_a/sky/ArchitectureTest.java:16-120` | 13 ArchUnit rules: layering (`:19-36`), feature boundaries (`:38-66`), no cycles (`:68-73`), `commonDoesNotDependOnFeatures` (`:75-83`), `noJavaxDependencies` (`:85-87`), nullability (`:89-94`), no field injection (`:96-99`), no standard streams / JUL (`:101-105`), `@Entity` in persistence (`:107-109`), `api` not using `jakarta.persistence` (`:111-119`). No rule mentions `ApiException`; `doNotIncludeTests` import option (`:16`) excludes test classes. `common` package is empty | New rule required; `common.error` currently has no classes |
| AC-3 | `src/main/java/com/pereira_a/sky/*/api/.gitkeep`, `src/main/resources/application.yml:1-13`, `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java:59-66` | No production controller, advice or `ApiException` exists. `application.yml` has no `spring.mvc.problemdetails.enabled` and no Jackson deserialization setting. Spring Boot 4.2's metadata contains both `spring.mvc.problemdetails.enabled` and `spring.jackson.deserialization.*`. The only test-only controller pattern is the nested `@RestController` in `SkyApplicationIntegrationTest.java:59-66`. No test asserts error bodies today. No Spring Security dependency is declared (`build.gradle.kts:24-44`) | `@WebMvcTest` lives in `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` in Boot 4.2.1; `ResponseEntityExceptionHandler` is `org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler` in Spring Web MVC 7.1.1. Security is covered by a follow-up task independent of T06 (RQ-1), so these slice tests run without Spring Security |
| AC-4 | `src/main/java/com/pereira_a/sky/common/.gitkeep` | No component in `common` writes a `ProblemDetail` to `HttpServletResponse`; no unit tests exist under `src/test/java/com/pereira_a/sky/common/` | Writer target is `common.error` per AC-7 |
| AC-5 | `src/main/java/com/pereira_a/sky/common/.gitkeep` | No `ApiException` base class exists, so no extensibility test exists | Test-only subclass pattern exists only for controllers (`SkyApplicationIntegrationTest.java:59-66`) |
| AC-6 | `docs/` | `docs/` contains only `decisions/` (eight ADRs) and `Sky - Java Developer Exercise.pdf`. `docs/api/` and `docs/api/problems.md` do not exist | New directory and file |
| AC-7 | `src/main/java/com/pereira_a/sky/common/.gitkeep`, `src/main/resources/application.yml`, `docs/api/problems.md` | Production sources today: `SkyApplication.java`, `user/persistence/*`, `externalproject/persistence/*`, `application.yml`, three migrations. `common` is empty, so any production class must sit under `common.error` to satisfy the scope check | Scope review criterion |
| AC-8 | `.github/pull_request_template.md`, `git branch -a` | Local branches: `main`, `feature/T01`, `feature/T04`, `feature/T05`; `feature/T06` does not exist yet. PR template has Summary, Key changes, How to verify, Related ADRs and tasks, Notes for reviewers | Process criterion |

## Relevant code

| Path | Role | Why it matters |
|------|------|----------------|
| `src/main/resources/application.yml:1-13` | Spring configuration | Holds `spring.application.name`, Flyway, JPA and virtual threads settings; the three T06 keys from `spec.md:27-29` are absent. Note `spring.threads.virtual.enabled: true` at `:11-13` |
| `src/test/java/com/pereira_a/sky/ArchitectureTest.java:16-120` | ArchUnit rules over production classes | Home of the new `ApiException` package rule; rule style uses `noClasses().that()...should().resideInAnyPackage(...)`; existing empty-layer rules carry `allowEmptyShould(true)` with `(T01)` comments (`:35-36`, `:45-46`, `:55-56`, `:65-66`, `:72-73`, `:82-83`, `:98-99`, `:118-119`) |
| `src/test/java/com/pereira_a/sky/TestCodeArchitectureTest.java:10-15` | ArchUnit rules over test classes | Forbids `org.junit.jupiter.api.Assertions` in tests |
| `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java:27-66` | Full-context integration test | Uses `@SpringBootTest(webEnvironment = RANDOM_PORT)`, `@AutoConfigureRestTestClient`, `RestTestClient`, and a nested test-only controller imported via `@Import` (`:29`, `:59-66`) |
| `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java:9-16` | Shared PostgreSQL 18 container | Needed by DB tests that run under `./gradlew build` |
| `build.gradle.kts:24-44` | Dependencies | `spring-boot-starter-webmvc` (`:25`), validation (`:26`), `spring-boot-starter-webmvc-test` (`:39`), ArchUnit junit6 (`:41`); no Spring Security dependency |
| `build.gradle.kts:46-66` | Formatting, Error Prone, Test task | palantirJavaFormat, removeUnusedImports, `-Werror`, `-XDaddTypeAnnotationsToSymbol=true`, JUnit Platform |
| `lombok.config:1-3` | Lombok allowlist | `@Data`, `@Value`, `@Builder`, `@SneakyThrows`, etc. are errors; only the AGENTS.md allowlist works |
| `.github/pull_request_template.md:1-31` | PR template | Sections required by AC-8 |
| `src/main/java/com/pereira_a/sky/SkyApplication.java:6-12` | Boot entry point | `@SpringBootApplication` at `com.pereira_a.sky`, so component scanning covers `com.pereira_a.sky.common..` |

## Patterns to follow

| Pattern | Example | Applies to |
|---------|---------|------------|
| Test-only controller in test sources | `SkyApplicationIntegrationTest.java:59-66` (nested `@RestController` imported by the test) | AC-3 slice test controller that exists only in test sources |
| ArchUnit rule on a package restriction | `ArchitectureTest.java:48-56` (`noClasses().that().resideInAPackage(...)`) and `:75-83` (`commonDoesNotDependOnFeatures`) | New `ApiException` subclass package rule (AC-2) |
| ArchUnit empty-should guard | `ArchitectureTest.java:118-119` (`allowEmptyShould(true)` with comment) | Only if the new rule can match no classes |
| Integration test wiring | `SkyApplicationIntegrationTest.java:27-38` | Test context setup patterns |
| Nested test-scoped helper classes | `SkyApplicationIntegrationTest.java:59-66` | Test-only `ApiException` subclass and controller |
| Feature test naming and AssertJ style | `src/test/java/com/pereira_a/sky/user/persistence/UserEntityTest.java:93-152` | Unit tests for the servlet response writer (AC-4) |
| Fixture builders | `src/test/java/com/pereira_a/sky/fixtures/UserFixtures.java` and `ExternalProjectFixtures.java` | Test data pattern if fixtures are needed |

## Tests

- **Framework:** JUnit Jupiter 6 (via `spring-boot-starter-test`), AssertJ, Mockito, `MockMvcTester` and `@WebMvcTest` (via `spring-boot-starter-webmvc-test`, package `org.springframework.boot.webmvc.test.autoconfigure`), ArchUnit `archunit-junit6:1.5.1`, Testcontainers PostgreSQL 18 (`TestcontainersConfiguration.java:15`).
- **Location:** `src/test/java/com/pereira_a/sky/`; unit tests in the same package as the class under test (`AGENTS.md:46`); architecture tests at `src/test/java/com/pereira_a/sky/ArchitectureTest.java`; fixtures in `src/test/java/com/pereira_a/sky/fixtures/`. `src/test/java/com/pereira_a/sky/common/` contains only `.gitkeep`; there is no `src/test/java/com/pereira_a/sky/common/error/` package.
- **Run:** `./gradlew build` (full gate, requires Docker); `./gradlew test --tests "*ArchitectureTest"`; `./gradlew test --tests "*TestCodeArchitectureTest"`; slice and unit tests for `common.error` will run under `./gradlew test`.
- **Not covered today:** no tests for error handling, `ProblemDetail` responses, `ApiException`, servlet response writing, validation error bodies, malformed JSON/unknown fields, `404`/`405`/`406`/`415`/`500` error responses; no `@WebMvcTest` exists in the repository; no Spring Security test setup exists (security is a follow-up task independent of T06, per RQ-1 answer in v2).

## Constraints

| ID  | Constraint | Source | Applies to |
|-----|------------|--------|------------|
| C-1 | Every error is a `ProblemDetail` served as `application/problem+json` with `type`, `title`, `status`, `detail` and `instance` | `docs/decisions/ADR-007 - API conventions.md:115-116`; `AGENTS.md:79`; `.agents/work/T06/spec.md:23` | AC-3, AC-4 |
| C-2 | `instance` is the request path and must be set explicitly because Spring Framework 7.1 no longer fills it in | `docs/decisions/ADR-007 - API conventions.md:118`; `.agents/work/T06/spec.md:51` | AC-3, AC-4 |
| C-3 | `type` is `about:blank` for plain HTTP errors; domain errors use `<base-uri>#<slug>` | `docs/decisions/ADR-007 - API conventions.md:117`; `.agents/work/T06/spec.md:34` | AC-3, AC-5 |
| C-4 | Configuration keys: `spring.mvc.problemdetails.enabled: true`, `spring.jackson.deserialization.fail-on-unknown-properties: true`, `sky.problems.base-uri` = `https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md` | `.agents/work/T06/spec.md:27-29`; `docs/decisions/ADR-007 - API conventions.md:110,116` | AC-3, AC-8 |
| C-5 | Validation errors add `errors: [{ "field", "message" }]` | `docs/decisions/ADR-007 - API conventions.md:119`; `.agents/work/T06/spec.md:45` | AC-3 |
| C-6 | `detail` never contains stack traces, exception class names, SQL, constraint names or sensitive input values | `docs/decisions/ADR-007 - API conventions.md:120`; `.agents/work/T06/spec.md:52` | AC-3 |
| C-7 | `500` always has a generic `detail`; `4xx` logged without stack trace; `5xx` logged at `ERROR` with stack trace | `docs/decisions/ADR-007 - API conventions.md:121`; `.agents/work/T06/spec.md:53` | AC-3 |
| C-8 | One `@RestControllerAdvice` extending `ResponseEntityExceptionHandler` handles domain and Spring MVC exceptions | `docs/decisions/ADR-007 - API conventions.md:116`; `AGENTS.md:79`; `.agents/work/T06/spec.md:40` | AC-3 |
| C-9 | `ApiException` is an abstract `RuntimeException` in `common.error`; a subclass states HTTP status, slug, title, detail; feature base exceptions extend it | `.agents/work/T06/spec.md:33-35`; `AGENTS.md:78` | AC-3, AC-5 |
| C-10 | One `ArchitectureTest` rule: subclasses of `ApiException` reside in `..service..` packages or `common.error` | `.agents/work/T06/spec.md:61` | AC-2 |
| C-11 | `common` must not depend on `user` or `externalproject` feature packages | `ArchitectureTest.java:75-83`; `docs/decisions/ADR-002 - Architecture and quality gates.md:59,72` | new `common.error` classes |
| C-12 | Production code changes only in `common.error`, `application.yml` and `docs/api/problems.md` | `.agents/work/T06/spec.md:77` | AC-7 |
| C-13 | `docs/api/problems.md` explains the format and lists entries with slug, status, title and when it happens; empty list in this task | `.agents/work/T06/spec.md:36,76` | AC-6 |
| C-14 | `401` and `403` filter-chain handlers and feature exceptions are out of scope | `.agents/work/T06/spec.md:82-83`, `docs/decisions/ADR-006 - Authentication and authorization.md:89` | scope |
| C-15 | Java 21 only; Spring Boot 4 APIs, Jackson 3, `jakarta.*`; no `javax.*` | `AGENTS.md:62,64`; `ArchitectureTest.java:85-87` | all code and tests |
| C-16 | No field injection; constructor injection only | `AGENTS.md:65`; `ArchitectureTest.java:96-99` | new classes |
| C-17 | Log with SLF4J placeholders, no string concatenation, no `System.out`; never log passwords, hashes, emails or `Authorization` headers | `AGENTS.md:81,112`; `ArchitectureTest.java:101-105` | logging in the advice and writer |
| C-18 | Error Prone warnings fail the build; any suppression needs an explaining comment | `AGENTS.md:83`; `build.gradle.kts:58-62` | new code |
| C-19 | Spotless palantir-java-format runs as part of the build; `./gradlew spotlessApply` fixes formatting | `build.gradle.kts:46-56`; `AGENTS.md` (Commands) | AC-1 |
| C-20 | Tests: AssertJ only, no JUnit assertions; unit tests without Spring context; controller slice tests with `@WebMvcTest` and `MockMvcTester`; no H2 | `AGENTS.md:46-58`; `docs/decisions/ADR-008 - Testing strategy.md:61,67-89`; `TestCodeArchitectureTest.java:13-15` | AC-3, AC-4, AC-5 |
| C-21 | Every new error path has a test asserting status and `ProblemDetail` body | `AGENTS.md:58`; `docs/decisions/ADR-007 - API conventions.md:138-142` | AC-3 |
| C-22 | Lombok annotations limited to the `lombok.config` allowlist; no `@Data`, `@Value`, `@Builder`, `@SneakyThrows`, etc. | `lombok.config:1-3`; `AGENTS.md:66-67` | new classes |
| C-23 | Branch `feature/T06`, Conventional Commits `<type>(<scope>): <summary>`, draft PR using the template with every section filled; new dependencies noted in PR description | `AGENTS.md:120-133`; `.github/pull_request_template.md`; `.agents/work/T06/spec.md:78` | AC-8 |

## Assumptions check

| Ingest ID | Status | Evidence |
|-----------|--------|----------|
| A-1 | confirmed | ADR-007, ADR-002 and ADR-008 exist in `docs/decisions/` with full Context, Decision Outcome and Confirmation sections (`ADR-007:56-142`, `ADR-002:53-75`, `ADR-008:52-110`); the repo copies carry no explicit status field, consistent with the ingest note |

## Risks

| ID  | Risk | Evidence | Impact |
|-----|------|----------|--------|
| R-1 | `AGENTS.md:47` requires controller slice tests with Spring Security enabled, but no Spring Security dependency exists in `build.gradle.kts:24-44` and no security config exists in main code. Owner feedback on RQ-1 (v2) states security is a follow-up task independent of T06, so T06 AC-3 slice tests run without a real security filter chain and no security dependency is added. Residual risk: the slice tests deviate from `AGENTS.md:47` until that follow-up task adds security | `build.gradle.kts:24-44`, `AGENTS.md:47`, `.agents/work/T06/spec.md:77`; RQ-1 answer in v2 | low |
| R-2 | Enabling `spring.mvc.problemdetails.enabled: true` and a custom `@RestControllerAdvice extending ResponseEntityExceptionHandler` both provide Problem Details rendering; the handler resolution/priority and which one sets `instance` are not covered by existing code | `docs/decisions/ADR-007 - API conventions.md:116,118`; `application.yml:1-13` | medium |
| R-3 | Spring MVC 7.1 does not fill `instance`; any error path not mapped by the advice (including controller-level responses, filter responses or Framework exceptions) risks missing `instance` and failing AC-3's "every error response" clause | `docs/decisions/ADR-007 - API conventions.md:118`, `.agents/work/T06/spec.md:51,73` | medium |
| R-4 | AC-7 restricts production changes to `common.error`, `application.yml` and `docs/api/problems.md`; a `@ConfigurationProperties` class for `sky.problems.base-uri` must reside in `common.error`, because `common` root or other packages are outside the allowed file scope | `.agents/work/T06/spec.md:29,77` | low |
| R-5 | `ArchitectureTest.java:16` excludes test classes (`DoNotIncludeTests`), so test-only `ApiException` subclasses used for AC-5 are not checked by the new package rule; the rule's behavior on test classes would need confirmation | `ArchitectureTest.java:16,111-120` | low |
| R-6 | `./gradlew build` runs Testcontainers-based tests and requires Docker; a build without Docker fails for reasons unrelated to T06 | `build.gradle.kts:37-40,64-66`; `TestcontainersConfiguration.java:9-16` | low |
| R-7 | ADR-008 mentions a JaCoCo 80% line-coverage floor (`ADR-008:111`), but `build.gradle.kts` has no JaCoCo plugin configured; `./gradlew build` does not enforce coverage today | `docs/decisions/ADR-008 - Testing strategy.md:111`; `build.gradle.kts:1-66` | low |
| R-8 | The `sky.problems.base-uri` points at the `main` branch, so the `#slug` anchors will not resolve until `docs/api/problems.md` is merged to `main` | `.agents/work/T06/spec.md:29` | low |
| R-9 | No `@WebMvcTest` exists in the repository; boot 4.2.1 places `@WebMvcTest` in `org.springframework.boot.webmvc.test.autoconfigure`, unlike older Boot versions, so imports must use the Boot 4 package | `spring-boot-webmvc-test-4.2.1.jar` (`org/springframework/boot/webmvc/test/autoconfigure/WebMvcTest.class`); `build.gradle.kts:39` | low |

## Open questions

| ID   | Question | Blocking | Who can answer |
|------|----------|----------|----------------|
| RQ-1 | `AGENTS.md:47` says controller slice tests run with Spring Security enabled, but T06 has no Spring Security dependency and AC-7 limits production changes to `common.error`, `application.yml` and `docs/api/problems.md`. Should T06's controller slice tests run without Spring Security (with security covered by a later task), or is adding Spring Security permitted here? | resolved | Project owner |

RQ-1 is resolved in version 2: the project owner answered that security is covered by a follow-up task, independent of T06. T06 slice tests run without Spring Security and no security dependency is added.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial research |
| 2 | Applied owner feedback on RQ-1: security is covered by a follow-up task independent of T06. Updated Summary, AC-3 notes, Tests (not covered), R-1 and RQ-1 status. Not applied: no code, config, ADR, `AGENTS.md` or task source was edited; `AGENTS.md:47` still states slice tests run with Spring Security enabled. |
