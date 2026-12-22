---
task_id: T06
phase: plan
version: 1
based_on_ingest_version: 2
based_on_research_version: 2
status: complete
review: approved
phases: 4
steps: 15
decisions_for_review: 0
created_at: 2026-12-21T16:09:34Z
model: google/gemini-4-neon
---

# Plan: T06 - Error handling

## Summary

This plan creates the reusable RFC 9457 error mechanism in `com.pereira_a.sky.common.error`, updates `src/main/resources/application.yml`, and creates `docs/api/problems.md`. It adds `ApiException`, `ProblemProperties`, `FieldValidationError`, `GlobalExceptionHandler`, and `ProblemDetailResponseWriter`. It proves the behavior with an `ArchitectureTest` rule, `@WebMvcTest` slice tests, and pure unit tests.

## Approach

### Configuration and catalogue

`src/main/resources/application.yml` sets `spring.mvc.problemdetails.enabled` to `true` and `spring.jackson.deserialization.fail-on-unknown-properties` to `true`. It also sets `sky.problems.base-uri` to `https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md`. `docs/api/problems.md` explains the RFC 9457 format, explains how to add a new entry, and holds an empty catalogue table.

### Extension point and architecture rule

`ApiException` is an abstract `RuntimeException` in `com.pereira_a.sky.common.error` with Lombok `@Getter`. Subclasses pass `HttpStatus status`, `String slug`, `String title`, `String detail`, and an optional `Throwable cause` to protected constructors. `ProblemProperties` is a `@Validated` `@ConfigurationProperties(prefix = "sky.problems")` record with `@NotNull URI baseUri`. `FieldValidationError` is a record with `String field` and `String message`. `ArchitectureTest` adds `apiExceptionsResideInServiceOrCommonError` so classes assignable to `ApiException` reside only in `..service..` or `com.pereira_a.sky.common.error`.

### Global exception handler

`GlobalExceptionHandler` is a `@RestControllerAdvice` subclass of `ResponseEntityExceptionHandler` annotated with `@Slf4j`, `@RequiredArgsConstructor`, and `@EnableConfigurationProperties(ProblemProperties.class)`. Because `GlobalExceptionHandler` subclasses `ResponseEntityExceptionHandler`, Spring Boot skips `ProblemDetailsExceptionHandler` via `@ConditionalOnMissingBean` (resolves R-2). `GlobalExceptionHandler` uses `org.jspecify.annotations.Nullable` on nullable overrides.

`handleExceptionInternal` normalizes every Spring MVC `ProblemDetail` response and guarantees `instance` is always set (resolves R-3). It sets `type` to `about:blank` when null and sets `instance` to `request.getRequestURI()` when null. It sets `Content-Type` to `application/problem+json`, so `406 Not Acceptable` also returns `application/problem+json`. It logs `4xx` errors at `WARN` with the path and exception simple name without stack traces or sensitive input. It logs `5xx` errors at `ERROR` with the path and stack trace.

`handleApiException` maps any `ApiException` subclass to its HTTP status, `type` equal to `<base-uri>#<slug>`, `title`, `detail`, and `instance`. `handleMethodArgumentNotValid` and `handleHandlerMethodValidationException` return `400` with `detail` equal to `"Request validation failed."` and an `errors` list of `FieldValidationError` items. `handleHttpMessageNotReadable` returns `400` with `detail` equal to `"Request body is malformed or contains invalid fields."`. `handleTypeMismatch` returns `400` with `detail` equal to `"Request parameter has an invalid value."`. `handleUnexpectedException` catches `Exception` and returns `500` with `detail` equal to `"An unexpected error occurred."`.

### Servlet response writer and tests

`ProblemDetailResponseWriter` is a `@Component` in `com.pereira_a.sky.common.error` with constructor-injected Jackson 3 `tools.jackson.databind.json.JsonMapper`. Its `write(HttpServletRequest, HttpServletResponse, ProblemDetail)` method sets default `type` and `instance` when null. It sets the HTTP status and `application/problem+json` content type, and writes UTF-8 JSON to `response.getOutputStream()`.

`GlobalExceptionHandlerTest` uses `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` (resolves R-9) without Spring Security (per RQ-1 / R-1). It uses `@Import(GlobalExceptionHandlerTest.TestErrorController.class)` with a nested `@RestController`, `MockMvcTester`, AssertJ, and two test-only `ApiException` subclasses in `com.pereira_a.sky.common.error` (resolves R-5). `ProblemDetailResponseWriterTest` runs without a Spring context, configures `JsonMapper` with `ProblemDetailJacksonMixin`, and compares `MockHttpServletResponse` output and `Content-Type` against `GlobalExceptionHandler`. Conventional Commits and the draft PR complete `AC-8` during implementation and `pear-pr`.

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12, C-13, C-14, C-15, C-16, C-17, C-18, C-19, C-20, C-21, C-22, C-23.

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| Inject `@Value("${sky.problems.base-uri}")` into `GlobalExceptionHandler` | `ProblemProperties` provides type-safe `URI` properties, `@NotNull` startup validation, and clean unit test construction. |
| Put `@EnableConfigurationProperties(ProblemProperties.class)` on a separate `@Configuration` class | `@WebMvcTest` scans `@RestControllerAdvice` automatically and ignores unrelated `@Configuration` classes. The annotation on `GlobalExceptionHandler` removes extra `@Import` annotations from future slice tests. |
| Add one concrete example `ApiException` subclass in production code | `spec.md` defines no feature exceptions in `T06`. Test-only subclasses in `GlobalExceptionHandlerTest` prove `AC-3` and `AC-5` without dead production code. |

