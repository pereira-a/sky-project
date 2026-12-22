---
task_id: T08
phase: plan
version: 6
based_on_ingest_version: 2
based_on_research_version: 2
status: complete
review: approved
phases: 8
steps: 38
decisions_for_review: 4
created_at: 2026-12-21T19:21:52Z
model: claude-opus-5-5
---

# Plan: T08 - Create user

## Summary

This change adds `POST /api/v1/users` for the admin, from the controller to the database. It adds springdoc-openapi without Swagger UI, a committed `docs/api/openapi.yaml` and two tests that keep the file and the documentation rules correct. It also adds an ArchUnit rule for Swagger annotations and two rows to the problem catalogue.

## Approach

### User feature

The `user.service` package gets `UserService.createUser(CreateUserCommand)`, which returns `UserResult` (C-4, C-7). The service rejects the admin username in any letter case before it calls the repository (C-6). ADR-006 states this `409` rule, so this comparison is not an authorization check. The service hashes the password with the existing `PasswordEncoder` bean (C-5). It saves with `saveAndFlush`, so a unique index violation occurs inside the method. The service then translates the violation by constraint name (C-3, C-25).

The constraint name comes from `org.hibernate.exception.ConstraintViolationException` in the cause chain of `DataIntegrityViolationException`. A violation with a different constraint name, or with no Hibernate cause, goes out unchanged (C-3). `UserException` extends `ApiException`, and the two domain exceptions extend `UserException` (C-2, C-11). The existing `GlobalExceptionHandler` renders them with no change.

### API layer

The `user.api` package gets `UserController`, `CreateUserRequest` and `UserResponse` (C-8). The request record maps to `CreateUserCommand` and the response record maps from `UserResult`. The controller calls one service method and returns `201` with `Location: /api/v1/users/{username}` (C-13). The existing filter chain already limits `POST /api/v1/users` to `ROLE_ADMIN`, so `SecurityConfiguration` does not change (C-10).

Bean Validation covers the request rules (C-9). Pattern and length are separate constraints, so one invalid value gives one `errors` entry. A new constraint `@MaxUtf8Bytes` in `common.validation` checks the 72-byte UTF-8 limit (C-6). Both request and command records override `toString()` to omit the password.

### API documentation

The project uses `org.springdoc:springdoc-openapi-starter-webmvc-api:3.3.0` (C-21). This artifact has no Swagger UI. Its parent POM is `spring-boot-starter-parent` 4.2.0, and it uses swagger-core 3.0.0 with Jackson 3. A new `OpenApiConfiguration` in `common.openapi` declares the info, the HTTP Basic scheme, the problem schemas and the reusable error responses. The controller and DTOs carry the operation and field documentation (C-22).

The spec is stable because of four settings:
- `springdoc.writer-with-order-by-keys: true` sorts all keys.
- The `OpenAPI` bean sets one server with the URL `/`, so no random port goes into the file.
- The info version is the fixed value `v1`, not the build version.
- `springdoc.override-with-generic-response: false` stops springdoc from adding responses from `GlobalExceptionHandler`.

`/v3/api-docs` stays behind authentication through the existing `anyRequest().authenticated()` rule (C-10).

### Committed spec and its tests

`OpenApiSpecIntegrationTest` gets `/v3/api-docs.yaml` as the admin and compares it with `docs/api/openapi.yaml` (C-24). This test always runs and is the guard for the committed file (feedback v4). The test suite never writes the file.

The Gradle plugin `org.springdoc.openapi-gradle-plugin` 2.1.0 writes the file with its task `generateOpenApiDocs` (feedback v5, DR-4). The plugin starts the application with the settings of `bootRun`. `bootRun` has `spring-boot-docker-compose` and the project has `compose.yaml`, so PostgreSQL starts through Docker Compose. The plugin gets `/v3/api-docs.yaml` and writes it to `docs/api/openapi.yaml` exactly as served. The run uses the `bootRun` settings with no change: port `8080` and the admin from the `mise.toml` environment (DR-4). The plugin authenticates as the local admin `sky` with the password `sky`. An agent or a developer runs `mise exec -- ./gradlew generateOpenApiDocs` before the PR, each time the API spec changes.

`OpenApiConventionsTest` is a unit test. It reads the committed `docs/api/openapi.yaml` with the swagger-core class `io.swagger.v3.core.util.Yaml31`. `OpenApiSpecIntegrationTest` makes sure that the committed file equals the live spec.

### Architecture rule

A new rule in `ArchitectureTest` forbids annotations from `io.swagger..` outside `..api..` and `com.pereira_a.sky.common.openapi..` (C-23). ADR-002 requires one deliberate violation, so the plan adds and removes a temporary violation.

### Test scope

The endpoint tests check only the behavior of this feature (feedback v2, ADR-009, C-27). The slice tests check the success case, each validation rule of the request, each domain error and the role rule of the endpoint. The role rule gives `401` without credentials and `403` for a regular user.

The endpoint tests do not repeat generic framework behavior. Malformed JSON, unknown fields, `406` and `415` have tests in `GlobalExceptionHandlerTest`. Wrong credentials and the `401` body have tests in `AuthenticationIntegrationTest`. These tests exist on `main` and do not change.

ADR-009 states that a controller which overrides generic behavior needs its own test. For this reason, `UserController` does not set `consumes` or `produces` on its mapping. The generic message converters then give `415` and `406`, as for all endpoints. The setting `springdoc.default-produces-media-type: application/json` keeps `application/json` in the spec.

### Delivery

