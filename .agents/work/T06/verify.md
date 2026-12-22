---
task_id: T06
phase: verify
version: 1
based_on_plan_version: 1
based_on_implement_version: 1
status: complete
verdict: GO
skipped_by:
skip_reason:
blockers: 0
notes: 4
verified_commit: 093f1c0
created_at: 2026-12-21T16:27:25Z
model: claude-opus-5-5
---

# Verify: T06 - Error handling

## Summary

GO. The gate re-runs clean (format check, Error Prone, 60 tests, and `./gradlew build`), every acceptance criterion within this phase has a passing test or a direct check, and the diff touches only the planned files inside the AC-7 scope. Four notes remain, none of which blocks: the draft PR part of AC-8 belongs to `pear-pr`, slice tests run without Spring Security by owner decision, the AC-4 test covers only a body without extension properties, and the catalogue anchor wording in `docs/api/problems.md` does not match how GitHub generates anchors.

## Gate (re-run)

JDK: `openjdk 21.0.13.1`.

| Check | Command | Exit code | Result | Matches implement.md |
|-------|---------|-----------|--------|----------------------|
| Format | `./gradlew spotlessCheck` | 0 | no issues | yes |
| Lint | `./gradlew compileJava compileTestJava` | 0 | no Error Prone warnings (`-Werror`) | yes |
| Tests | `./gradlew test --rerun-tasks` | 0 | 60 tests, 0 failures, 0 errors, 0 skipped (`GlobalExceptionHandlerTest` 12, `ProblemDetailResponseWriterTest` 2, `ArchitectureTest` 14) | yes |
| Build (AC-1) | `./gradlew build` | 0 | BUILD SUCCESSFUL | yes |

## Acceptance criteria

| AC   | Verdict | Test | Code | Notes |
|------|---------|------|------|-------|
| AC-1 | met | `./gradlew build` exit 0 (re-run above) | `build.gradle.kts` unchanged | |
| AC-2 | met | `ArchitectureTest.apiExceptionsResideInServiceOrCommonError` (passes) | `src/test/java/com/pereira_a/sky/ArchitectureTest.java:112-117` | `ApiException` itself matches the rule, so the rule is never empty. Existing rules unchanged (diff is additive only). |
| AC-3 | met | `GlobalExceptionHandlerTest` (12 tests pass): `returnsProblemDetailForApiException` (`:37-46`), `returns400WithFieldErrorsWhenRequestBodyFailsValidation` (`:61-81`, 2 invalid fields → 2 entries), `returns400WithFieldErrorsWhenRequestParameterFailsValidation` (`:84-94`), `returns400WithGenericDetailForMalformedJson` (`:97-111`), `...UnknownField` (`:114-128`), `...WrongFieldType` (`:131-157`, body and parameter), `returns404ForUnknownRoute` (`:160-168`), `returns405...` (`:171-179`), `returns406...` (`:182-189`), `returns415...` (`:192-202`), `returns500WithGenericDetailForUnexpectedException` (`:205-214`, asserts no `IllegalStateException` and no message text) | `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:41-120` | Every test asserts `application/problem+json` and `instance` equal to the request path. Test controller lives only in test sources (`GlobalExceptionHandlerTest.java:232-267`). |
| AC-4 | met | `ProblemDetailResponseWriterTest.writesSameBodyAndContentTypeAsGlobalExceptionHandler` (`:28-51`), `setsDefaultTypeAndInstanceWhenMissing` (`:54-73`) (pass) | `src/main/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriter.java:19-30` | Test compares status, content type and serialized body against `GlobalExceptionHandler.handleApiException`. Test mapper adds `ProblemDetailJacksonMixin`, same as the Boot `JsonMapper` bean (`spring-boot-jackson-4.2.1` `JacksonAutoConfiguration.java:211-215`). See V-3. |
| AC-5 | met | `GlobalExceptionHandlerTest.rendersNewApiExceptionSubclassWithoutHandlerChanges` (`:49-58`) (passes) | `GlobalExceptionHandler.java:41-47` handles `ApiException` generically; `OtherTestApiException` (`GlobalExceptionHandlerTest.java:225-230`) is test-only | |
| AC-6 | met | check: file read | `docs/api/problems.md:1-23` | Explains format (`:3-12`), how to add an entry (`:14-18`), empty catalogue (`:20-23`). See V-4. |
| AC-7 | met | check: `git diff --name-only 62ec682..HEAD` | production changes: `common/error/*.java` (5 new), `src/main/resources/application.yml`, `docs/api/problems.md` | Other changes are test sources only. |
| AC-8 | met (for this phase) | check: `git branch --show-current` → `feature/T06`; `git log --format=%s 62ec682..HEAD` | 4 commits `feat(error): ...`, all ≤ 72 chars | Draft PR is done in `pear-pr` per plan S-15/T-19. See V-1. |

## Plan adherence

- **Steps:** all 15 done. Every planned file exists with the planned content: `ApiException` (S-5), `ProblemProperties` (S-6), `FieldValidationError` (S-7), `GlobalExceptionHandlerTest` T-2..T-13 (S-8), `GlobalExceptionHandler` with all listed handlers (S-9, S-10), `ProblemDetailResponseWriterTest` T-14/T-15 (S-11), `ProblemDetailResponseWriter` (S-12), `ArchitectureTest` rule (S-4), `application.yml` keys (S-2), `docs/api/problems.md` (S-3).
- **Unplanned files:** none. `git diff --stat 62ec682..HEAD` lists exactly the 10 files in the plan.
- **Do not change items:** untouched. `git diff --name-only 62ec682..HEAD -- src/main/resources/db lombok.config AGENTS.md build.gradle.kts docs/decisions gradle .github` is empty; `SkyApplication.java` and feature persistence classes are not in the diff; existing `ArchitectureTest` rules unchanged.
- **Off-limits paths:** untouched (same command).

