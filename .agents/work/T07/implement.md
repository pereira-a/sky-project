---
task_id: T07
phase: implement
version: 2
based_on_plan_version: 2
status: complete
gate: pass
branch: feature/T07
base_commit: 6084606
steps_total: 35
steps_done: 35
deviations: 1
created_at: 2026-12-21T18:30:00Z
model: deepseek-v4-flash
---

# Implement: T07 - Basic auth

## Summary

Implemented stateless HTTP Basic authentication and role checks in
`common.security`, the `UserCredentialsService` lookup in `user.service`, the
security and actuator dependencies, the validated admin settings, and the
local `mise.toml` environment. The full gate passes (99 tests, 0 failures).
One deviation is recorded for the wording in the startup failure report
(DV-1: Spring prints the camelCase property path `sky.security.admin.passwordHash`).

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-1 | done | none | Branch `feature/T07` from `main` (`6084606`). |
| S-2 | done | `src/test/java/com/pereira_a/sky/common/security/CallerTest.java` (new) | T-1 to T-3. Red: compile failed, `cannot find symbol` `Caller`. |
| S-3 | done | `src/main/java/com/pereira_a/sky/common/security/Caller.java` (new) | Record as in plan. |
| S-4 | done | `src/test/java/com/pereira_a/sky/common/security/AdminPropertiesTest.java` (new) | T-4 to T-8, `Validation.buildDefaultValidatorFactory()`. Red: compile failed, `cannot find symbol` `AdminProperties`. |
| S-5 | done | `src/main/java/com/pereira_a/sky/common/security/AdminProperties.java` (new) | Record as in plan. |
| S-6 | done | `src/test/java/com/pereira_a/sky/common/security/CredentialsLookupTest.java` (new) | T-9. Red: compile failed, `cannot find symbol` `CredentialsLookup`. |
| S-7 | done | `src/main/java/com/pereira_a/sky/common/security/CredentialsLookup.java` (new) | Interface and nested record as in plan. |
| S-8 | done | `src/test/java/com/pereira_a/sky/user/service/UserCredentialsServiceTest.java` (new) | T-10 and T-11, `MockitoExtension` for `UserRepository`. Red: compile failed, `cannot find symbol` `UserCredentialsService` (lines 23, 27). |
| S-9 | done | `src/main/java/com/pereira_a/sky/user/service/UserCredentialsService.java` (new) | Implemented as in P-2 details. |
| S-10 | done | `build.gradle.kts` | Added security, actuator and security-test starters. |
| S-11 | done | none | `./gradlew compileJava` exited 0 and downloaded the starters. |
| S-12 | done | none | `jshell` hash of `test-admin-password`: `{bcrypt}$2a$10$w.0Rm3Fqx1u5vJGMi3y58uxEmr4Vkn9ZsOjtL85311J2zePwTIkRC`. |
| S-13 | done | `src/test/java/com/pereira_a/sky/fixtures/AdminFixtures.java` (new) | Constants as in plan; `public final` with private constructor. |
| S-14 | done | `src/test/java/com/pereira_a/sky/common/security/AuthenticationIntegrationTest.java` (new) | Class setup as in P-3 details. |
| S-15 | done | `src/test/java/com/pereira_a/sky/common/security/AuthenticationIntegrationTest.java` | T-21 to T-30 per the assertions table. `responses_doNotSetCookies` uses `containsHeader(HttpHeaders.SET_COOKIE)` because Spring 7 `HttpHeaders` no longer implements `Map` (no AssertJ `doesNotContainKey`). |
| S-16 | done | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` | Added `@TestPropertySource` with the two `AdminFixtures` properties. |
| S-17 | done | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` | Added `@TestPropertySource` with the two `AdminFixtures` properties. |
| S-18 | done | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` | `handlesRequestOnVirtualThread` sends Basic credentials `AdminFixtures.USERNAME` / `AdminFixtures.PASSWORD`. |
| S-19 | done | `src/test/java/com/pereira_a/sky/common/security/SkyUserDetailsServiceTest.java` (new) | T-12 to T-15, `CredentialsLookup` mocked. Red: compile failed, `cannot find symbol` `SkyUserDetailsService` (lines 26, 31). |
| S-20 | done | `src/main/java/com/pereira_a/sky/common/security/SkyUserDetailsService.java` (new) | Implemented as in P-4 details, no stereotype annotation. |
| S-21 | done | `src/test/java/com/pereira_a/sky/common/security/CallerArgumentResolverTest.java` (new) | T-16 to T-20. Red: compile failed, `cannot find symbol` `CallerArgumentResolver` (lines 25, 29). |
| S-22 | done | `src/main/java/com/pereira_a/sky/common/security/CallerArgumentResolver.java` (new) | Implemented as in P-4 details, `org.jspecify.annotations.Nullable`. |
| S-23 | done | `src/main/java/com/pereira_a/sky/common/security/CallerWebMvcConfiguration.java` (new) | Registers the resolver. |
| S-24 | done | `src/main/java/com/pereira_a/sky/common/security/ProblemAuthenticationEntryPoint.java` (new) | Writes `about:blank` 401 with `WWW-Authenticate: Basic realm="sky"`. |
| S-25 | done | `src/main/java/com/pereira_a/sky/common/security/ProblemAccessDeniedHandler.java` (new) | Writes `about:blank` 403. |
| S-26 | done | `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` (new) | Filter chain, password encoder and `UserDetailsService` bean as in plan. |
| S-27 | done | `src/main/resources/application.yml` | Added `sky.security.admin` with empty-default placeholders. |
| S-28 | done | `src/main/resources/application.yml` | Added `management` with health only and `show-details: never`. |
| S-29 | done | `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | Added security configuration import, `@MockitoBean(types = CredentialsLookup.class)`, `@WithMockUser` and `@TestPropertySource`. |
| S-30 | done | none | Removed in plan v2 (owner feedback on DR-3). No change to `ArchitectureTest`. |
| S-36 | done | none | `./gradlew test --tests "*ArchitectureTest"` exited 0; all existing rules pass. |
| S-31 | done | none | `jshell` hash of `sky`: `{bcrypt}$2a$10$5p331S44Sg53lei80rFa.O7EsBmPhZq3as7zL8lwI7imq8xjQQ82e`. |
| S-32 | done | `mise.toml` | Added `[env]` with `SKY_ADMIN_USERNAME` and the S-31 hash. |
| S-33 | done | none | `mise env` exports the S-31 hash. `mise trust mise.toml` was needed once so mise reads the project config. |
| S-34 | done | none | T-35 startup checks recorded below; see DV-1 for the property name form. |
| S-35 | done | none | T-36 scope check recorded below, matches the plan list. |