The work occurs on the branch `feature/T08` with Conventional Commits (C-28). The agent does not edit `AGENTS.md` (C-14). The owner applied the "API contract" section, so AC-9 needs no agent change. The PR, with the new dependency under "Notes for reviewers", belongs to `pear-pr` (C-15).

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12, C-13, C-14, C-15, C-16, C-17, C-18, C-19, C-20, C-21, C-22, C-23, C-24, C-25, C-27, C-28. C-26 is DR-3.

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| Check for a duplicate username or email with a query before the save. | The task and C-3 state that the database decides duplicates. A query before the save also does not stop a race. |
| Save with `save` and translate the exception in the controller advice. | With `save`, the flush occurs at commit, outside the service method. The translation must occur in the service by constraint name (C-3). |
| Read the constraint name from the exception message. | The message text belongs to the driver. The Hibernate exception gives the constraint name as a field. |
| A tool class `OpenApiSpecWriter` and a custom Gradle `JavaExec` task `updateOpenApiSpec` (plan v4). | Feedback v5: use the springdoc Gradle plugin, not custom code and a custom task. |
| A Testcontainers main class (`TestSkyApplication`) for the plugin `customBootRun`. | `bootRun` already starts PostgreSQL from `compose.yaml` with `spring-boot-docker-compose`. A new class is not necessary. |
| A `customBootRun` with port `8089` and a `{noop}` admin `openapi` (plan v5). | Feedback v6: start the application as `bootRun` does, with Docker Compose and the local admin `sky:sky`. |
| A test method that writes the spec file when the system property `sky.openapi.update` is `true` (plan v1 to v3). | Feedback v4: writing the file is not a test. It is a step that an agent or a developer does before the PR. |
| Let `OpenApiConventionsTest` start the application and read `/v3/api-docs`. | The `*Test` name means a unit test in `AGENTS.md`. The committed file is equal to the live spec, because `OpenApiSpecIntegrationTest` checks it. |
| Parse the YAML as a raw JSON tree. | The swagger-core `OpenAPI` model gives typed access to operations, responses and `$ref` values. swagger-core is already a dependency of springdoc. |
| Set `consumes` and `produces` on the `@PostMapping` of `UserController`. | ADR-009 requires an extra endpoint test for a controller that overrides generic behavior. Without these attributes, the generic converters give the same `415` and `406`. |
| Put `@MaxUtf8Bytes` in `user.api`. | T10 also changes passwords. A constraint in `common.validation` serves both features and does not depend on a feature. |

## Decisions for review

| ID   | Decision | Proposal | Reason |
|------|----------|----------|--------|
| DR-1 | The plan has 37 steps. The limit for one plan is 20 steps. | Continue with one task. Do not split it. | T08 is one vertical slice. The spec, its tests and the endpoint change together, and a split gives a PR with an endpoint and no spec. |
| DR-2 | The task requires that the spec lists every status of the operation. The configuration list in the task has no `406`, but the operation can return `406`. ADR-009 removed the `406` and `415` slice tests (T-21 and T-22 removed). | Add a reusable `NotAcceptable` response to `OpenApiConfiguration`. List `406` on the operation. Add no `406` test. | The spec must list every status that the operation can return. ADR-009 puts the `406` test in `GlobalExceptionHandlerTest`. |
| DR-4 | The springdoc Gradle plugin needs a database, admin credentials and a port. Gradle 9.9.4 is newer than the last version that the plugin lists as tested (9.8). | Feedback v6: start the application as `bootRun` does, with no `customBootRun`. Docker Compose starts PostgreSQL. The admin comes from `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH` in `mise.toml`. The plugin sends Basic authentication `sky:sky`. If the plugin fails on Gradle 9.9.4, stop and report. | The run is the same as a local `bootRun`. `mise.toml` documents `sky:sky` as local development credentials, so the build script adds no new secret. |
| DR-3 | ADR-008 requires a JaCoCo 80% line floor in the build. The build has no JaCoCo today (R-1, RQ-1). | Do not add JaCoCo in T08. Track it as a separate task. | JaCoCo is not in the T08 scope. It changes the build gate for all code, not only for this endpoint. |

## Test plan

All test paths are under `src/test/java/com/pereira_a/sky/`.

| ID  | Test | Location | Type | Proves |
|-----|------|----------|------|--------|
| T-1 | `createUser_hashesPasswordBeforeSaving` | `user/service/UserServiceTest.java` (NEW) | unit | AC-3 |
| T-2 | `createUser_returnsResultWithoutPasswordHash` | `user/service/UserServiceTest.java` (NEW) | unit | AC-3 |
| T-3 | `createUser_withAdminUsernameInAnyCase_throwsUsernameAlreadyTakenAndSavesNothing` (parameterized: `test-admin`, `TEST-ADMIN`, `Test-Admin`) | `user/service/UserServiceTest.java` (NEW) | unit | AC-3 |
| T-4 | `createUser_withUsernameIndexViolation_throwsUsernameAlreadyTakenException` | `user/service/UserServiceTest.java` (NEW) | unit | AC-3 |
| T-5 | `createUser_withEmailIndexViolation_throwsEmailAlreadyRegisteredException` | `user/service/UserServiceTest.java` (NEW) | unit | AC-3 |
| T-6 | `createUser_withOtherConstraintViolation_rethrowsSameException` | `user/service/UserServiceTest.java` (NEW) | unit | AC-3 |
| T-7 | `createUser_withViolationWithoutConstraintName_rethrowsSameException` | `user/service/UserServiceTest.java` (NEW) | unit | AC-3 |
| T-8 | `isValid_withNull_returnsTrue` | `common/validation/MaxUtf8BytesValidatorTest.java` (NEW) | unit | AC-4 |
| T-9 | `isValid_atByteLimit_returnsTrue` | `common/validation/MaxUtf8BytesValidatorTest.java` (NEW) | unit | AC-4 |
| T-10 | `isValid_withMultiByteTextAboveLimit_returnsFalse` | `common/validation/MaxUtf8BytesValidatorTest.java` (NEW) | unit | AC-4 |
| T-11 | `createUser_asAdmin_returns201WithLocationAndBodyWithoutPassword` | `user/api/UserControllerTest.java` (NEW) | slice | AC-4 |
| T-12 | `createUser_withoutName_returnsNullName` | `user/api/UserControllerTest.java` (NEW) | slice | AC-4 |
| T-13 | `createUser_passesRequestFieldsToService` | `user/api/UserControllerTest.java` (NEW) | slice | AC-4 |
| T-14 | `createUser_withInvalidField_returns400WithOneErrorForThatField` (parameterized, cases below) | `user/api/UserControllerTest.java` (NEW) | slice | AC-4 |
| T-15 | Removed in v2. `GlobalExceptionHandlerTest.returns400WithGenericDetailForUnknownField` covers this behavior. | none | none | none |
| T-16 | Removed in v2. `GlobalExceptionHandlerTest.returns400WithGenericDetailForMalformedJson` covers this behavior. | none | none | none |
| T-17 | `createUser_withoutCredentials_returns401` | `user/api/UserControllerTest.java` (NEW) | slice | AC-4 |
| T-18 | `createUser_asRegularUser_returns403` | `user/api/UserControllerTest.java` (NEW) | slice | AC-4 |
| T-19 | `createUser_withTakenUsername_returns409UsernameAlreadyTaken` | `user/api/UserControllerTest.java` (NEW) | slice | AC-4 |
| T-20 | `createUser_withRegisteredEmail_returns409EmailAlreadyRegistered` | `user/api/UserControllerTest.java` (NEW) | slice | AC-4 |
| T-21 | Removed in v2. `GlobalExceptionHandlerTest.returns415ForUnsupportedContentType` covers this behavior. | none | none | none |
| T-22 | Removed in v2. `GlobalExceptionHandlerTest.returns406ForUnsupportedAcceptHeader` covers this behavior. | none | none | none |
| T-23 | `admin_createsUser_storesBcryptHashAndNewUserCanAuthenticate` | `user/api/CreateUserIntegrationTest.java` (NEW) | integration | AC-5 |
| T-24 | `createUser_withUsernameDifferingOnlyInCase_returns409` | `user/api/CreateUserIntegrationTest.java` (NEW) | integration | AC-5 |
| T-25 | `createUser_withEmailDifferingOnlyInCase_returns409` | `user/api/CreateUserIntegrationTest.java` (NEW) | integration | AC-5 |
| T-26 | `createUser_withAdminUsernameInAnyCase_returns409` (parameterized: `test-admin`, `TEST-ADMIN`) | `user/api/CreateUserIntegrationTest.java` (NEW) | integration | AC-5 |
| T-27 | `createUser_asRegularUser_returns403` | `user/api/CreateUserIntegrationTest.java` (NEW) | integration | AC-5 |
| T-28 | `createUser_withoutCredentials_returns401` | `user/api/CreateUserIntegrationTest.java` (NEW) | integration | AC-5 |
| T-29 | `concurrentRequests_withSameUsername_returnOne201AndOne409` | `user/api/CreateUserIntegrationTest.java` (NEW) | integration | AC-5 |
| T-30 | `liveSpec_matchesCommittedFile` | `common/openapi/OpenApiSpecIntegrationTest.java` (NEW) | integration | AC-6, AC-7 |
| T-31 | Removed in v4. The plugin task `generateOpenApiDocs` writes the spec file, not a test. | none | none | none |
| T-32 | `apiDocs_withoutCredentials_returns401` | `common/openapi/OpenApiSpecIntegrationTest.java` (NEW) | integration | AC-6, C-10 |
| T-33 | `spec_containsCreateUserOperation` | `common/openapi/OpenApiConventionsTest.java` (NEW) | unit | AC-6 |
| T-34 | `everyOperation_hasOperationIdTagSummaryAndDescription` | `common/openapi/OpenApiConventionsTest.java` (NEW) | unit | AC-6 |
| T-35 | `everyOperation_documents401` | `common/openapi/OpenApiConventionsTest.java` (NEW) | unit | AC-6 |
| T-36 | `everyErrorResponse_usesProblemJson` | `common/openapi/OpenApiConventionsTest.java` (NEW) | unit | AC-6 |
| T-37 | `everyBodyField_hasDescription` | `common/openapi/OpenApiConventionsTest.java` (NEW) | unit | AC-6 |
| T-38 | `swaggerAnnotationsOnlyInApiAndOpenApiConfiguration` | `ArchitectureTest.java` | architecture | AC-2 |