## Constraints

| ID  | Verdict | Evidence |
|-----|---------|----------|
| C-1 | honored | `GlobalExceptionHandler.java:95-108` always returns a `ProblemDetail` with `application/problem+json`; asserted in all 12 slice tests |
| C-2 | honored | `GlobalExceptionHandler.java:100-103`, `ProblemDetailResponseWriter.java:24-26`; `instance` asserted in every slice test |
| C-3 | honored | `GlobalExceptionHandler.java:44` (`<base-uri>#<slug>`), `:97-99` (`about:blank`); tests `:41`, `:108`, `:164` |
| C-4 | honored | `src/main/resources/application.yml:14-23` has the three keys with the exact URI |
| C-5 | honored | `GlobalExceptionHandler.java:57-76,111-120`; `FieldValidationError.java:3`; tests `:70-80`, `:91-93` |
| C-6 | honored | Generic details at `GlobalExceptionHandler.java:34-37`; tests assert no `Exception`, no input value (`:127`, `:156`, `:213`) |
| C-7 | honored | `GlobalExceptionHandler.java:122-137`: 5xx `log.error` with throwable, 4xx `log.warn` without throwable; 500 detail generic (`:52`) |
| C-8 | honored | Single `@RestControllerAdvice` extending `ResponseEntityExceptionHandler` (`GlobalExceptionHandler.java:30-32`) |
| C-9 | honored | `ApiException.java:7-28`: abstract `RuntimeException` in `common.error` with status, slug, title, detail |
| C-10 | honored | `ArchitectureTest.java:112-117` |
| C-11 | honored | `common.error` imports no `user`/`externalproject` types; `commonDoesNotDependOnFeatures` passes |
| C-12 | honored | See AC-7 |
| C-13 | honored | `docs/api/problems.md:14-23` |
| C-14 | honored | No 401/403 handlers, no feature exceptions, no security config in the diff |
| C-15 | honored | Only `jakarta.*` and `tools.jackson.*` imports; `noJavaxDependencies` passes |
| C-16 | honored | `@RequiredArgsConstructor` with `final` fields (`GlobalExceptionHandler.java:29,39`, `ProblemDetailResponseWriter.java:14,17`) |
| C-17 | honored | Placeholder logging (`GlobalExceptionHandler.java:124-135`); only path, status and exception simple name logged; no `System.out` |
| C-18 | honored | Lint exit 0; no `@SuppressWarnings` in the diff |
| C-19 | honored | `spotlessCheck` exit 0 |
| C-20 | honored | AssertJ only; `@WebMvcTest` + `MockMvcTester` (`GlobalExceptionHandlerTest.java:24-34`); writer test has no Spring context; `TestCodeArchitectureTest` passes |
| C-21 | honored | Each error path (ApiException, validation body/param, unreadable, unknown field, type mismatch, 404/405/406/415/500) has a test asserting status and body |
| C-22 | honored | Only `@Getter`, `@RequiredArgsConstructor`, `@Slf4j` used; compile passes with `lombok.config` |
| C-23 | honored | Branch `feature/T06`; Conventional Commits; PR pending in `pear-pr` (V-1) |

## Weakened checks

None found. The diff adds lines only (608 insertions, 0 deletions). No removed assertions, no `@Disabled`, no `@SuppressWarnings`, no `allowEmptyShould`, no build or CI changes.

## Conventions

None found. Test names and locations follow `AGENTS.md` (`<ClassName>Test.java` in the same package). Search of added lines for `TODO`, `FIXME`, `System.out`, `printStackTrace` and commented-out code returned nothing. Commit subjects are Conventional Commits and 55-65 characters.

## Findings

| ID  | Severity | Finding | Evidence | Returns to |
|-----|----------|---------|----------|------------|
| V-1 | note | AC-8 draft PR part is not done yet. The plan assigns it to `pear-pr`. | `plan.md` S-15 / T-19; `git branch --show-current` = `feature/T06` | pear-pr |
| V-2 | note | Slice tests run without Spring Security, and the test-only endpoints have no 401/403 tests. This differs from `AGENTS.md:47` but follows the owner answer to RQ-1. A later security task should add security to these slice tests. | `GlobalExceptionHandlerTest.java:24`; `research.md` RQ-1, R-1 | none (follow-up task) |
| V-3 | note | The AC-4 test checks a body with no extension properties. It does not prove the writer renders `errors` flat at the top level, as the advice does. The production `JsonMapper` has the mixin, so behavior should match. | `ProblemDetailResponseWriterTest.java:28-51`; `JacksonAutoConfiguration.java:211-215` | pear-implement (optional) |
| V-4 | note | `docs/api/problems.md` says the slug matches the anchor `#<slug>` of the section, but GitHub creates anchors only from headings, not table rows. `type` URIs will not jump to an entry unless each entry gets a heading or an explicit anchor. | `docs/api/problems.md:17-18,22-23` | pear-implement (optional) |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial verification |
