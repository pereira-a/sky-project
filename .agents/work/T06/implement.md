---
task_id: T06
phase: implement
version: 1
based_on_plan_version: 1
status: complete
gate: pass
branch: feature/T06
base_commit: 62ec682
steps_total: 15
steps_done: 15
deviations: 0
created_at: 2026-12-21T16:40:00Z
model: deepseek-flash
---

# Implement: T06 - Error handling

## Summary

Implemented the RFC 9457 error handling mechanism in `com.pereira_a.sky.common.error`:
`ApiException`, `ProblemProperties`, `FieldValidationError`, `GlobalExceptionHandler` and
`ProblemDetailResponseWriter`, plus `application.yml` configuration, `docs/api/problems.md`
and the `ArchitectureTest` rule. All 15 steps are done, the full `./gradlew build` gate
passed (exit 0), and there are no deviations.

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-1 | done | `.git` | `git switch -c feature/T06` from `main` (`62ec682`) |
| S-2 | done | `src/main/resources/application.yml` | Added `spring.mvc.problemdetails.enabled`, `spring.jackson.deserialization.fail-on-unknown-properties`, `sky.problems.base-uri` |
| S-3 | done | `docs/api/problems.md` (new) | Format explanation, entry instructions, empty catalogue table |
| S-4 | done | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | Added `apiExceptionsResideInServiceOrCommonError` |
| S-5 | done | `src/main/java/com/pereira_a/sky/common/error/ApiException.java` (new) | Abstract `RuntimeException`, `@Getter`, two protected constructors |
| S-6 | done | `src/main/java/com/pereira_a/sky/common/error/ProblemProperties.java` (new) | `@Validated` record, `@NotNull URI baseUri` |
| S-7 | done | `src/main/java/com/pereira_a/sky/common/error/FieldValidationError.java` (new) | Record `(field, message)` |
| S-8 | done | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` (new) | Nested test controller, `@WebMvcTest` (no security), `MockMvcTester`, T-2..T-13 |
| S-9 | done | `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java` (new) | `ResponseEntityExceptionHandler` subclass, `@EnableConfigurationProperties`, `handleApiException`, `handleUnexpectedException`, `handleExceptionInternal` |
| S-10 | done | `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java` | Added `handleMethodArgumentNotValid`, `handleHandlerMethodValidationException`, `handleHttpMessageNotReadable`, `handleTypeMismatch` |
| S-11 | done | `src/test/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriterTest.java` (new) | Unit tests T-14 and T-15 without Spring context |
| S-12 | done | `src/main/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriter.java` (new) | Writes `ProblemDetail` as `application/problem+json` via Jackson 3 `JsonMapper` |
| S-13 | done | all new/modified Java files | `./gradlew spotlessApply` reformatted `GlobalExceptionHandler.java` and `GlobalExceptionHandlerTest.java` |
| S-14 | done | `build.gradle.kts` (command only, no file change) | `./gradlew build` exit 0 (Spotless, Error Prone, all tests incl. Testcontainers) |
| S-15 | done | `.git` | `git diff --name-only main` shows only planned files |

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-1 `apiExceptionsResideInServiceOrCommonError` | `./gradlew test --tests "*ArchitectureTest"` failed `compileTestJava`: `cannot find symbol class ApiException` | P-2 verify |
| T-2 `returnsProblemDetailForApiException` | `AssertionError` (no advice, status 500 instead of 409) | P-3 verify |
| T-3 `rendersNewApiExceptionSubclassWithoutHandlerChanges` | `AssertionError` (no advice, status 500 instead of 410) | P-3 verify |
| T-4 `returns400WithFieldErrorsWhenRequestBodyFailsValidation` | `AssertionFailedError` (detail/errors missing) | P-3 verify |
| T-5 `returns400WithFieldErrorsWhenRequestParameterFailsValidation` | `AssertionFailedError` (detail/errors missing) | P-3 verify |
| T-6 `returns400WithGenericDetailForMalformedJson` | `AssertionFailedError` (default Spring detail) | P-3 verify |
| T-7 `returns400WithGenericDetailForUnknownField` | `AssertionFailedError` (default Spring detail) | P-3 verify |
| T-8 `returns400WithGenericDetailForWrongFieldType` | `AssertionFailedError` (body wrong type returned 200; param mismatch default detail) | P-3 verify |
| T-9 `returns404ForUnknownRoute` | `AssertionError` (status 404 but no `application/problem+json`, no instance) | P-3 verify |
| T-10 `returns405ForUnsupportedMethod` | `AssertionError` (content type and instance missing) | P-3 verify |
| T-11 `returns406ForUnsupportedAcceptHeader` | `AssertionError` (content type and instance missing) | P-3 verify |
| T-12 `returns415ForUnsupportedContentType` | `AssertionError` (content type and instance missing) | P-3 verify |
| T-13 `returns500WithGenericDetailForUnexpectedException` | `AssertionError` (generic detail and instance missing) | P-3 verify |
| T-14 `writesSameBodyAndContentTypeAsGlobalExceptionHandler` | `./gradlew test --tests "*ProblemDetailResponseWriterTest"` failed `compileTestJava`: `cannot find symbol class ProblemDetailResponseWriter` | P-4 verify |
| T-15 `setsDefaultTypeAndInstanceWhenMissing` | same compile failure (`ProblemDetailResponseWriter` missing) | P-4 verify |

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `git branch --show-current && test -f docs/api/problems.md` | pass (`feature/T06`, exit 0) | 1 | `0fc75d6` |
| P-2 | `./gradlew test --tests "*ArchitectureTest"` | pass | 1 | `7e83708` |
| P-3 | `./gradlew test --tests "*GlobalExceptionHandlerTest"` | pass (12 tests) | 2 | `3f4ca16` |
| P-4 | `./gradlew spotlessCheck compileJava compileTestJava test` | pass (exit 0) | 1 | `093f1c0` |

## Gate

| Check | Command | Exit code | Result |
|-------|---------|-----------|--------|
| Baseline | `./gradlew test` | 0 | build successful before any change |
| Format | `./gradlew spotlessApply` | 0 | reformatted 2 files |
| Build | `./gradlew build` | 0 | Spotless check, Error Prone `-Werror`, all tests green |
| Format | `./gradlew spotlessCheck` | 0 | no changes needed |
| Lint | `./gradlew compileJava compileTestJava` | 0 | no Error Prone warnings |
| Tests | `./gradlew test` | 0 | all tests pass |

## Changed files vs plan

| File | In plan |
|------|---------|
| `src/main/resources/application.yml` | yes (S-2) |
| `docs/api/problems.md` | yes (S-3, NEW) |
| `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | yes (S-4) |
| `src/main/java/com/pereira_a/sky/common/error/ApiException.java` | yes (S-5, NEW) |
| `src/main/java/com/pereira_a/sky/common/error/ProblemProperties.java` | yes (S-6, NEW) |
| `src/main/java/com/pereira_a/sky/common/error/FieldValidationError.java` | yes (S-7, NEW) |
| `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | yes (S-8, NEW) |
| `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java` | yes (S-9, S-10, NEW) |
| `src/test/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriterTest.java` | yes (S-11, NEW) |
| `src/main/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriter.java` | yes (S-12, NEW) |

No "Do not change" item was modified.

## Deviations

| ID | Step | What happened | Needed |
|----|------|---------------|--------|

None.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation |
