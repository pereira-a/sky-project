---
task_id: T07
phase: research
version: 3
based_on_ingest_version: 4
status: complete
gate: pass
blocking_questions: 0
contradicted_assumptions: 0
created_at: 2026-12-21T17:49:32Z
model: claude-opus-5-5
---

# Research: T07 - Basic auth

## Summary

No security code exists today: there is no `common.security` package, no Spring Security or Actuator dependency, `user.service` is empty, and `mise.toml` has no `[env]` section. The change lands in a new `common.security` package beside `common.error` (which already has `ProblemDetailResponseWriter` for writing problem details outside the MVC advice), a first class in `user.service` on top of the case-insensitive `UserRepository.findByUsername`, `application.yml`, `build.gradle.kts` and `mise.toml`. No new ArchUnit rule is added (ingest v4); the existing `ArchitectureTest` must keep passing. The main constraints are ADR-006 (flow, rules and settings) and the existing `common` must-not-depend-on-features ArchUnit rule; adding the security starter also changes the behaviour of the existing `@WebMvcTest` and `@SpringBootTest` tests.

## Project guidance

| Source | Relevant points |
|--------|-----------------|
| `AGENTS.md` | `common` holds shared code incl. security (`:90`); one-way `api`→`service`→`persistence`, cross-feature access only through services (`:91-94`); constructor injection only (`:65`); allowed Lombok annotations only (`:66-67`); `Optional` only as a return type (`:80`); `@Transactional` on service methods (`:76`); never log passwords, hashes, emails or `Authorization` headers (`:112`); hash with `DelegatingPasswordEncoder` (`:113`); "Every endpoint except user creation and the health endpoint requires authentication" (`:114`, stale per owner, see RQ-1); new dependencies need a PR note (`:116`); AssertJ only, no H2, every error path asserts status and `ProblemDetail` (`:54-58`); `@Configuration` classes and logic-free records are not unit-tested (`:51`). |
| `ADR-006 - Authentication and authorization.md` | Only health is public (`:14`, `:81`); flow: `BasicAuthenticationFilter` → `DaoAuthenticationProvider` → `UserDetailsService`, unknown username throws `UsernameNotFoundException` while the provider still hashes (`:69-77`); `POST /api/v1/users` and listing users require `ROLE_ADMIN` in the filter chain (`:82`); authorization checks the role, never compares names with the admin username (`:84`); chain settings (`:88`); entry point and denied handler write problem JSON (`:89`); encoder from `PasswordEncoderFactories`, `{bcrypt}` strength 10 (`:90`); admin settings and fail-fast startup (`:92`); admin is not a row in `tb_user` (`:93`); controllers build `Caller`, services do not use Spring Security types (`:96`); regular users loaded through the user service (`:97`); confirmation list incl. no cookie and fail-fast (`:114-126`). |
| `ADR-007 - API conventions.md` | Every error incl. `401`/`403` is a `ProblemDetail` with `type`, `title`, `status`, `detail`, `instance` (`:115`); `type` `about:blank` for plain HTTP errors (`:117`); `instance` set explicitly (`:118`); `401`/`403` come from the filter chain and need their own handlers (`:134`). |
| `ADR-008 - Testing strategy.md` | Security helpers are unit-tested without Spring (`:60`); slice tests import the security configuration and the exception handler (`:84`) and use `@WithMockUser` (`:88`); integration tests: clean DB by truncation before each test, not `@Transactional` (`:102`), no `@MockitoBean`, one shared context configuration (`:103`), admin credentials from test properties (`:104`). |
| `ADR-002 - Architecture and quality gates.md` | Feature packages plus `common` for cross-cutting code incl. security (`:59`); layering and no-import rules (`:61`); one `ArchitectureTest` class holds the rules (`:62`). |
| `docs/api/problems.md` | Member definitions; plain HTTP errors use `about:blank` (`:7`); catalogue is for domain errors with slugs (`:14-23`). |
| `.github/pull_request_template.md` | "Notes for reviewers" section exists for new dependencies (AC-9). |

