---
task_id: T07
phase: ingest
version: 4
source: "file:<redacted>/Projects/Sky Project/Tasks/T07 - Basic auth.md"
status: complete
gate: pass
open_questions: 0
blocking_questions: 0
assumptions: 4
created_at: 2026-12-21T17:33:31Z
model: deepseek-v4-flash
---

# Ingest: T07 - Basic auth

## Summary

T07 adds stateless HTTP Basic authentication and role-based authorization as decided in ADR-006: a `SecurityFilterChain` with a static admin read from environment variables, regular users looked up from `tb_user` through a `CredentialsLookup` port implemented by the user service, problem-detail `401` and `403` responses, and a `Caller` type plus argument resolver that later endpoints use for ownership checks. It also adds actuator health as the only open endpoint, the admin configuration properties, and local tooling defaults for the admin variables. No user or external project endpoints are built in this task.

## Acceptance criteria

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew build` exits 0. | yes | Run on a clean clone with Docker running. |
| AC-2 | `ArchitectureTest` passes. | yes | Test gate. Updated in the spec in v4: no new ArchUnit rule is added; see Q-2. |
| AC-3 | With both admin variables set, `./gradlew bootRun` starts. Without either one, startup fails with a message that names the missing property. | yes | Manual/startup check with both variables present and each one missing. |
| AC-4 | `AuthenticationIntegrationTest` (`@SpringBootTest` on a random port, real HTTP, PostgreSQL in Testcontainers) proves that:<br>- `GET /actuator/health` returns `200` without credentials, and the body has no details;<br>- a request to `/api/v1/...` without credentials returns `401` with `WWW-Authenticate: Basic realm="sky"` and an `application/problem+json` body;<br>- a wrong password and an unknown username return identical `401` responses;<br>- the admin, with the username in any letter case, and a regular user stored in `tb_user` both get past authentication (the response is not `401`);<br>- a regular user calling `POST /api/v1/users` or `GET /api/v1/users` gets `403` as a problem detail, and the admin gets past authorization (the response is neither `401` nor `403`);<br>- no response sets a cookie. | yes | Nested bullets are represented with `<br>`; wording is unchanged. |
| AC-5 | Unit tests prove that:<br>- the `UserDetailsService` returns the admin with `ROLE_ADMIN`, returns a stored user with `ROLE_USER`, and throws `UsernameNotFoundException` for an unknown username;<br>- `Caller.canAccess` is true for the admin and for the same username in any case, and false for another user;<br>- the `CredentialsLookup` implementation returns the stored hash, and returns nothing for an unknown username;<br>- the admin properties reject a missing value and a hash without an `{id}` prefix. | yes | Nested bullets are represented with `<br>`; wording is unchanged. |
| AC-6 | The `PasswordEncoder` bean produces hashes that start with `{bcrypt}`. | yes | Unit/bean test. |
| AC-7 | No log line contains the `Authorization` header, a password or a password hash. | yes | Checked by capturing logs during the integration test and reviewing log statements. |
| AC-8 | Production code changes only in `common.security`, the `CredentialsLookup` implementation in `user.service`, `application.yml` and `build.gradle.kts`. | yes | File-scope review check. |
| AC-9 | Branch `feature/T07`, Conventional Commits, draft PR with the template filled in, and the new dependencies listed under "Notes for reviewers". | yes | Delivery/review check. |

## Scope

**In scope:**
- Dependencies `spring-boot-starter-security`, `spring-boot-starter-security-test` (tests) and `spring-boot-starter-actuator`, exposing only the `health` endpoint over HTTP with `show-details: never`.
- Admin configuration: `sky.security.admin.username` and `sky.security.admin.password-hash` bound to a validated `@ConfigurationProperties` record in `common.security`, read from `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH` in `application.yml`.
- Local tooling defaults in mise only (`mise.toml` `[env]`): `SKY_ADMIN_USERNAME=sky` and `SKY_ADMIN_PASSWORD_HASH` set to the `{bcrypt}` hash of the password `sky`, generated with the project `PasswordEncoder` during implementation. Owner decision in v2: these dev-only values are committed; `.sdkmanrc` is not changed because it cannot set application environment variables.
- Security configuration in `common.security`: one `SecurityFilterChain` (`httpBasic` realm `sky`, stateless, CSRF, form login, logout and request cache disabled, no CORS), request rules in the stated order (`/actuator/health/**` open, `POST /api/v1/users` and `GET /api/v1/users` require `ROLE_ADMIN`, everything else requires authentication), a `PasswordEncoder` bean from `PasswordEncoderFactories.createDelegatingPasswordEncoder()`, an `AuthenticationEntryPoint` (`401` with `WWW-Authenticate: Basic realm="sky"`) and an `AccessDeniedHandler` (`403`), both as `application/problem+json` in the T06 problem detail format.
- A `UserDetailsService` with the stated behaviour (admin username ignoring case returns admin with `ROLE_ADMIN`, any other username goes through `CredentialsLookup` with `ROLE_USER`, unknown throws `UsernameNotFoundException`).
- `CredentialsLookup` interface in `common.security` (no Spring Security types), `Caller` record with `username`, `admin` and `canAccess(String username)`, and a `HandlerMethodArgumentResolver` that turns the authenticated principal into a `Caller` controller parameter.
- `user.service` implements `CredentialsLookup` on top of `UserRepository` in a read-only transaction; the only change to the user feature.

**Out of scope:**
- User and external project endpoints, and their ownership checks.
- Password length rules and rejecting the admin username when creating a user.
- TLS, rate limiting and account lockout.

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| `docs/decisions/ADR-006 - Authentication and authorization.md` | Authentication flow, authorization rules, concrete settings (`{bcrypt}` strength 10, admin settings, `Caller` usage), consequences and confirmation checks for the task. |
| `docs/api/problems.md` | Problem detail members; plain HTTP errors use `about:blank`, domain errors use `<base-uri>#<slug>`. |
| `docs/decisions/ADR-002 - Architecture and quality gates.md` | Named by the task as a related ADR (not re-read in ingest). |
| `docs/decisions/ADR-007 - API conventions.md` | Named by the task as a related ADR (not re-read in ingest). |
| `docs/decisions/ADR-008 - Testing strategy.md` | Named by the task as a related ADR (not re-read in ingest). |
| `docs/Sky - Java Developer Exercise.pdf` | Named by the task as related documentation (not re-read in ingest). |
| `.agents/work/T05/`, `.agents/work/T06/` | Prior task artifacts confirm T05 and T06 are merged into `main`. |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | T05 - Persistence layer (`UserRepository`, `UserEntity`, `tb_user`) | task | merged to `main` (PR #3) | no |
| D-2 | T06 - Error handling (problem detail format, response writer) | task | merged to `main` (PR #4) | no |
| D-3 | PostgreSQL in Testcontainers and Docker for the integration tests | infra | available (`compose.yaml`, T05/T06 tests run) | no |
| D-4 | Admin environment variables for local runs (`SKY_ADMIN_USERNAME`, `SKY_ADMIN_PASSWORD_HASH`) | config/infra | resolved in v2: mise `[env]` with `sky` and the bcrypt hash of `sky` | no |

## Open questions

| ID  | Question | Blocking | Who can answer |
|-----|----------|----------|----------------|
| Q-1 | "Task should define in the local tooling (mise, sdkman), default environment variables to set up easily the local environment with a default admin user": what default admin username and `{id}`-prefixed password hash must be committed for local runs, and how should this be done for sdkman, given that `.sdkmanrc` only selects SDK versions and cannot set arbitrary application environment variables, and that AGENTS.md says never commit credentials? (Choose: commit a clearly dev-only default username and bcrypt hash in `mise.toml` `[env]` and handle sdkman differently or drop it; or provide something else.) | resolved | Project owner (PO / developer) |
| Q-2 | The updated spec removed the "Architecture rule" section, but AC-2 still reads "`ArchitectureTest` passes, including the new rule." Must the task add no new ArchUnit rule (and AC-2 is read as plain "`ArchitectureTest` passes"), or is a new rule still required, and if so which? | resolved | Project owner (PO / developer) |

Q-1 is resolved in version 2: set up mise only. The local admin username and password are both `sky`; the `{bcrypt}` hash of the password is generated during implementation and committed in `mise.toml`. The owner accepts committing these local development values as having no real risk. `.sdkmanrc` is left unchanged.

Q-2 is resolved in version 4: the spec now reads AC-2 as "`ArchitectureTest` passes." No new ArchUnit rule is added; the existing ArchitectureTest must keep passing.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-1 | `401` and `403` problem detail bodies use `type` `about:blank` with the standard HTTP reason phrase as title and a generic client-facing detail, built with the T06 `ProblemDetailResponseWriter`; no row is added to `docs/api/problems.md` because the catalogue is for domain errors. | `docs/api/problems.md` states plain HTTP errors use `about:blank`; AC-4 only requires `application/problem+json` in the T06 format. | low |
| A-2 | "Tests supply their own admin values without shadowing `application.yml`" means test properties (for example `@TestPropertySource` or dynamic properties) supply the admin values so tests do not depend on environment variables, while `application.yml` keeps the placeholders unchanged. | The task wording is about test isolation; production configuration stays as stated. | low |
| A-3 | AC-8 restricts production code only, so changes to test sources (`ArchitectureTest`, new tests, fixtures), `mise.toml` and documentation do not violate it. | AC-8 names production code; the description explicitly requires tests and local tooling changes. | low |
| A-4 | `CredentialsLookup` returns the stored username and password hash as an optional result (no match is the empty case), with a method name and record shape chosen by research/plan, since the task fixes only the behaviour and that no Spring Security types are used. | The task describes the port in prose; the exact signature is an internal design choice, not a public contract. | low |

## Hints for research

- `docs/decisions/ADR-006 - Authentication and authorization.md` and `docs/api/problems.md`.
- `common.error` from T06: existing `ProblemDetailResponseWriter`, `GlobalExceptionHandler` and base URI property, to reuse for `401`/`403` bodies.
- `common.security` does not exist yet; check the package layout conventions in ADR-002 and `ArchitectureTest`.
- `user.service` package and `UserRepository` case-insensitive lookup methods from T05.
- `src/main/resources/application.yml` placeholder style and `sky.*` property names from T06.
- `mise.toml` (`[env]` section) for the local admin environment variables; generate the `{bcrypt}` hash of `sky` with the project `PasswordEncoder` (cost 10, per ADR-006).
- `src/test/java/.../fixtures/` builders from T05 for a regular user fixture in `AuthenticationIntegrationTest`.
- Spring Boot 4.2 / Spring Security 7 configuration style for `SecurityFilterChain` and `HandlerMethodArgumentResolver` in Spring MVC.
- `spring-boot-starter-security-test` for the security test support, and log capture (Logback `ListAppender`) for AC-7.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest from spec `T07 - Basic auth.md`. Gate is `block` because of Q-1. |
| 2 | Applied owner feedback on Q-1: local tooling is mise only, with `SKY_ADMIN_USERNAME=sky` and the `{bcrypt}` hash of `sky` committed in `mise.toml`; sdkman is left unchanged. Updated D-4, the in-scope tooling item and A-3, marked Q-1 resolved, and changed the gate to `pass`. Not applied: no `.sdkmanrc` change, because sdkman cannot set application environment variables and the owner limited the setup to mise. |
| 3 | Applied the updated spec: removed the "Architecture rule" section from the scope and refreshed `spec.md`. AC-2 still says "including the new rule", which now has no matching scope item, so Q-2 was added and the gate is `block`. Not applied: AC-2 was not rephrased, because acceptance criteria are kept verbatim. |
| 4 | Applied the updated spec: AC-2 now reads "`ArchitectureTest` passes." Refreshed `spec.md`, marked Q-2 resolved, updated the AC-2 note and changed the gate to `pass`. Not applied: no new ArchUnit rule, as decided by the owner. |