### Cases for T-14

Each case changes one field in a valid request. The test asserts `400`, `application/problem+json`, `type` `about:blank`, exactly one `errors` entry, and that `errors[0].field` is the field name. "Absent" means that the JSON has no such field.

| Field | Value | Rule |
|-------|-------|------|
| `username` | absent | required |
| `username` | `"ab"` | at least 3 characters |
| `username` | `"a".repeat(51)` | at most 50 characters |
| `username` | `"ali$ce"` | allowed characters |
| `username` | `"-alice"` | starts with a letter or digit |
| `email` | absent | required |
| `email` | `"not-an-email"` | valid email |
| `email` | `"a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + ".dddd.com"` (201 characters, valid format) | at most 200 characters |
| `password` | absent | required |
| `password` | `"a".repeat(14)` | at least 15 characters |
| `password` | `"a".repeat(65)` | at most 64 characters |
| `password` | `"é".repeat(37)` (37 characters, 74 bytes) | at most 72 bytes in UTF-8 |
| `name` | `"a".repeat(121)` | at most 120 characters |

### Assertions for the slice tests

- Every slice test asserts the status and the `Content-Type`.
- Every error test asserts `type`, `status` and `instance` of the `ProblemDetail` body.
- T-11 and T-14 assert that the response body does not contain the request password.
- T-19 and T-20 assert `type` equal to `https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md#username-already-taken` and `...#email-already-registered`.
- T-11 asserts `Location` equal to `/api/v1/users/alice`.

### Assertions for the integration tests

- T-23 reads `password_hash` from `tb_user` with `JdbcClient`. The value starts with `{bcrypt}`.
- T-23 calls `GET /v3/api-docs` with the new username and password. The response is `200`. This endpoint needs authentication and no role.
- T-24 creates `alice`, then sends `ALICE` with a different email. T-25 creates `alice@example.com`, then sends `ALICE@EXAMPLE.COM` with a different username. Both assert `409` and the correct `type`.
- T-27 creates the user `bob` as the admin, then sends the request as `bob`.
- T-29 sends two requests with the username `alice` and different emails. Two threads start together on a `CountDownLatch`. The test asserts that the statuses are `201` and `409` in any order.

## Phases and steps

All main paths are under `src/main/java/com/pereira_a/sky/`. All test paths are under `src/test/java/com/pereira_a/sky/`.

### P-1: Branch and springdoc dependency

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Create the branch `feature/T08` from `main`. | git | AC-10, C-28 |
| S-2 | Add `implementation("org.springdoc:springdoc-openapi-starter-webmvc-api:3.3.0")` to the `dependencies` block. | `build.gradle.kts` | AC-6, C-21 |
| S-3 | Add the `springdoc` block from the P-1 notes at the top level of `application.yml`. | `src/main/resources/application.yml` | AC-6, C-24 |

**P-1 notes.** The `springdoc` block:

```yaml
springdoc:
  paths-to-match: /api/**
  writer-with-order-by-keys: true
  override-with-generic-response: false
  default-produces-media-type: application/json
```

**Verify:** Run `./gradlew compileJava compileTestJava test`.
**Expected result:** Exit code 0. All existing tests pass, also `GlobalExceptionHandlerTest` (R-3). If the context does not start because of springdoc, stop and report the error.

### P-2: User service and domain errors

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-4 | Create the fixture builder `CreateUserRequestFixtures` as the P-2 notes describe. | `fixtures/CreateUserRequestFixtures.java` (NEW) | C-18 |
| S-5 | Create `UserServiceTest` with the tests T-1 to T-7. | `user/service/UserServiceTest.java` (NEW) | T-1 to T-7 |
| S-6 | Create the record `CreateUserCommand` as the P-2 notes describe. | `user/service/CreateUserCommand.java` (NEW) | AC-3, C-8 |
| S-7 | Create the record `UserResult` with the components `username`, `email` and `name`. | `user/service/UserResult.java` (NEW) | AC-3, C-7 |
| S-8 | Create the abstract class `UserException` as the P-2 notes describe. | `user/service/UserException.java` (NEW) | AC-3, C-2 |
| S-9 | Create the class `UsernameAlreadyTakenException` with the values from the P-2 notes. | `user/service/UsernameAlreadyTakenException.java` (NEW) | AC-3, C-2 |
| S-10 | Create the class `EmailAlreadyRegisteredException` with the values from the P-2 notes. | `user/service/EmailAlreadyRegisteredException.java` (NEW) | AC-3, C-2 |
| S-11 | Create the class `UserService` with the method `createUser` as the P-2 notes describe. | `user/service/UserService.java` (NEW) | AC-3, C-3, C-4, C-5, C-6 |
| S-12 | Add the two rows from the P-2 notes to the table under "Catalogue". | `docs/api/problems.md` | AC-8, C-12 |