## Acceptance criteria map

| AC   | Components and files | Behavior today | Notes |
|------|----------------------|----------------|-------|
| AC-1 | `build.gradle.kts:23-42` (dependencies), `:57-61` (`-Werror`, Error Prone) | Build has no security or actuator starter. Error Prone warnings fail compilation. | Spotless runs in the build (`build.gradle.kts:44-55`). |
| AC-2 | `src/test/java/com/pereira_a/sky/ArchitectureTest.java:17-128` | 14 rules; none about `org.springframework.security`. `commonDoesNotDependOnFeatures` (`:76-84`) forbids `common..` → `user..`. `noCyclesBetweenSlices` (`:69-74`). `noFieldInjection` (`:97-100`). | Rules analyse main code only (`:17`, `DoNotIncludeTests`). Ingest v4: no new rule; the existing rules must pass with the new classes. |
| AC-3 | `src/main/resources/application.yml:21-23`; `ProblemProperties.java:8-10`; `GlobalExceptionHandler.java:31` | No `sky.security.*` keys. No `${...}` placeholders in `application.yml`. `ProblemProperties` shows the validated record binding (`@Validated` + `@ConfigurationProperties` + Jakarta constraint), registered with `@EnableConfigurationProperties`. `bootRun` uses Docker Compose for PostgreSQL (`build.gradle.kts:31`, `compose.yaml`). | See R-4 on which name appears in the startup failure. |
| AC-4 | `SkyApplicationIntegrationTest.java:15-26` (RANDOM_PORT + `RestTestClient` + `TestcontainersConfiguration`); `TestcontainersConfiguration.java:9-17`; `UserFixtures.java:6-53`; `GlobalExceptionHandler.java:92-109` | No auth, no actuator. All requests are anonymous and reach MVC. An unknown route returns a `404` problem detail (`GlobalExceptionHandlerTest.java:159-168`), which is what the admin would get on `/api/v1/users` today since no controller exists. | `AuthenticationIntegrationTest` is new. No DB truncation helper exists (ADR-008:102). `UserFixtures` default hash `{bcrypt}fixture-password-hash` (`UserFixtures.java:11`) is not a real bcrypt hash. |
| AC-5 | `UserRepository.java:10-11` (`findByUsername`, case-insensitive JPQL); `UserEntity.java:17,30-35` (`@Getter`, `username`, `passwordHash`); `src/main/java/com/pereira_a/sky/user/service/` (only `.gitkeep`) | No `UserDetailsService`, `Caller`, `CredentialsLookup` or admin properties. No service class exists in any feature. | Case-insensitive lookup proven by `UserRepositoryIntegrationTest.java:29-38`. |
| AC-6 | none | No `PasswordEncoder` bean; no `spring-security-crypto` on the classpath (`build.gradle.kts:23-42`). | |
| AC-7 | `GlobalExceptionHandler.java:122-137` | Only log statements in main code: path, status, exception simple name; no headers or bodies. No logging configuration in `application.yml`. | See R-3 (Boot default user logs a generated password). |
| AC-8 | `src/main/java/com/pereira_a/sky/common/` (only `error/` and `.gitkeep`); `user/service/.gitkeep` | `common.security` does not exist. | File-scope review. |
| AC-9 | `.github/pull_request_template.md`; `AGENTS.md` Git/PR sections | Current branch `main`; `feature/T07` not created. | Delivery check. |

## Relevant code

