---
task_id: T07
phase: verify
version: 1
based_on_plan_version: 2
based_on_implement_version: 1
status: complete
verdict: GO
skipped_by:
skip_reason:
blockers: 0
notes: 6
verified_commit: b6da345
created_at: 2026-12-21T18:36:55Z
model: claude-opus-5-5
---

# Verify: T07 - Basic auth

## Summary

GO. All nine acceptance criteria are met within the scope of this phase. The re-run gate is green (99 tests, 0 failures), the same as `implement.md`, and all 25 research constraints are honored. The diff changes only planned files, touches no off-limits path and weakens no check. The six findings are notes: the camelCase property name in the startup report (DV-1), the PR part of AC-9 that `pear-pr` still has to do, and owner follow-ups.

## Gate (re-run)

| Check | Command | Exit code | Result | Matches implement.md |
|-------|---------|-----------|--------|----------------------|
| Format | `./gradlew spotlessCheck` | 0 | no issues | yes (implement ran `spotlessApply`, no changes) |
| Lint | `./gradlew compileJava compileTestJava` | 0 | no Error Prone warnings (tasks up to date; compilation re-ran in the test command below with `--rerun-tasks`, exit 0) | yes |
| Tests | `./gradlew test --rerun-tasks` | 0 | 99 tests, 0 failures, 0 errors, 0 skipped (from `build/test-results/test/*.xml`) | yes (99, 0 failures) |
| Startup (AC-3, T-35) | `SKY_ADMIN_USERNAME=sky SKY_ADMIN_PASSWORD_HASH='<mise hash>' timeout 120 ./gradlew bootRun` | 124 (timeout, server running) | `Started SkyApplication in 3.252 seconds`; no `generated security password` line | yes |
| Startup, no username | `env -u SKY_ADMIN_USERNAME SKY_ADMIN_PASSWORD_HASH='<hash>' ./gradlew bootRun` | 1 | `Property: sky.security.admin.username`, `Reason: must be set with the SKY_ADMIN_USERNAME environment variable` | yes |
| Startup, no hash | `env -u SKY_ADMIN_PASSWORD_HASH SKY_ADMIN_USERNAME=sky ./gradlew bootRun` | 1 | `Property: sky.security.admin.passwordHash`, `Value: ""`, `Reason: must be set with the SKY_ADMIN_PASSWORD_HASH environment variable` (plus the pattern reason) | yes (DV-1) |

JDK: `openjdk 21.0.13.1`, `JAVA_HOME` under mise `java/21.0.13.1`.

## Acceptance criteria