**P-2 notes.**

`CreateUserRequestFixtures` (S-4):
- It holds the request fields in a `LinkedHashMap<String, Object>`.
- The default values are `username` `alice`, `email` `alice@example.com`, `password` `correct-horse-battery`, `name` `Alice`.
- `static aCreateUserRequest()` returns a new builder.
- `with(String field, Object value)` puts a value. `without(String field)` removes a field.
- `toJson()` returns the map as JSON with `tools.jackson.databind.json.JsonMapper.shared()`.
- `toCommand()` returns a `CreateUserCommand` from the four values in the map.

`CreateUserCommand` (S-6):
- Components: `String username`, `String email`, `String password`, `String name`.
- Override `toString()`. Return `CreateUserCommand{username=<username>}` and omit the email and the password.

`UserException` (S-8):
- `public abstract class UserException extends ApiException`.
- Two protected constructors that call the two `ApiException` constructors with the same parameters.

Domain exceptions (S-9, S-10):

| Class | Status | Slug | Title | Detail |
|-------|--------|------|-------|--------|
| `UsernameAlreadyTakenException` | `HttpStatus.CONFLICT` | `username-already-taken` | `Username already taken` | `The username is already taken.` |
| `EmailAlreadyRegisteredException` | `HttpStatus.CONFLICT` | `email-already-registered` | `Email already registered` | `The email is already registered.` |

Each class has a public constructor with no parameters and a public constructor with a `Throwable cause`.

`UserService` (S-11):
- Annotations: `@Service` and `@RequiredArgsConstructor`.
- Fields in this order: `UserRepository userRepository`, `PasswordEncoder passwordEncoder`, `AdminProperties adminProperties`.
- `createUser(CreateUserCommand command)` has `@Transactional` and returns `UserResult`. It does these operations in this sequence:
  1. If `adminProperties.username().equalsIgnoreCase(command.username())`, throw `new UsernameAlreadyTakenException()`.
  2. Create `new UserEntity(command.email(), command.username(), passwordEncoder.encode(command.password()))`.
  3. Call `setName(command.name())` on the entity.
  4. Call `userRepository.saveAndFlush(entity)` in a `try` block.
  5. Return `new UserResult(saved.getUsername(), saved.getEmail(), saved.getName())`.
  6. Catch `DataIntegrityViolationException`. Throw the result of a private method `translate(DataIntegrityViolationException)`.
- `translate` walks the cause chain. It finds the first `org.hibernate.exception.ConstraintViolationException` and reads `getConstraintName()`.
  - `uk_tb_user_username`, ignoring case, gives `new UsernameAlreadyTakenException(ex)`.
  - `uk_tb_user_email`, ignoring case, gives `new EmailAlreadyRegisteredException(ex)`.
  - Any other value, or no Hibernate cause, gives the same `ex`.
- Javadoc on `createUser` states the admin username rule and the two exceptions.

CAUTION: Use `saveAndFlush`, not `save`. With `save`, the violation occurs at commit, after the `catch` block.

`UserServiceTest` (S-5):
- `@ExtendWith(MockitoExtension.class)` with `@Mock UserRepository` and `@Mock PasswordEncoder`.
- Create the service in `@BeforeEach` with `new AdminProperties(AdminFixtures.USERNAME, AdminFixtures.PASSWORD_HASH)`.
- Stub `saveAndFlush` with `thenAnswer(invocation -> invocation.getArgument(0))` for the success tests.
- T-1 captures the saved `UserEntity` with `ArgumentCaptor`. It asserts that `getPasswordHash()` equals the stubbed hash `{bcrypt}encoded`.
- T-2 asserts the result equals `new UserResult("alice", "alice@example.com", "Alice")` and that `toString()` does not contain `{bcrypt}encoded`.
- T-3 asserts the exception type and calls `verifyNoInteractions(userRepository, passwordEncoder)`.
- T-4 to T-6 make the exception with `new DataIntegrityViolationException("duplicate", new ConstraintViolationException("duplicate", new SQLException(), "<name>"))`. T-6 uses the name `other_constraint`.
- T-4 and T-5 assert the exception type and that `getCause()` is the original exception.
- T-6 and T-7 assert with `isSameAs` that the thrown exception is the original. T-7 uses `new DataIntegrityViolationException("other")`.

Rows for `docs/api/problems.md` (S-12):

```markdown
| `email-already-registered` | 409 | Email already registered | A user with the same email, ignoring letter case, exists. |
| `username-already-taken` | 409 | Username already taken | A user with the same username, ignoring letter case, exists, or the username is the admin username. |
```

**Verify:** Run `./gradlew test --tests "*UserServiceTest"`.
**Expected result:** All 8 test runs pass (T-3 runs 3 times).

### P-3: UTF-8 byte limit constraint

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-13 | Create `MaxUtf8BytesValidatorTest` with the tests T-8 to T-10. | `common/validation/MaxUtf8BytesValidatorTest.java` (NEW) | T-8, T-9, T-10 |
| S-14 | Create the constraint annotation `MaxUtf8Bytes` as the P-3 notes describe. | `common/validation/MaxUtf8Bytes.java` (NEW) | AC-4, C-6 |
| S-15 | Create the class `MaxUtf8BytesValidator` as the P-3 notes describe. | `common/validation/MaxUtf8BytesValidator.java` (NEW) | AC-4, C-6 |

**P-3 notes.**

- `MaxUtf8Bytes` has `@Documented`, `@Constraint(validatedBy = MaxUtf8BytesValidator.class)`, `@Retention(RUNTIME)` and `@Target({FIELD, METHOD, PARAMETER, ANNOTATION_TYPE})`.
- `MaxUtf8Bytes` has the attributes `int max()`, `String message() default "must be at most {max} bytes in UTF-8"`, `Class<?>[] groups() default {}` and `Class<? extends Payload>[] payload() default {}`.
- `MaxUtf8BytesValidator implements ConstraintValidator<MaxUtf8Bytes, String>`. It reads `max` in `initialize`.
- `isValid` returns `true` for `null`. Otherwise it returns `value.getBytes(StandardCharsets.UTF_8).length <= max`.
- The tests create the validator and call `initialize` with an annotation from a field of a private test record with `@MaxUtf8Bytes(max = 4)`.
- T-9 uses `"éé"` (4 bytes). T-10 uses `"ééé"` (6 bytes, 3 characters).