<Status: pending | done | deviation>

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-1 to T-3 `CallerTest` | `compileTestJava` failed: `cannot find symbol` at `CallerTest.java:11,18,25` | P-1 verify |
| T-4 to T-8 `AdminPropertiesTest` | `compileTestJava` failed: `cannot find symbol` at `AdminPropertiesTest.java:23,25,34,36,46,48,57,59,67` | P-1 verify (after fixing the violation path assertion for the duplicate `passwordHash` violation; within phase attempt 1) |
| T-9 `CredentialsLookupTest` | `compileTestJava` failed: `cannot find symbol` `CredentialsLookup` | P-1 verify |
| T-10, T-11 `UserCredentialsServiceTest` | `compileTestJava` failed: `cannot find symbol` at `UserCredentialsServiceTest.java:23,27` | P-2 verify |
| T-12 to T-15 `SkyUserDetailsServiceTest` | `compileTestJava` failed: `cannot find symbol` at `SkyUserDetailsServiceTest.java:26,31` | P-4 verify (unit run after S-20) |
| T-16 to T-20 `CallerArgumentResolverTest` | `compileTestJava` failed: `cannot find symbol` at `CallerArgumentResolverTest.java:25,29` | P-4 verify (unit run after S-22) |
| T-21 to T-30 `AuthenticationIntegrationTest` | Run at start of P-4 before the security configuration: `14 tests completed, 14 failed` | P-4 verify |
| T-31, T-32, T-33 existing tests | Updated in P-3; not run red in P-3 because P-3 verify is compile-only per plan | P-4 verify (full `./gradlew test`) |
| T-35 startup check | Manual, see below | S-34 |
| T-36 scope check | Manual, see below | S-35 |
| T-37 `ArchitectureTest` | Existing rules, unchanged | S-36 and gate |