## Decisions for review

| ID | Decision | Proposal | Reason |
|----|----------|----------|--------|
| none | | | |

## Test plan

| ID | Test | Location | Type | Proves |
|----|------|----------|------|--------|
| T-1 | `apiExceptionsResideInServiceOrCommonError` | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | architecture | AC-2 |
| T-2 | `returnsProblemDetailForApiException` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-3 | `rendersNewApiExceptionSubclassWithoutHandlerChanges` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-5 |
| T-4 | `returns400WithFieldErrorsWhenRequestBodyFailsValidation` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-5 | `returns400WithFieldErrorsWhenRequestParameterFailsValidation` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-6 | `returns400WithGenericDetailForMalformedJson` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-7 | `returns400WithGenericDetailForUnknownField` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-8 | `returns400WithGenericDetailForWrongFieldType` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-9 | `returns404ForUnknownRoute` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-10 | `returns405ForUnsupportedMethod` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-11 | `returns406ForUnsupportedAcceptHeader` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-12 | `returns415ForUnsupportedContentType` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-13 | `returns500WithGenericDetailForUnexpectedException` | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | slice | AC-3 |
| T-14 | `writesSameBodyAndContentTypeAsGlobalExceptionHandler` | `src/test/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriterTest.java` | unit | AC-4 |
| T-15 | `setsDefaultTypeAndInstanceWhenMissing` | `src/test/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriterTest.java` | unit | AC-4 |
| T-16 | `./gradlew build` full build gate | `build.gradle.kts` | build | AC-1 |
| T-17 | Verify `docs/api/problems.md` format, instructions, and empty catalogue | `docs/api/problems.md` | check | AC-6 |
| T-18 | Verify `git diff --name-only main` production file scope | `.git` | check | AC-7 |
| T-19 | Verify `feature/T06` branch, Conventional Commits, and draft PR template | `.git` | check | AC-8 |

## Phases and steps

### P-1: Prepare branch, configuration, and problem catalogue

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Run `git switch -c feature/T06` from `main`. | `.git` | AC-8, C-23, T-19 |
| S-2 | Add `spring.mvc.problemdetails.enabled`, `spring.jackson.deserialization.fail-on-unknown-properties`, and `sky.problems.base-uri` to `application.yml`. | `src/main/resources/application.yml` | AC-3, AC-7, C-4 |
| S-3 | Create `docs/api/problems.md` with the problem format explanation, entry instructions, and an empty catalogue table. | `docs/api/problems.md` (NEW) | AC-6, AC-7, C-13, T-17 |

**Verify:** Run `git branch --show-current && test -f docs/api/problems.md`.
**Expected result:** The command prints `feature/T06` and exits 0.

### P-2: Add extension point and architecture rule

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-4 | Add `apiExceptionsResideInServiceOrCommonError` to `ArchitectureTest` so `ApiException` subclasses reside in `..service..` or `com.pereira_a.sky.common.error`. | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | AC-2, C-10, T-1 |
| S-5 | Create the abstract `ApiException` class in `common.error` with `status`, `slug`, `title`, `detail`, and cause constructors. | `src/main/java/com/pereira_a/sky/common/error/ApiException.java` (NEW) | AC-2, AC-3, AC-5, C-9, C-11, C-15, C-22 |
| S-6 | Create the validated `ProblemProperties` record for `sky.problems` with `@NotNull URI baseUri` in `common.error`. | `src/main/java/com/pereira_a/sky/common/error/ProblemProperties.java` (NEW) | AC-3, AC-7, C-4, C-15 |
| S-7 | Create the `FieldValidationError` record with `field` and `message` components in `common.error`. | `src/main/java/com/pereira_a/sky/common/error/FieldValidationError.java` (NEW) | AC-3, AC-7, C-5, C-15 |

**Verify:** Run `./gradlew test --tests "*ArchitectureTest"`.
**Expected result:** All architecture tests pass, with `apiExceptionsResideInServiceOrCommonError` green.