| Path | Role | Why it matters |
|------|------|----------------|
| `src/main/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriter.java:13-31` | `@Component` that writes a `ProblemDetail` to a raw servlet response: sets `about:blank` and `instance` if missing, status, `application/problem+json`, Jackson 3 `JsonMapper` | T06 output meant for non-MVC error paths; the "T06 format" for `401`/`403` (AC-4) |
| `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java:28-145` | Single `@RestControllerAdvice`; sets `about:blank`, `instance`, content type, logs | Handles `404` for unknown routes that the admin hits in AC-4; its logging is the reference for AC-7 |
| `src/main/java/com/pereira_a/sky/common/error/ProblemProperties.java:8-10` | Validated `@ConfigurationProperties` record `sky.problems` | Pattern for the admin properties record |
| `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java:8-15` | `findByUsername` with `lower()` on both sides, returns `Optional<UserEntity>` | Data source for the `CredentialsLookup` implementation |
| `src/main/java/com/pereira_a/sky/user/persistence/UserEntity.java:15-71` | Entity on `tb_user` with `username`, `passwordHash`; `toString` omits hash and email (`:67-70`) | Fields returned by the lookup; safe `toString` for AC-7 |
| `src/main/resources/application.yml:1-23` | All configuration; `sky.problems.base-uri` literal | Where admin placeholders and actuator settings go |
| `build.gradle.kts:23-42` | Dependency block | Where the three new starters go |
| `mise.toml:1-2` | Only `[tools] java = "21"` | `[env]` section is added here (ingest scope) |
| `src/test/java/com/pereira_a/sky/ArchitectureTest.java:17-128` | All ArchUnit rules | Existing rules apply to the new `common.security` and `user.service` classes (AC-2) |
| `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java:15-55` | Full-context RANDOM_PORT test; calls `/test/virtual-thread` without credentials and expects `200` (`:33-45`) | Breaks once every request needs auth (R-1) |
| `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java:16-18` | `@SpringBootTest` (mock web env) | Needs admin properties once they are validated at startup (R-1) |
| `src/test/java/com/pereira_a/sky/common/error/GlobalExceptionHandlerTest.java:24-34` | `@WebMvcTest` without credentials, expects `200`/`4xx` from MVC | Gets secured once the security starter is on the classpath (R-2) |

## Patterns to follow

| Pattern | Example | Applies to |
|---------|---------|------------|
| Validated configuration properties record | `src/main/java/com/pereira_a/sky/common/error/ProblemProperties.java:8-10`, registered at `GlobalExceptionHandler.java:31` | AC-3, AC-5 (admin properties) |
| Problem detail written outside MVC | `src/main/java/com/pereira_a/sky/common/error/ProblemDetailResponseWriter.java:19-30` | AC-4 (`401`/`403` bodies) |
| Plain HTTP error as `about:blank` with generic client-facing detail | `GlobalExceptionHandler.java:49-54`, `:95-99` | AC-4 |
| Constructor injection with `@RequiredArgsConstructor` and `final` fields | `ProblemDetailResponseWriter.java:13-17` | all new beans |
| Case-insensitive username lookup | `UserRepository.java:10-11` | AC-5 (`CredentialsLookup` impl) |
| Full-context HTTP test with `RestTestClient` and Testcontainers, constructor `@Autowired` | `SkyApplicationIntegrationTest.java:15-26` | AC-4 |
| Unit test of a common component without Spring, AssertJ, servlet mocks | `ProblemDetailResponseWriterTest.java:17-51` | AC-5, AC-6 |
| Fixture builder | `src/test/java/com/pereira_a/sky/fixtures/UserFixtures.java:16-52` | AC-4, AC-5 |
| `@DataJpaTest` against Testcontainers | `UserRepositoryIntegrationTest.java:16-27` | AC-5 (lookup impl, if tested against the DB) |

No existing pattern for: `@Transactional` service methods, a `WebMvcConfigurer` / `HandlerMethodArgumentResolver`, a `SecurityFilterChain`, DB truncation between integration tests, or log capture in tests.

## Tests