**Verify:** Run `./gradlew test --tests "*MaxUtf8BytesValidatorTest"`.
**Expected result:** All 3 tests pass.

### P-4: Endpoint and OpenAPI configuration

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-16 | Create `UserControllerTest` with the tests T-11 to T-14 and T-17 to T-20. | `user/api/UserControllerTest.java` (NEW) | T-11 to T-22 |
| S-17 | Create the class `OpenApiConfiguration` with the `OpenAPI` bean from the P-4 notes. | `common/openapi/OpenApiConfiguration.java` (NEW) | AC-6, C-21 |
| S-18 | Create the record `CreateUserRequest` as the P-4 notes describe. | `user/api/CreateUserRequest.java` (NEW) | AC-4, C-8, C-9, C-22 |
| S-19 | Create the record `UserResponse` as the P-4 notes describe. | `user/api/UserResponse.java` (NEW) | AC-4, C-7, C-22 |
| S-20 | Create the class `UserController` as the P-4 notes describe. | `user/api/UserController.java` (NEW) | AC-4, C-8, C-13, C-22 |

**P-4 notes.**

`UserControllerTest` (S-16):
- Annotations: `@WebMvcTest(UserController.class)`, `@Import({SecurityConfiguration.class, ProblemDetailResponseWriter.class})`, `@MockitoBean(types = CredentialsLookup.class)`.
- Also `@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})`. This follows `GlobalExceptionHandlerTest` (R-6).
- Class default caller: `@WithMockUser(username = AdminFixtures.USERNAME, roles = "ADMIN")`.
- T-17 uses `@WithAnonymousUser`. T-18 uses `@WithMockUser(username = "bob", roles = "USER")`.
- `@MockitoBean UserService userService` as a field. Use `MockMvcTester` from the constructor.
- T-14 uses `@MethodSource` with the cases from "Cases for T-14". A `null` value in a case means `without(field)`.
- T-19 and T-20 stub `userService.createUser(any())` with `thenThrow`.
- T-13 captures the `CreateUserCommand` and asserts it equals `aCreateUserRequest().toCommand()`.
- Do not add tests for malformed JSON, unknown fields, `406` or `415` (feedback v2).

`OpenApiConfiguration` (S-17):
- Package `com.pereira_a.sky.common.openapi`. Annotation `@Configuration(proxyBeanMethods = false)`.
- One `@Bean OpenAPI skyOpenApi(ProblemProperties problemProperties)`.
- `info`: title `Sky project API`, version `v1`, and this description: "REST API for users and their external projects. Every operation needs HTTP Basic authentication. Errors are RFC 9457 problem details. The problem catalogue lists the problem types: " followed by `problemProperties.baseUri()`.
- `servers`: one `Server` with URL `/` and description `This server`.
- `components.securitySchemes`: `basicAuth`, type `HTTP`, scheme `basic`. Add a global `SecurityRequirement` for `basicAuth`.
- `components.schemas.ProblemDetail`: type `object`. Properties, each with a description:
  - `type`: string, format `uri`.
  - `title`: string.
  - `status`: integer, format `int32`.
  - `detail`: string.
  - `instance`: string, format `uri-reference`.
  - Required: `type`, `title`, `status`.
- `components.schemas.ValidationProblem`: the same properties as `ProblemDetail`, plus `errors`. `errors` is an array of objects with `field` and `message`. All of them have a description.
- `components.responses`, each with a description and the content `application/problem+json`:

| Name | Schema | Description |
|------|--------|-------------|
| `BadRequest` | `ValidationProblem` | The request is malformed, has unknown fields or fails validation. The `errors` member lists each invalid field. |
| `Unauthorized` | `ProblemDetail` | Credentials are missing or wrong. The response has the `WWW-Authenticate` header. |
| `Forbidden` | `ProblemDetail` | The caller does not have the role that the operation needs. |
| `NotFound` | `ProblemDetail` | The resource or route does not exist, or belongs to a different user. |
| `NotAcceptable` | `ProblemDetail` | The client does not accept `application/json` (DR-2). |
| `Conflict` | `ProblemDetail` | The request conflicts with stored data. The `type` member identifies the problem in the problem catalogue. |
| `UnsupportedMediaType` | `ProblemDetail` | The request body is not `application/json`. |
| `InternalServerError` | `ProblemDetail` | An unexpected error occurred. |

`CreateUserRequest` (S-18):
- Record-level `@Schema(description = "Data for a new user.")`.
- Each component has `@Schema` with `description` and `example`, plus these constraints:

| Component | Constraints | Example |
|-----------|-------------|---------|
| `username` | `@NotBlank`, `@Size(min = 3, max = 50)`, `@Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9._-]*$", message = "must start with a letter or digit and contain only letters, digits, '.', '_' and '-'")` | `alice` |
| `email` | `@NotBlank`, `@Email`, `@Size(max = 200)` | `alice@example.com` |
| `password` | `@NotNull`, `@Size(min = 15, max = 64)`, `@MaxUtf8Bytes(max = 72)` | `correct-horse-battery` |
| `name` | `@Size(max = 120)` | `Alice Smith` |

- The descriptions state the rules that the annotations cannot show:
  - `username`: unique, ignoring letter case, and never changes.
  - `email`: unique, ignoring letter case.
  - `password`: at most 72 bytes in UTF-8.
  - `name`: optional.
- Method `CreateUserCommand toCommand()` returns a command with the four values.
- Override `toString()`. Return `CreateUserRequest{username=<username>}`.

`UserResponse` (S-19):
- Record-level `@Schema(description = "A user. The response never contains the password.")`.
- Components `username`, `email`, `name`, each with `@Schema` `description` and `example`. The `name` description says "null when not set".
- Method `static UserResponse from(UserResult result)`.

`UserController` (S-20):
- `@RestController`, `@RequestMapping("/api/v1/users")`, `@RequiredArgsConstructor`, field `UserService userService`.
- `@Tag(name = "Users", description = "Users of the API. The admin creates users. Each user owns their external projects.")`.
- Method `createUser(@Valid @RequestBody CreateUserRequest request)` returns `ResponseEntity<UserResponse>`.
  - Mapping: `@PostMapping` with no attributes. Do not set `consumes` or `produces` (ADR-009, C-27).
  - Body: call `userService.createUser(request.toCommand())`. Build the location with `UriComponentsBuilder.fromPath("/api/v1/users/{username}").buildAndExpand(result.username()).toUri()`. Return `ResponseEntity.created(location).body(UserResponse.from(result))`.