| AC   | Verdict | Test | Code | Notes |
|------|---------|------|------|-------|
| AC-1 | met | Gate above: `spotlessCheck`, compile and `test` exit 0 | `build.gradle.kts:26-27,42` | `./gradlew build` = these tasks; each one re-run and green. |
| AC-2 | met | `ArchitectureTest` 14/14 pass | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` unchanged in the diff | `common.security` has no `user..` import; `user.service` depends on `common` only (`UserCredentialsService.java:3`). |
| AC-3 | met | Startup re-run above (3 cases) | `application.yml:26-27` (`${SKY_ADMIN_*:}` empty default), `AdminProperties.java:8-16` (`@Validated`, `@NotBlank`, `@Pattern`), `SecurityConfiguration.java:19` | Both failures name the property and the env var. The hash case uses the camelCase path (V-1). |
| AC-4 | met | `AuthenticationIntegrationTest` 14/14 pass: `health_withoutCredentials_returns200WithoutDetails` (`:74`), `apiRequest_withoutCredentials_returns401ProblemWithBasicChallenge` (`:90`), `wrongPasswordAndUnknownUsername_returnIdentical401` (`:114`), `admin_withUsernameInAnyCase_passesAuthentication` x3 (`:140`), `storedUser_passesAuthentication` (`:155`), `regularUser_onAdminEndpoint_returns403Problem` GET/POST (`:171`), `admin_onAdminEndpoint_passesAuthorization` GET/POST (`:195`), `responses_doNotSetCookies` (`:206`) | `SecurityConfiguration.java:27-42`, `ProblemAuthenticationEntryPoint.java:25-28`, `ProblemAccessDeniedHandler.java:24-26`, `application.yml:29-36` | Tests use `RANDOM_PORT`, real Basic headers and Testcontainers. Each sub-bullet has an assertion on status, header and full problem body; the identical-401 test compares the `WWW-Authenticate` value and the full body bytes. The stored user has a real `{bcrypt}` hash. |
| AC-5 | met | `SkyUserDetailsServiceTest` (4), `CallerTest` (3), `UserCredentialsServiceTest` (2), `AdminPropertiesTest` `:34`, `:48`, `:61` | `SkyUserDetailsService.java:17-29`, `Caller.java:5-7`, `UserCredentialsService.java:16-22`, `AdminProperties.java:11-16` | Tests assert roles (`containsExactly("ROLE_ADMIN")` / `"ROLE_USER"`), the exception type, the returned hash, `Optional.empty()`, and the violation property path. |
| AC-6 | met | `AuthenticationIntegrationTest.passwordEncoderBean_producesBcryptHashes` (`:232`) | `SecurityConfiguration.java:46-49` | Uses the context bean, not a new encoder. |
| AC-7 | met | `authentication_doesNotLogCredentials` (`:239`), `AdminPropertiesTest.toString_doesNotContainPasswordHash` (`:73`), `CredentialsLookupTest` | `AdminProperties.java:18-21`, `CredentialsLookup.java:11-14`, `SkyUserDetailsService.java:29` | The diff adds no log statement. `grep` on the full test log finds no `test-admin-password`, `alice-password`, `Authorization: Basic` or generated-password line. |
| AC-8 | met | `git diff --name-only 6084606..HEAD -- src/main build.gradle.kts` | 9 files in `common/security/`, `user/service/UserCredentialsService.java`, `application.yml`, `build.gradle.kts` | Exactly the allowed set. |
| AC-9 | met (this phase) | `git log 6084606..HEAD` | Branch `feature/T07`; 5 commits `feat(security)`, `feat(user)`, `chore(security)`, subjects 48-71 characters | The draft PR and the dependency note are `pear-pr` work (V-2). |

## Plan adherence

- **Steps:** all done. S-1 to S-29, S-31 to S-36 are in the code, the commits or the re-run checks. S-30 was removed in plan v2 and `ArchitectureTest` is unchanged.
- **Unplanned files:** none. All 24 changed files are in the plan (`implement.md` "Changed files vs plan" checked against `git diff --stat`).
- **Do not change items:** untouched. No change to migrations, `UserEntity`, `UserRepository`, `GlobalExceptionHandler`, `ProblemDetailResponseWriter`, `ProblemProperties`, `docs/api/problems.md`, `.sdkmanrc`, `ArchitectureTest`, `UserFixtures`.
- **Off-limits paths:** untouched (`AGENTS.md`, `lombok.config`, `docs/decisions/`, `docs/tasks/`, `gradle/wrapper/`, `db/migration/`). Checked with `git diff --name-only 6084606..HEAD`.
- **Deviation DV-1:** recorded in `implement.md`. The behavior is correct (V-1).

## Constraints

| ID  | Verdict | Evidence |
|-----|---------|----------|
| C-1 | honored | `SecurityConfiguration.java:27-34`: only `/actuator/health/**` is `permitAll`, then `anyRequest().authenticated()`; T-22 gives `401` |
| C-2 | honored | `SecurityConfiguration.java:29-32` `hasRole("ADMIN")` for POST and GET `/api/v1/users`; `regularUser_onAdminEndpoint_returns403Problem` passes |
| C-3 | honored | `CallerArgumentResolver.java:27-28` checks `ROLE_ADMIN`; the only admin-name comparison is `SkyUserDetailsService.java:17` (allowed) |
| C-4 | honored | `SecurityConfiguration.java:35-40`: `httpBasic`, `STATELESS`, CSRF, form login, logout and request cache disabled; no `cors(` in the diff |
| C-5 | honored | `ProblemAuthenticationEntryPoint.java:25` sets `Basic realm="sky"`; generic detail; `wrongPasswordAndUnknownUsername_returnIdentical401` passes |
| C-6 | honored | Both handlers use `ProblemDetailResponseWriter` with `about:blank`; T-22 and T-26 assert `type`, `title`, `status`, `detail`, `instance` |
| C-7 | honored | `SecurityConfiguration.java:48` `PasswordEncoderFactories.createDelegatingPasswordEncoder()`; T-29; committed hashes start with `{bcrypt}$2a$10$` |
| C-8 | honored | `application.yml:24-27`, `AdminProperties.java:9-16`; startup re-run fails for each missing variable |
| C-9 | honored | Admin is built from `AdminProperties` (`SkyUserDetailsService.java:17-22`); no admin row inserted (no migration change) |
| C-10 | honored | `UserCredentialsService.java` imports no `org.springframework.security`; `Caller`/`CredentialsLookup`/`AdminProperties` have no Spring Security imports |
| C-11 | honored | `common.security` uses the `CredentialsLookup` port; `UserRepository` is used only in `user.service` |
| C-12 | honored | No `com.pereira_a.sky.user` import under `src/main/java/.../common/`; `ArchitectureTest` passes |
| C-13 | honored | `noCyclesBetweenSlices` passes (ArchitectureTest 14/14) |
| C-14 | honored | `responses_doNotSetCookies` (`:206`) asserts no `Set-Cookie` on 4 responses |
| C-15 | honored | No log statements added; `toString` overrides omit hashes; T-30 passes |
| C-16 | honored | Only `@RequiredArgsConstructor` from Lombok; final fields; no field injection (`ArchitectureTest.noFieldInjection` passes) |
| C-17 | honored | `Optional` only as the return type of `CredentialsLookup.findByUsername` (`CredentialsLookup.java:7`) |
| C-18 | honored | `@Transactional(readOnly = true)` on the service method only (`UserCredentialsService.java:17`) |
| C-19 | honored | `AuthenticationIntegrationTest`: real HTTP and Basic auth, `truncate` in `@BeforeEach` (`:65`), not `@Transactional`, no `@MockitoBean`, admin from `@TestPropertySource`. See V-3 on the shared context |
| C-20 | honored | Unit tests create the class with its constructor, no Spring context, AssertJ only |
| C-21 | honored | Integration tests import `TestcontainersConfiguration`; no H2 dependency in `build.gradle.kts` |
| C-22 | honored | Compile with `-Werror` exits 0; no `@SuppressWarnings` in the diff |
| C-23 | honored | No `javax.` in the diff; `jakarta.validation`, `jakarta.servlet` used |
| C-24 | honored (deferred) | Three new dependencies (`build.gradle.kts:26-27,42`); the PR note is `pear-pr` work (V-2) |
| C-25 | honored | No off-limits path in `git diff --name-only 6084606..HEAD` |

## Weakened checks

None found. `GlobalExceptionHandlerTest` changes only class annotations (`:31-38`: security imports, `@MockitoBean(types = CredentialsLookup.class)`, `@WithMockUser`, `@TestPropertySource`); every assertion is unchanged and `addFilters = false` is not used. `SkyApplicationIntegrationTest` still expects `200` and now sends admin credentials (`:40`). No `@Disabled`, no suppression, no CI change; the build file adds only the three planned dependencies.

## Conventions

None found. No `TODO`, `FIXME`, `System.out`, debug output or commented-out code in the diff. Test names and locations follow `AGENTS.md` (`*Test`, `*IntegrationTest`, `fixtures/AdminFixtures.java`). Records for DTO-like types, constructor injection, Conventional Commit subjects of 72 characters or fewer.

## Findings

| ID  | Severity | Finding | Evidence | Returns to |
|-----|----------|---------|----------|------------|
| V-1 | note | DV-1: with no hash, the startup report names `sky.security.admin.passwordHash` (record component name), not `password-hash`. It still names the property and the `SKY_ADMIN_PASSWORD_HASH` variable, so AC-3 is met. | `bootRun` without `SKY_ADMIN_PASSWORD_HASH`: `Property: sky.security.admin.passwordHash`; `AdminProperties.java:14` | none (owner can accept) |
| V-2 | note | AC-9 and C-24 are not complete until the draft PR exists with the template and the three new dependencies under "Notes for reviewers". | `build.gradle.kts:26-27,42`; `.github/pull_request_template.md` | pear-pr |
| V-3 | note | `AuthenticationIntegrationTest` and `SkyApplicationIntegrationTest` each `@Import` their own test controller, so the integration tests use 2 web contexts, not one shared configuration (ADR-008:103). The plan chose this. | `AuthenticationIntegrationTest.java:35`, `SkyApplicationIntegrationTest.java:19` | none |
| V-4 | note | HA-1 is still open: `AGENTS.md:114` says user creation is public, which conflicts with ADR-006 and the code. Owner action, not agent work. | `AGENTS.md:114`; `SecurityConfiguration.java:29-30` | owner |
| V-5 | note | DR-2 (accepted): a hash without an `{id}` prefix makes the startup report print the rejected value (`Value:` line). | `env -u SKY_ADMIN_PASSWORD_HASH SKY_ADMIN_USERNAME=sky ./gradlew bootRun` prints `Value: ""`; `AdminProperties.java:15` | none |
| V-6 | note | `mise.toml` commits a dev-only `{bcrypt}` hash of `sky`, and `AdminFixtures` a test-only hash. The owner accepted both (ingest Q-1, plan DR-1); they are not real credentials. | `mise.toml:4-7`; `AdminFixtures.java:7` | none |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial verification |