- **Framework:** JUnit 6 (Jupiter API), AssertJ, Mockito via `spring-boot-starter-test`; `@WebMvcTest` + `MockMvcTester`; `@DataJpaTest`; `@SpringBootTest(RANDOM_PORT)` + `RestTestClient`; Testcontainers `postgres:18` (`TestcontainersConfiguration.java:12-16`); ArchUnit `archunit-junit6:1.5.1` (`build.gradle.kts:39`). `TestCodeArchitectureTest.java:13-15` bans `org.junit.jupiter.api.Assertions`.
- **Location:** `src/test/java/com/pereira_a/sky/<same package>/`; fixtures in `src/test/java/com/pereira_a/sky/fixtures/`. No `src/test/resources/` folder exists.
- **Run:** `./gradlew test`; one class `./gradlew test --tests "*AuthenticationIntegrationTest"`; architecture `./gradlew test --tests "*ArchitectureTest"`; gate `./gradlew spotlessApply compileJava compileTestJava test` (AGENTS.md Commands).
- **Not covered today:** everything in `common.security` and `user.service` (does not exist); no test asserts on log output; no test for actuator.

## Constraints

| ID  | Constraint | Source | Applies to |
|-----|------------|--------|------------|
| C-1 | Only the health endpoint is public; everything else needs authentication | `ADR-006:14`, `ADR-006:81` | AC-4 |
| C-2 | `POST /api/v1/users` and listing users require `ROLE_ADMIN` in the filter chain; regular user gets `403` | `ADR-006:82`; task spec "Request rules" | AC-4 |
| C-3 | Authorization checks the role; code never compares a username with the admin username (except the `UserDetailsService` admin branch defined by the flow) | `ADR-006:72`, `ADR-006:84` | AC-5 |
| C-4 | Stateless `httpBasic`, request cache, form login, logout and CSRF disabled; no CORS configuration | `ADR-006:88`; task spec | AC-4 |
| C-5 | `401` with `WWW-Authenticate: Basic realm="sky"` and problem body; unknown username and wrong password identical | `ADR-006:77`, `ADR-006:117` (Confirmation) | AC-4 |
| C-6 | `401`/`403` are `application/problem+json` with `type`, `title`, `status`, `detail`, `instance`; `type` `about:blank`; `instance` set explicitly | `ADR-006:89`; `ADR-007:115-118`; `docs/api/problems.md:7` | AC-4 |
| C-7 | Encoder is `PasswordEncoderFactories.createDelegatingPasswordEncoder()`, `{bcrypt}` strength 10 | `ADR-006:90`; `AGENTS.md:113` | AC-6 |
| C-8 | Admin settings `sky.security.admin.username` / `sky.security.admin.password-hash` from `SKY_ADMIN_USERNAME` / `SKY_ADMIN_PASSWORD_HASH`; hash in `{id}` format; startup fails if either is missing | `ADR-006:92`, `ADR-006:125` | AC-3, AC-5 |
| C-9 | Admin is not a row in `tb_user` | `ADR-006:93` | AC-5 |
| C-10 | Services do not depend on Spring Security types; controllers build `Caller` | `ADR-006:96` | AC-5 |
| C-11 | Regular users are loaded through the user service, never the user repository from outside the feature | `ADR-006:97`; `AGENTS.md:93` | AC-5 |
| C-12 | `common` must not depend on `user` or `externalproject` | `ArchitectureTest.java:76-84`; `ADR-002:59` | AC-2 |
| C-13 | No cycles between top-level slices (`common`, `user`, `externalproject`) | `ArchitectureTest.java:69-74` | AC-2 |
| C-14 | No response sets a cookie | `ADR-006:124` | AC-4 |
| C-15 | Never log passwords, hashes, email addresses or `Authorization` headers | `AGENTS.md:112` | AC-7 |
| C-16 | Constructor injection only; allowed Lombok annotations only | `AGENTS.md:65-67`; `lombok.config:4-40`; `ArchitectureTest.java:97-100` | all |
| C-17 | `Optional` only as a return type | `AGENTS.md:80` | AC-5 (`CredentialsLookup`) |
| C-18 | `@Transactional` on service methods only | `AGENTS.md:76` | AC-5 |
| C-19 | Integration tests: real HTTP and real Basic auth, clean DB by truncation, not `@Transactional`, no `@MockitoBean`, admin credentials from test properties | `ADR-008:99-104` | AC-4 |
| C-20 | Unit tests without Spring context, constructor-created class under test, AssertJ only | `ADR-008:60`, `ADR-008:69-80`; `AGENTS.md:54`; `TestCodeArchitectureTest.java:13-15` | AC-5, AC-6 |
| C-21 | No H2; DB tests on PostgreSQL Testcontainers | `AGENTS.md:55`; `TestcontainersConfiguration.java:14-16` | AC-4, AC-5 |
| C-22 | Error Prone warnings fail the build; suppressions need a comment | `build.gradle.kts:57-61`; `AGENTS.md` Code conventions | AC-1 |
| C-23 | Jackson 3 (`tools.jackson`) and `jakarta.*`; no `javax..` | `ProblemDetailResponseWriter.java:11`; `ArchitectureTest.java:86-88` | all |
| C-24 | New dependencies noted in the PR ("Notes for reviewers") | `AGENTS.md:116`; `.github/pull_request_template.md` | AC-9 |
| C-25 | `docs/tasks/`, Accepted ADRs, `lombok.config`, `AGENTS.md`, `gradle/wrapper/` are off-limits | `AGENTS.md` "Off-limits paths" | AC-8 |