- `@Operation`: `operationId = "createUser"`, `summary = "Create a user"`, and a description with these facts:
  - Only the admin can call this operation.
  - It creates a user with a username, email, password and optional name.
  - It returns the created user without the password, and a `Location` header with the URL of the user.
  - Username and email are unique, ignoring letter case. The admin username is reserved.
  - A taken username gives `409` with type `#username-already-taken`. A registered email gives `409` with type `#email-already-registered`.
- `@ApiResponse` `201`: description "The user was created.", a `Location` header with a description, and content `application/json` with `UserResponse`.
- `@ApiResponse` with `ref` for each status:
  - `400` refers to `#/components/responses/BadRequest`.
  - `401` refers to `#/components/responses/Unauthorized`.
  - `403` refers to `#/components/responses/Forbidden`.
  - `406` refers to `#/components/responses/NotAcceptable`.
  - `409` refers to `#/components/responses/Conflict`.
  - `415` refers to `#/components/responses/UnsupportedMediaType`.
  - `500` refers to `#/components/responses/InternalServerError`.

**Verify:** Run `./gradlew test --tests "*UserControllerTest" --tests "*GlobalExceptionHandlerTest"`.
**Expected result:** All tests pass.

### P-5: Create user integration test

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-21 | Create `CreateUserIntegrationTest` with the tests T-23 to T-29. | `user/api/CreateUserIntegrationTest.java` (NEW) | AC-5, C-20 |

**P-5 notes.**
- Annotations: `@SpringBootTest(webEnvironment = RANDOM_PORT)`, `@AutoConfigureRestTestClient`, `@Import(TestcontainersConfiguration.class)`.
- Also `@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})`.
- Use no `@MockitoBean`. `OpenApiSpecIntegrationTest` uses the same annotations, so Spring reuses one context.
- In `@BeforeEach`, run `truncate table tb_user restart identity cascade` with `JdbcClient`.
- Make request bodies with `CreateUserRequestFixtures`.
- T-29 uses an `ExecutorService` with 2 threads and a `CountDownLatch`. It shuts the executor down at the end.

**Verify:** Run `./gradlew test --tests "*CreateUserIntegrationTest" --tests "*AuthenticationIntegrationTest"`.
**Expected result:** All tests pass. `admin_onAdminEndpoint_passesAuthorization` still gets a status that is not `401` or `403`.

### P-6: Committed spec and spec tests

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-22 | Create `OpenApiSpecIntegrationTest` with the tests T-30 and T-32. | `common/openapi/OpenApiSpecIntegrationTest.java` (NEW) | AC-6, AC-7, C-24 |
| S-23 | Create `OpenApiConventionsTest` with the tests T-33 to T-37. | `common/openapi/OpenApiConventionsTest.java` (NEW) | AC-6, C-24 |
| S-38 | Removed in v5. The plugin replaces `OpenApiSpecWriter`. | none | none |
| S-24 | Add `id("org.springdoc.openapi-gradle-plugin") version "2.1.0"` to the `plugins` block. | `build.gradle.kts` | AC-6, C-24, feedback v5 |
| S-39 | Add the `openApi` block from the P-6 notes. | `build.gradle.kts` | AC-6, C-24, feedback v5 |
| S-25 | Run `mise exec -- ./gradlew generateOpenApiDocs` to write the spec file. | `docs/api/openapi.yaml` (NEW) | AC-6 |
| S-26 | Read `docs/api/openapi.yaml`. Make sure that it has no port number and no build version. | `docs/api/openapi.yaml` (NEW) | C-24 |
| S-27 | For a temporary check, rename the component `email` to `emailAddress` in `UserResponse`. | `user/api/UserResponse.java` | AC-7 |
| S-28 | Run `./gradlew test --tests "*OpenApiSpecIntegrationTest"`. Record the failure and its message in `implement.md`. | none | AC-7 |
| S-29 | Change the component `emailAddress` back to `email` in `UserResponse`. | `user/api/UserResponse.java` | AC-7 |

**P-6 notes.**

`OpenApiSpecIntegrationTest` (S-22):
- Use the same class annotations as `CreateUserIntegrationTest`.
- `SPEC_FILE` is `Path.of("docs/api/openapi.yaml")`. Gradle runs tests in the project folder.
- A helper gets `/v3/api-docs.yaml` as the admin. It reads the body as `byte[]` and decodes it as UTF-8.
- T-30 has no condition annotation. It always runs (feedback v4).
  - It reads `SPEC_FILE`, or uses `""` if the file does not exist.
  - It asserts with `as("docs/api/openapi.yaml is out of date. Run mise exec -- ./gradlew generateOpenApiDocs and commit the file.")` that the live spec equals the file.
- Do not add a test method that writes `SPEC_FILE`. Do not read the system property `sky.openapi.update` (feedback v4).
- T-32 gets `/v3/api-docs` without credentials and asserts `401`.

`OpenApiConventionsTest` (S-23):
- No Spring context. Read `docs/api/openapi.yaml` with `Yaml31.mapper().readValue(content, OpenAPI.class)`.
- Helpers collect all operations from `getPaths()`. Use `PathItem.readOperations()`.
- A helper resolves a response `$ref` to `getComponents().getResponses()`. A second helper resolves a schema `$ref` to `getComponents().getSchemas()`.
- Assert with AssertJ `allSatisfy`. Do not use loops in test methods.
- T-33 asserts that the operation IDs contain `createUser`.
- T-34 asserts that each operation has an `operationId`, at least one tag, a summary and a description that are not blank.
- T-35 asserts that the responses of each operation contain the key `401`.
- T-36 asserts that each resolved `4xx` or `5xx` response has the content keys `application/problem+json` and no other key.
- T-37 asserts that each property of each resolved request and response body schema has a description that is not blank.

Plugin configuration (S-39):

```kotlin
openApi {
    apiDocsUrl.set("http://localhost:8080/v3/api-docs.yaml")
    outputDir.set(layout.projectDirectory.dir("docs/api"))
    outputFileName.set("openapi.yaml")
    waitTimeInSeconds.set(120)
    requestHeaders.set(
        mapOf(
            // Local development admin from mise.toml. The password "sky" is documented there.
            "Authorization" to "Basic " + java.util.Base64.getEncoder().encodeToString("sky:sky".toByteArray()),
        ),
    )
}
```