### T-35 startup check output (S-34)

1. `SKY_ADMIN_USERNAME=sky SKY_ADMIN_PASSWORD_HASH='<S-31 hash>' timeout 180 ./gradlew bootRun --no-daemon`
   -> log contains `Started SkyApplication in 3.281 seconds` (`grep -c` = 1). Timeout exit 124 as expected for a running server.
2. `env -u SKY_ADMIN_USERNAME SKY_ADMIN_PASSWORD_HASH='<S-31 hash>' ./gradlew bootRun --no-daemon`
   -> exit 1, `BUILD FAILED`; output has `Property: sky.security.admin.username` and
   `Reason: must be set with the SKY_ADMIN_USERNAME environment variable`.
3. `env -u SKY_ADMIN_PASSWORD_HASH SKY_ADMIN_USERNAME=sky ./gradlew bootRun --no-daemon`
   -> exit 1, `BUILD FAILED`; output has `Property: sky.security.admin.passwordHash` and
   `Reason: must be set with the SKY_ADMIN_PASSWORD_HASH environment variable`
   (plus the pattern reason). See DV-1: Spring reports the record component name, not the hyphenated key.

### T-36 scope check output (S-35)

`git diff --name-only main -- src/main build.gradle.kts`:

```
build.gradle.kts
src/main/java/com/pereira_a/sky/common/security/AdminProperties.java
src/main/java/com/pereira_a/sky/common/security/Caller.java
src/main/java/com/pereira_a/sky/common/security/CallerArgumentResolver.java
src/main/java/com/pereira_a/sky/common/security/CallerWebMvcConfiguration.java
src/main/java/com/pereira_a/sky/common/security/CredentialsLookup.java
src/main/java/com/pereira_a/sky/common/security/ProblemAccessDeniedHandler.java
src/main/java/com/pereira_a/sky/common/security/ProblemAuthenticationEntryPoint.java
src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java
src/main/java/com/pereira_a/sky/common/security/SkyUserDetailsService.java
src/main/java/com/pereira_a/sky/user/service/UserCredentialsService.java
src/main/resources/application.yml
```

Matches the plan list exactly.

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `./gradlew test --tests "*CallerTest" --tests "*AdminPropertiesTest" --tests "*CredentialsLookupTest"` | pass | 2 (red compile, then duplicate-violation assertion fix) | `37444d5` |
| P-2 | `./gradlew test --tests "*UserCredentialsServiceTest"` | pass | 2 (red compile, then green) | `c6d8dec` |
| P-3 | `./gradlew compileJava compileTestJava` | pass | 2 (red compile, then `HttpHeaders` assertion fix) | `e5ca123` |
| P-4 | `./gradlew test` | pass (99 tests, 0 failures) | 1 | `f7877db` |
| P-5 | `./gradlew spotlessApply compileJava compileTestJava test` then `./gradlew build` | pass | 1 | `b6da345` |

## Gate

| Check | Command | Exit code | Result |
|-------|---------|-----------|--------|
| Format | `./gradlew spotlessApply` | 0 | no changes |
| Lint | `./gradlew compileJava compileTestJava` | 0 | no issues |
| Tests | `./gradlew test --rerun-tasks` | 0 | 99 tests, 0 failures, 0 errors |
| Build | `./gradlew build` | 0 | success (AC-1) |

## Changed files vs plan