## Assumptions check

| Ingest ID | Status | Evidence |
|-----------|--------|----------|
| A-1 | confirmed | `docs/api/problems.md:7` (plain HTTP errors `about:blank`, catalogue for domain slugs `:14-18`); `ADR-007:117`; `ProblemDetailResponseWriter.java:21-26` fills `about:blank` and `instance` |
| A-2 | confirmed | `ADR-008:104` ("admin credentials come from test properties"); `application.yml:21-23` has no admin keys yet; no `src/test/resources/` exists |
| A-3 | confirmed | AC-8 names production code only; task spec "Admin configuration" requires the `mise.toml` change; no `ArchitectureTest` change is required since ingest v4; existing tests needing updates (R-1, R-2) are test code |
| A-4 | confirmed | Task spec defines only behaviour ("returns the stored username and password hash ... ignoring case", no Spring Security types); no existing type to match; `AGENTS.md:80` allows `Optional` as a return type |

## Risks

| ID  | Risk | Evidence | Impact |
|-----|------|----------|--------|
| R-1 | Existing full-context tests change behaviour: `SkyApplicationIntegrationTest.handlesRequestOnVirtualThread` calls `/test/virtual-thread` without credentials and expects `200`; both `@SpringBootTest` classes start the context, which will fail without admin properties | `SkyApplicationIntegrationTest.java:33-45`; `DatabaseMigrationIntegrationTest.java:16-18`; `ADR-006:125` | high |
| R-2 | `GlobalExceptionHandlerTest` is a `@WebMvcTest` with anonymous requests; with the security starter on the classpath the slice applies security (default or project chain). If the project `SecurityFilterChain` is picked up, its dependencies (`UserDetailsService` → `CredentialsLookup` in `user.service`) are not in the slice. In Boot 4.2.1 the `WebMvcTypeExcludeFilter` includes `Filter`, `WebMvcConfigurer`, `HandlerMethodArgumentResolver` and `@ControllerAdvice` types but no Security types; security slice support comes from the separate `spring-boot-starter-security-test` (not inspected locally) | `GlobalExceptionHandlerTest.java:24-34`; `spring-boot-webmvc-test-4.2.1.jar` `WebMvcTypeExcludeFilter` string table | medium |
| R-3 | When no `UserDetailsService` bean is in a context (for example a web slice), Spring Boot's default user auto-configuration logs a generated password, which is a password in the logs | AC-7; Spring Boot default behaviour, not verified in this repo | medium |
| R-4 | AC-3 wants the failure message to name the missing property. An unresolvable `${SKY_...}` placeholder fails with the placeholder name, while a bound-but-empty value fails bean validation with the property name; which one appears depends on how `application.yml` is written | AC-3; `ProblemProperties.java:8-10` (validation-based failure pattern); Spring behaviour not verified in this repo | medium |
| R-5 | A user row cannot authenticate with the fixture default hash `{bcrypt}fixture-password-hash`; the integration test needs a real encoded password | `UserFixtures.java:11` | low |
| R-6 | No truncation helper exists; rows saved by `AuthenticationIntegrationTest` persist across test classes that share the cached context and container | `ADR-008:102`; no such helper under `src/test/java` | low |
| R-7 | The `noCyclesBetweenSlices` and `commonDoesNotDependOnFeatures` rules fail if `common.security` refers to any `user..` type | `ArchitectureTest.java:69-84` | medium |
| R-10 | With no new ArchUnit rule (ingest v4), no test checks that `service` and `persistence` classes stay free of Spring Security types; ADR-006:96 is checked only in review. `user.service` will hold the first service class | `ArchitectureTest.java:17-128` (no `org.springframework.security` rule); `ADR-006:96`; `src/main/java/com/pereira_a/sky/user/service/` (only `.gitkeep`) | low |
| R-8 | Container error dispatches to `/error` pass through the security filter chain; behaviour for errors that escape MVC on secured paths is not covered by any test | `GlobalExceptionHandler.java:49-54` catches MVC exceptions only; no `/error` handling in repo | low |
| R-9 | The local admin hash in `mise.toml` is committed although `AGENTS.md:111` says never commit credentials; ingest records the owner's acceptance (Q-1, v2) | `AGENTS.md:111`; `.agents/work/T07/ingest.md` Q-1 resolution | low |