- Do not add a `customBootRun` block. The plugin starts the application with the `bootRun` settings (feedback v6).
- `bootRun` has `spring-boot-docker-compose`, so PostgreSQL starts from `compose.yaml`. The command needs Docker.
- Run the command with `mise exec --`, so that `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH` are set. Without them, the application does not start.
- Port `8080` must be free. Stop a local `bootRun` before the command.
- `waitTimeInSeconds` is `120`, because the first run also pulls and starts the PostgreSQL container.
- The plugin writes the YAML exactly as served. T-30 reads the same endpoint with the same `springdoc` settings, so both get the same spec.
- If the application does not start, read its output in the Gradle log. Fix the cause, then do S-25 again.

CAUTION: Do not edit `docs/api/openapi.yaml` by hand. Only `mise exec -- ./gradlew generateOpenApiDocs` writes it.

If `OpenApiConventionsTest` fails after S-25, fix the annotations in `UserController`, the DTOs or `OpenApiConfiguration`. Then do S-25 again.

**Verify:** Run `./gradlew test --tests "*OpenApi*"`.
**Expected result:** All tests pass. No test is skipped. S-28 recorded a failure of T-30 with the regeneration message.

### P-7: Architecture rule for Swagger annotations

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-30 | Add the rule `swaggerAnnotationsOnlyInApiAndOpenApiConfiguration` from the P-7 notes to `ArchitectureTest`. | `ArchitectureTest.java` | AC-2, C-23 |
| S-31 | For a temporary check, add `@Schema(description = "check")` to the record `UserResult`. | `user/service/UserResult.java` | AC-2 |
| S-32 | Run `./gradlew test --tests "*ArchitectureTest"`. Record the failure of the new rule in `implement.md`. | none | AC-2 |
| S-33 | Remove the temporary `@Schema` annotation and its import from `UserResult`. | `user/service/UserResult.java` | AC-2 |

**P-7 notes.**

```java
@ArchTest
static final ArchRule swaggerAnnotationsOnlyInApiAndOpenApiConfiguration = noClasses()
        .that()
        .resideOutsideOfPackages("..api..", "com.pereira_a.sky.common.openapi..")
        .should()
        .dependOnClassesThat(JavaClass.Predicates.resideInAPackage("io.swagger..")
                .and(JavaClass.Predicates.ANNOTATIONS));
```

**Verify:** Run `./gradlew test --tests "*ArchitectureTest"`.
**Expected result:** All rules pass. S-32 recorded a failure of the new rule.

### P-8: Gate and commits

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-34 | Run `./gradlew spotlessApply`. | all changed Java and Kotlin files | AC-1, C-16 |
| S-35 | Run `./gradlew compileJava compileTestJava`. | none | AC-1, C-16 |
| S-36 | Run `./gradlew build`. | none | AC-1 |
| S-37 | Commit the changes as the commits in the P-8 notes. | all changed files | AC-10, C-28 |

**P-8 notes.** Commits, in this sequence:
1. `build(openapi): add springdoc-openapi without Swagger UI` with S-2 and S-3.
2. `feat(user): add user creation service and domain errors` with S-4 to S-15.
3. `feat(user): add POST /api/v1/users endpoint` with S-16 to S-21.
4. `docs(openapi): commit generated spec and spec checks` with S-22 to S-26 and S-39.
5. `test(arch): restrict Swagger annotations to api and OpenAPI config` with S-30.

**Verify:** Run `./gradlew build` and `git status --porcelain`.
**Expected result:** The build exits 0. `git status --porcelain` shows no output.

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-2, S-34, S-35, S-36 | all |
| AC-2 | S-30, S-31, S-32, S-33 | T-38 |
| AC-3 | S-4 to S-11 | T-1 to T-7 |
| AC-4 | S-13 to S-20 | T-8 to T-14, T-17 to T-20 |
| AC-5 | S-21 | T-23 to T-29 |
| AC-6 | S-2, S-3, S-17, S-22 to S-26, S-39 | T-30, T-32 to T-37 |
| AC-7 | S-27, S-28, S-29 | T-30 |
| AC-8 | S-12 | none (docs check) |
| AC-9 | none (owner commit `a0dc598`). The open "Human changes" item changes the command name in `AGENTS.md` to `generateOpenApiDocs`. | none (docs check) |
| AC-10 | S-1, S-37, then `pear-pr` | none (delivery check) |

## Do not change

| Item | Reason |
|------|--------|
| `src/main/resources/db/migration/` | C-25: migrations on `main` are immutable. The unique indexes exist. |
| `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` | C-10: the filter chain already limits `POST /api/v1/users` and protects `/v3/api-docs`. |
| `src/main/java/com/pereira_a/sky/common/error/GlobalExceptionHandler.java` and `ApiException.java` | C-2, C-9: the advice renders every `ApiException` subclass and every needed status. |
| `UserEntity` and `UserRepository` | `saveAndFlush` and the constructor exist. |
| `AGENTS.md` | C-14: only the owner changes it. The owner applied the AC-9 section. |
| `docs/decisions/ADR-009 - Test scope for endpoints.md` and the generic tests in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest` | C-27: ADR-009 is Accepted. The generic tests cover all endpoints. |
| `lombok.config`, `gradle/wrapper/`, `docs/decisions/`, `docs/tasks/` | Off-limits in `AGENTS.md`. |
| `docs/api/openapi.yaml` by hand | Only `mise exec -- ./gradlew generateOpenApiDocs` writes it. |

## Not planned

| Item | Reason |
|------|--------|
| JaCoCo coverage floor | DR-3. Not in the T08 scope. |
| Remove the old `allowEmptyShould(true)` calls and comments in `ArchitectureTest` | The task does not ask for it. Feature classes exist now, so the calls are not necessary. |
| Remove `.gitkeep` from `user/api/` and `user/service/` | The task does not ask for it. |
| HTML anchors for each slug in `docs/api/problems.md` | The catalogue format in `problems.md` has no anchors. The task asks only for the slugs. |
| Remove generic tests from other test classes | The feedback v2 names only the T08 tests. The tests for generic behavior on `main` are in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`, which is the correct place. |
| `docs/api/README.md` with the regeneration command | The failure message of T-30 and the Gradle task description give the command. The owner can add it to `AGENTS.md`. |

## Human changes

The owner applied all human changes from plan v2 on `main`. One human change from the feedback v4 is open. The agent does not edit `AGENTS.md`, ADRs or task files.

| Item | Status | Evidence |
|------|--------|----------|
| `AGENTS.md` "Commands" row for `./gradlew updateOpenApiSpec` | applied | `AGENTS.md:40`, commit `a0dc598` |
| `AGENTS.md` "API contract" section (AC-9) | applied | `AGENTS.md:105-111`, commit `a0dc598` |
| Task T08: amended AC-4 | applied | `spec.md` and `ingest.md` v2, AC-4 |
| `AGENTS.md` test scope rules | applied | `AGENTS.md:58-62`, commit `a0dc598` |
| `ADR-009 - Test scope for endpoints` | applied | `docs/decisions/ADR-009 - Test scope for endpoints.md`, commit `0290a55` |