| File | In plan |
|------|---------|
| `build.gradle.kts` | yes (S-10) |
| `mise.toml` | yes (S-32) |
| `src/main/resources/application.yml` | yes (S-27, S-28) |
| `src/main/java/com/pereira_a/sky/common/security/AdminProperties.java` | yes (S-5, NEW) |
| `src/main/java/com/pereira_a/sky/common/security/Caller.java` | yes (S-3, NEW) |
| `src/main/java/com/pereira_a/sky/common/security/CallerArgumentResolver.java` | yes (S-22, NEW) |
| `src/main/java/com/pereira_a/sky/common/security/CallerWebMvcConfiguration.java` | yes (S-23, NEW) |
| `src/main/java/com/pereira_a/sky/common/security/CredentialsLookup.java` | yes (S-7, NEW) |
| `src/main/java/com/pereira_a/sky/common/security/ProblemAccessDeniedHandler.java` | yes (S-25, NEW) |
| `src/main/java/com/pereira_a/sky/common/security/ProblemAuthenticationEntryPoint.java` | yes (S-24, NEW) |
| `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` | yes (S-26, NEW) |
| `src/main/java/com/pereira_a/sky/common/security/SkyUserDetailsService.java` | yes (S-20, NEW) |
| `src/main/java/com/pereira_a/sky/user/service/UserCredentialsService.java` | yes (S-9, NEW) |
| `src/test/java/com/pereira_a/sky/common/security/CallerTest.java` | yes (S-2, NEW) |
| `src/test/java/com/pereira_a/sky/common/security/AdminPropertiesTest.java` | yes (S-4, NEW) |
| `src/test/java/com/pereira_a/sky/common/security/CredentialsLookupTest.java` | yes (S-6, NEW) |
| `src/test/java/com/pereira_a/sky/user/service/UserCredentialsServiceTest.java` | yes (S-8, NEW) |
| `src/test/java/com/pereira_a/sky/fixtures/AdminFixtures.java` | yes (S-13, NEW) |
| `src/test/java/com/pereira_a/sky/common/security/AuthenticationIntegrationTest.java` | yes (S-14, S-15, NEW) |
| `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` | yes (S-16) |
| `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` | yes (S-17, S-18) |
| `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java` | yes (S-29) |
| `src/test/java/com/pereira_a/sky/common/security/SkyUserDetailsServiceTest.java` | yes (S-19, NEW) |
| `src/test/java/com/pereira_a/sky/common/security/CallerArgumentResolverTest.java` | yes (S-21, NEW) |

No "Do not change" file was modified. No `TODO`, `FIXME` or commented-out code added.

## Deviations

| ID   | Step | What happened | Needed |
|------|------|---------------|--------|
| DV-1 | S-34 | With `SKY_ADMIN_PASSWORD_HASH` missing, the startup failure report names `sky.security.admin.passwordHash` (the record component name) instead of the hyphenated `sky.security.admin.password-hash` the plan expects as a substring. The same report also names `SKY_ADMIN_PASSWORD_HASH` and the missing-value reason. Failure is still fail-fast and names the property. | None for behavior; `pear-verify` or the owner can accept the camelCase property path or ask to align the plan/AC wording. |

Notes (not deviations):

- The plan says `mise env` must show the hash. A one-time `mise trust mise.toml` was needed because the local mise config was untrusted; no repository file changed for this.
- `AdminPropertiesTest` initially used `containsExactly` on the violation property paths; for blank values both `@NotBlank` and `@Pattern` fire on `passwordHash`, so the assertion was changed inside P-1 to `isNotEmpty().allSatisfy(path == ...)`.
- `responses_doNotSetCookies` uses `containsHeader(HttpHeaders.SET_COOKIE)` instead of AssertJ `doesNotContainKey` because Spring 7 `HttpHeaders` no longer implements `Map`.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation |
| 2 | Owner feedback: "I updated agents.md to add a code convention for javadocs. Check the changes you did in this branch and apply this rule to wherever it applies". Added Javadoc to the new public security API types and methods where it adds context (`Caller`, `AdminProperties`, `CredentialsLookup` and `Credentials`, `UserCredentialsService`, `SkyUserDetailsService`, `CallerArgumentResolver`, `ProblemAuthenticationEntryPoint`, `ProblemAccessDeniedHandler`). No behavior change. Gate re-run: format 0, lint 0, tests 0 (99 tests), build 0. Commit `4229f2c`. |