### P-3: Add global exception handler and slice tests

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-8 | Create `GlobalExceptionHandlerTest` with a nested `@RestController`, `@WebMvcTest`, `MockMvcTester`, and tests `T-2` through `T-13`. | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` (NEW) | AC-3, AC-5, C-20, C-21, T-2..T-13 |
| S-9 | Create `GlobalExceptionHandler` as a `ResponseEntityExceptionHandler` subclass with `@EnableConfigurationProperties(ProblemProperties.class)`, `handleApiException`, `handleUnexpectedException`, and `handleExceptionInternal`. | `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java` (NEW) | AC-3, AC-5, AC-7, C-1..C-9, C-15..C-18, C-22 |
| S-10 | Add `handleMethodArgumentNotValid`, `handleHandlerMethodValidationException`, `handleHttpMessageNotReadable`, and `handleTypeMismatch` overrides to `GlobalExceptionHandler`. | `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java` (NEW) | AC-3, C-5, C-6, C-8, C-15, C-18 |

**Verify:** Run `./gradlew test --tests "*GlobalExceptionHandlerTest"`.
**Expected result:** All 12 slice tests in `GlobalExceptionHandlerTest` pass.

### P-4: Add servlet response writer, unit tests, and run full gate

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-11 | Create `ProblemDetailResponseWriterTest` with unit tests `T-14` and `T-15` to compare JSON output and content type against `GlobalExceptionHandler`. | `src/test/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriterTest.java` (NEW) | AC-4, C-20, T-14, T-15 |
| S-12 | Create `ProblemDetailResponseWriter` in `common.error` to write a `ProblemDetail` to `HttpServletResponse` as `application/problem+json` via `JsonMapper`. | `src/main/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriter.java` (NEW) | AC-4, AC-7, C-1, C-2, C-3, C-15, C-16, C-22 |
| S-13 | Run `./gradlew spotlessApply` to format all modified and new Java files. | `src/main/java/com/pereira_a/sky/common/error/ApiException.java` (NEW), `src/main/java/com/pereira_a/sky/common/error/ProblemProperties.java` (NEW), `src/main/java/com/pereira_a/sky/common/error/FieldValidationError.java` (NEW), `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java` (NEW), `src/main/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriter.java` (NEW), `src/test/java/com/pereira_a/sky/ArchitectureTest.java`, `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` (NEW), `src/test/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriterTest.java` (NEW) | AC-1, C-19, T-16 |

CAUTION: Start Docker before `S-14`. Testcontainers fails `./gradlew build` if Docker does not run.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-14 | Run `./gradlew build` to verify Spotless, Error Prone, and all tests. | `build.gradle.kts` | AC-1, C-18, C-19, T-16 |
| S-15 | Run `git diff --name-only main` to confirm production changes touch only `common.error`, `application.yml`, and `docs/api/problems.md`. | `.git` | AC-7, AC-8, C-12, T-18, T-19 |

**Verify:** Run `./gradlew spotlessCheck compileJava compileTestJava test`.
**Expected result:** Spotless check, Error Prone compilation, and all tests exit 0.

## Traceability

| AC | Steps | Tests |
|----|-------|-------|
| AC-1 | S-13, S-14 | T-16 |
| AC-2 | S-4, S-5 | T-1 |
| AC-3 | S-2, S-5, S-6, S-7, S-8, S-9, S-10 | T-2, T-4, T-5, T-6, T-7, T-8, T-9, T-10, T-11, T-12, T-13 |
| AC-4 | S-11, S-12 | T-14, T-15 |
| AC-5 | S-5, S-8, S-9 | T-3 |
| AC-6 | S-3 | T-17 |
| AC-7 | S-2, S-3, S-6, S-7, S-9, S-12, S-15 | T-18 |
| AC-8 | S-1, S-15 | T-19 |

## Do not change

| Item | Reason |
|------|--------|
| `src/main/java/com/pereira_a/sky/SkyApplication.java` | C-12: production changes stay in `common.error`, `application.yml`, and `docs/api/problems.md`. |
| `src/main/java/com/pereira_a/sky/user/persistence/UserEntity.java`, `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java`, `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectEntity.java`, `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepository.java` | C-12 and C-14: feature packages and feature exceptions are out of scope for `T06`. |
| `src/main/resources/db/migration/V1__create_user_table.sql`, `src/main/resources/db/migration/V2__create_user_external_project_table.sql` | Current migrations on `main` are off-limits per `AGENTS.md`. |
| `build.gradle.kts` | C-12 excludes build changes, and Spring Security belongs to a separate task per `RQ-1`. |
| `lombok.config`, `AGENTS.md` | Both paths are off-limits per `AGENTS.md`. |
| `docs/decisions/` | Accepted ADRs are immutable per `AGENTS.md`. |
| Current rules in `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | `T06` adds only `apiExceptionsResideInServiceOrCommonError` and leaves current rules unchanged. |

## Not planned

| Item | Reason |
|------|--------|
| Concrete feature exceptions (`UserNotFoundException`, `EmailAlreadyRegisteredException`, `ExternalProjectAlreadyExistsException`) | Out of scope per `spec.md` and `Q-1`. Feature tasks add their own exceptions. |
| Security filter chain `401` and `403` handlers | Out of scope per `spec.md`, `C-14`, and `RQ-1`. A follow-up security task adds them. |
| JaCoCo coverage plugin in `build.gradle.kts` | Out of scope for `T06` and excluded by `AC-7` (noted in research `R-7`). |
| Database exception translation in services | Out of scope per `spec.md`. Feature services handle database exceptions. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan. Approved by the user in chat on 2026-12-21. |