### Open: `AGENTS.md`: generate the spec with the springdoc Gradle plugin

This item comes from the feedback v4 and v5. Apply it before `pear-verify`. After S-24, `AGENTS.md` names a task that does not exist (`updateOpenApiSpec`).

1. In the "Commands" table, replace the row "Regenerate OpenAPI spec" with this row:

   ```markdown
   | Generate OpenAPI spec | `mise exec -- ./gradlew generateOpenApiDocs` (springdoc Gradle plugin, starts the app like `bootRun`, needs Docker and a free port 8080) |
   ```

2. Under "API contract", replace the line that starts with "`docs/api/openapi.yaml` is generated from the code" with these lines:

   ```markdown
   - `docs/api/openapi.yaml` is generated from the code by the springdoc Gradle plugin. Never edit it by hand.
   - Every change to the API spec requires `mise exec -- ./gradlew generateOpenApiDocs` (needs Docker) before the PR is opened. A change to the API spec is a change to a controller mapping or its documentation annotations, a request or response DTO, `OpenApiConfiguration`, or the `springdoc` settings. Agents and developers both run it.
   - Commit the generated `docs/api/openapi.yaml` in the same PR as the change. `OpenApiSpecIntegrationTest` always runs and fails while the committed file is out of date. It never writes the file.
   ```

3. Optional: in the "Gate" paragraph under "Commands", add this sentence:

   ```markdown
   When the change touches the API spec, `pear-implement` runs `mise exec -- ./gradlew generateOpenApiDocs` before the test command.
   ```

The implementation must keep `AGENTS.md` valid. These names in the plan match `AGENTS.md`: `common.openapi`, `OpenApiSpecIntegrationTest`, `OpenApiConventionsTest`, `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest`. The command name matches after item 1.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 2 | Applied review feedback: "I see a tendency of repeating always a set of slice tests that tests behaviour that we already trust spring to handle (e.g.: 415, 406, malformed credentials, malformed json, etc). Tests should be relevant for the feature being implemented, generic tests that test spring default behaviour will only bloat the set of tests. Add another items for the human tasks to update agent.md and ADRs to fix this and provide suggestions of change. Additionally, update the plan accordingly". Clarification from the owner: the owner amends T08 AC-4, and "Non functional tests (security tests should be done tho, test if an endpoint with RBAC can only be accessed by users with the desired roles). Everything that is generic should be tested in the globalexceptionhandler". Changes: removed T-15, T-16, T-21 and T-22 (IDs kept). Changed S-16, the P-4 notes, the slice assertions, DR-2, the constraints line and the AC-4 traceability row. Added the "Test scope" approach section. Added Human changes items 3 to 5 (T08 AC-4 text, `AGENTS.md` test rules, new ADR-009). Kept T-17, T-18, T-27 and T-28, because they test the role rule. Added one "Not planned" row. |
| 3 | Re-run after the owner message: "Ingestion and research rerun finished". Inputs: ingest v2 (refreshed content) and research v2. Changed `based_on_research_version` to 2. Replaced the "Human changes" text with a status table, because the owner applied all items (commits `a0dc598` and `0290a55`). Changed DR-2 to the spec part only, because ADR-009 resolves the test part. Changed the AC-4 and AC-9 traceability rows, the "Delivery" paragraph and the constraints line (C-27 is now ADR-009). From ADR-009 "Consequences": removed `consumes` and `produces` from the `UserController` mapping, added `springdoc.default-produces-media-type` to the P-1 notes, and added one alternative. Added ADR-009 and the generic tests to "Do not change". No step or test IDs changed. |
| 3 | Approved by the owner in chat: "Approved". The owner accepted the proposals for DR-1 (one task), DR-2 (`NotAcceptable` response, no `406` test) and DR-3 (no JaCoCo in T08). No other change. |
| 4 | Applied review feedback: "I want to change the plan: updateCommittedSpec makes no sense, it isn't a test, its a guard mechanism to ensure the spec is updated. This is something that should be done either by an agent of developer before opening a PR everytime they change the API spec. liveSpec_matchesCommittedFile makes sense and should always be enabled. Remove the sky.openapi.update mechanism and the updateCommittedSpec test. Add a task for me with a suggestion to edit agents.md to specify to run gradlew updateOpenApiSpec everytime a change to the spec is made." Changes: removed T-31 (ID kept). T-30 always runs, and the `sky.openapi.update` property is gone. Changed S-22, the P-6 notes, the P-6 expected result, the Approach paragraph and the AC-6 traceability row. `AGENTS.md` names `./gradlew updateOpenApiSpec`, so it must still write the file. For this reason the plan adds S-38 (`OpenApiSpecWriter`), changes the S-24 Gradle task to `JavaExec`, and adds DR-4 and one alternative. Added an open "Human changes" item for `AGENTS.md`. Changed the P-8 commit list. Set `review: pending`. |
| 5 | Applied review feedback: "DR-4 to generate the api spec we should use the gradle plugin from springdoc and not create a custom integration test and custom gradle command. This also updates a part of my last feedback: agents and devs should use the gradle plugin to generate the spec no the updateOpenApiSpec". Changes: removed S-38 and `OpenApiSpecWriter` (ID kept). Changed S-24 to apply `org.springdoc.openapi-gradle-plugin` 2.1.0, and added S-39 for the `openApi` block. Changed S-25, the T-30 failure message, the T-31 row, the CAUTION line, the Approach paragraph, DR-4, the alternatives, the P-6 notes, the AC-6 and AC-9 traceability rows, the P-8 commit list and "Do not change". Changed the open "Human changes" item: `AGENTS.md` names `./gradlew generateOpenApiDocs`, not `updateOpenApiSpec`. The plugin is a new build dependency for the PR notes (C-15). |
| 6 | Applied review feedback: "DR-4: boot normally like bootRun does, using docker compose and use the default admin credentials sky:sky". Changes: removed the `customBootRun` block, port `8089` and the `{noop}` admin from the P-6 notes. The plugin now uses the `bootRun` settings, port `8080`, Docker Compose and Basic authentication `sky:sky`. The command is `mise exec -- ./gradlew generateOpenApiDocs`, because the admin variables come from `mise.toml`. Changed DR-4, one alternative, the Approach paragraph, S-25, the T-30 failure message, the CAUTION line, "Do not change" and the open "Human changes" item. |
| 6 | Approved by the owner in chat: "approved". The owner accepted DR-1, DR-2, DR-3 and DR-4 as proposed. No other change. |