## Open questions

| ID   | Question | Blocking | Who can answer |
|------|----------|----------|----------------|
| RQ-1 | `AGENTS.md:114` says "Every endpoint except user creation and the health endpoint requires authentication", but ADR-006 (`:14`, `:81-82`) and the task (request rules, AC-4) make `POST /api/v1/users` require `ROLE_ADMIN`. Research follows the task and ADR-006. Should `AGENTS.md:114` be updated by the owner? | resolved (v2) | Project owner |

RQ-1 is resolved in version 2: the owner confirms `AGENTS.md:114` is stale and must be updated. `AGENTS.md` is off-limits to agents (`AGENTS.md` "Off-limits paths"), so the change is made by the owner. Owner instruction for the next phase: the plan must have a **Human Actions** section with a suggested change to `AGENTS.md:114` that aligns it with ADR-006 (`:14`, `:81-82`): only the health endpoint is public, and `POST /api/v1/users` and listing users need the admin role.
| RQ-2 | The ADR files carry no `Status` field, while `AGENTS.md` says only Accepted ADRs are binding. Research treats ADR-001..008 as Accepted, as in T06. | no | Project owner |
| RQ-3 | ADR-008:111 requires a JaCoCo 80% floor in the build, but `build.gradle.kts` has no JaCoCo plugin. Out of T07 scope; noted for a later task. | no | Project owner |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial research |
| 2 | Applied owner feedback on RQ-1: `AGENTS.md:114` is stale and needs an update; marked RQ-1 resolved and recorded the owner instruction that `pear-plan` adds a Human Actions section with a suggested change to `AGENTS.md`. Updated the `AGENTS.md` row in Project guidance. Not applied: `AGENTS.md` was not edited and no wording is fixed here, because `AGENTS.md` is owner-only and wording the change is plan work. Gate unchanged (`pass`). |
| 3 | Re-based on ingest v4 (AC-2 is now "`ArchitectureTest` passes." and the "Architecture rule" scope item is removed). Updated Summary, AC-2 map row, the `ArchitectureTest` row in Relevant code, C-10 (dropped the removed spec source and AC-2), A-3 evidence; removed the ArchUnit rule pattern; added R-10. Re-checked the code: `main` at `6084606`, no changes since v2; `AGENTS.md:114` still unchanged. RQ-1 resolution and the Human Actions instruction for `pear-plan` are kept. Gate unchanged (`pass`). |
