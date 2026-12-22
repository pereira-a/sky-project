---
task_id: T09
phase: plan
version: 1
based_on_ingest_version: 1
based_on_research_version: 1
status: complete
review: approved
phases: 5
steps: 14
decisions_for_review: 3
created_at: 2026-12-21T23:44:49Z
model: claude-opus-5-5
---

# Plan: T09 - Retrieve user

## Summary

The change adds `GET /api/v1/users/{username}` to the user feature. `UserService.getUser` checks the caller with `Caller.canAccess` and reads the user with the case-insensitive `UserRepository.findByUsername`. A new `UserNotFoundException` gives the same `404` for an unknown user and for the user of a different caller.

## Approach

The service does the access check first. If `caller.canAccess(username)` is false, the service throws `UserNotFoundException` and does not call the repository. If the check passes, the service reads the user and maps the entity to `UserResult`. An empty result also throws `UserNotFoundException`.

Both cases use one exception class with constant title and detail. Thus the `404` body is the same in the two cases. The detail does not contain the username.

The controller gets the `Caller` from `CallerArgumentResolver`. `@WebMvcTest` scans `WebMvcConfigurer` beans (E-1), so the slice context registers `CallerWebMvcConfiguration`. A slice test verifies the `Caller` value that the controller gives to the service (risk R-1).

The `Caller` parameter has `@Parameter(hidden = true)` (E-2). Without it, springdoc documents `Caller` as a request parameter, and the spec diff gets an extra parameter. The `404` response refers to the shared `NotFound` component. The operation description names `#user-not-found`, like `createUser` names its slugs.

The documented statuses are `200`, `401`, `404`, `406` and `500`. The operation has no request body and no role rule, so it has no `400`, `403` or `415`.

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12, C-13, C-14, C-15, C-16, C-17, C-18, C-19.

## External sources

| ID  | Source | Version | Confirms |
|-----|--------|---------|----------|
| E-1 | <https://docs.spring.io/spring-boot/4.0/api/java/org/springframework/boot/webmvc/test/autoconfigure/WebMvcTest.html> | Spring Boot 4.0 API (project uses 4.2.1, same `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`) | `@WebMvcTest` component scan includes beans that implement `WebMvcConfigurer` and `HandlerMethodArgumentResolver`. |
| E-2 | <https://springdoc.org/faq.html> ("How can I hide a parameter from the documentation?", "How can I ignore `@AuthenticationPrincipal` parameter") | springdoc-openapi 3.x (project uses 3.3.0) | `@Parameter(hidden = true)` removes a controller method parameter from the spec. |
| E-3 | `spring-test-7.1.1.jar` (`javap` of `RestTestClient$ResponseSpec`, `ExchangeResult`, `EntityExchangeResult`) | spring-test 7.1.1 (Gradle cache, project dependency) | `ResponseSpec.returnResult(ParameterizedTypeReference<T>)` exists. `ExchangeResult.getResponseHeaders()` and `EntityExchangeResult.getResponseBody()` exist. |

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| Read the user first, then do the access check. | The repository result exists in the method for a different caller. The check first gives a simpler proof for AC-2 with `verifyNoInteractions(userRepository)`. |
| Add `Caller` to `SpringDocUtils.getConfig().addRequestWrapperToIgnore(...)` in `OpenApiConfiguration`. | This changes shared configuration for one parameter. `@Parameter(hidden = true)` is local to the operation and stays in `..api..` (C-3). |
| Add a new `UserNotFound` response component with a `#user-not-found` description. | AC-5 and A-3 limit the diff. The shared `NotFound` component already describes this case. |
| Add `CallerWebMvcConfiguration` to the `@Import` of `UserControllerTest` always. | E-1 states that the slice scans `WebMvcConfigurer` beans. S-9 adds the import only if T-7 fails. |

## Decisions for review

| ID   | Decision | Proposal | Reason |
|------|----------|----------|----------|
| DR-1 | Where the spec names `#user-not-found` (research RQ-1). | Name it in the operation description only. The `404` entry refers to the shared `NotFound` component. | This is the `createUser` pattern. It adds no component, so the diff stays small (AC-5). |
| DR-2 | Title and detail of `user-not-found` (ingest A-1). | Title `User not found`. Detail `The user does not exist.` | The detail does not contain the username. The detail is the same for both `404` cases (C-9). |
| DR-3 | Document `500` on the new operation. The task error table does not list `500`. | Add `@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")`. | `createUser` documents `500`. Every operation can return `500` from `GlobalExceptionHandler`. The ref adds no component. |

## Test plan

| ID   | Test | Location | Type | Proves |
|------|------|----------|------|--------|
| T-1  | `getUser_asOwner_withUsernameInAnyCase_returnsUser`: parameterized with `alice`, `ALICE`, `Alice`. Caller `new Caller("alice", false)`. Stub `findByUsername(username)` with `UserFixtures.aUser().build()`. Assert `new UserResult("alice", "alice@example.com", "Alice")`. | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | unit | AC-2 |
| T-2  | `getUser_asAdmin_returnsAnyUser`: caller `new Caller(AdminFixtures.USERNAME, true)`, username `alice`. Assert the `UserResult` of the fixture. | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | unit | AC-2 |
| T-3  | `getUser_asOtherUser_throwsUserNotFoundAndDoesNotReadRepository`: caller `new Caller("bob", false)`, username `alice`. Assert `isExactlyInstanceOf(UserNotFoundException.class)`. Call `verifyNoInteractions(userRepository)`. | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | unit | AC-2 |
| T-4  | `getUser_withUnknownUsername_throwsUserNotFoundException`: admin caller, username `nobody`, stub `findByUsername("nobody")` with `Optional.empty()`. Assert `isExactlyInstanceOf(UserNotFoundException.class)`. | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | unit | AC-2 |
| T-5  | `getUser_returnsResultWithoutPasswordHash`: owner caller. Assert `result.toString()` does not contain `{bcrypt}fixture-password-hash`. | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | unit | AC-2 |
| T-6  | `getUser_returns200WithUserResponseWithoutPassword`: class default admin. `GET /api/v1/users/alice`. Assert `200`, `application/json`, `username`, `email`, `name`. Assert the body does not contain `password`. | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | slice | AC-3 |
| T-7  | `getUser_asRegularUser_passesCallerAndPathUsernameToService`: `@WithMockUser(username = "alice", roles = "USER")`. `GET /api/v1/users/ALICE`. Assert `200`. Verify `getUser(new Caller("alice", false), "ALICE")`. | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | slice | AC-3, R-1 |
| T-8  | `getUser_whenUserNotFound_returns404UserNotFound`: service throws `new UserNotFoundException()`. Assert `404`, `application/problem+json`, `type` `BASE_URI + "#user-not-found"`, `title`, `status`, `detail`, `instance` `/api/v1/users/alice`. | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | slice | AC-3, C-10 |
| T-9  | `getUser_withoutCredentials_returns401`: `@WithAnonymousUser`. Assert `401`, `application/problem+json`, `type` `about:blank`. Call `verifyNoInteractions(userService)`. | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | slice | AC-3 |
| T-10 | `locationFromCreateUser_resolvesTo200ForAdmin`: admin creates `alice`. Admin calls `GET` on the `Location` header value. Assert `200` and `$.username` `alice`. | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-11 | `user_getsOwnUser`: `alice` calls `GET /api/v1/users/alice`. Assert `200`, `username`, `email`, `name`. Assert the body does not contain `password` or `{bcrypt}`. | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-12 | `user_getsOwnUser_withUsernameInOtherCase`: `alice` calls `GET /api/v1/users/ALICE`. Assert `200` and `$.username` `alice`. | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-13 | `user_askingForOtherUser_gets404SameAsUnknownUsername`: admin creates `alice` and `bob`. `bob` calls `GET` for `alice` and for `nobody`. Assert both `404`. Assert equal `type`, `title`, `detail`. Assert `type` `BASE_URI + "#user-not-found"`. | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-14 | `admin_getsAnyUser`: admin calls `GET /api/v1/users/alice`. Assert `200` and `$.username` `alice`. | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-15 | `adminUsername_returns404ForAdmin`: admin calls `GET /api/v1/users/test-admin`. Assert `404` and `type` `BASE_URI + "#user-not-found"`. | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` (NEW) | integration | AC-4, C-5 |
| T-16 | `getUser_withoutCredentials_returns401`: no `Authorization` header. Assert `401` and `application/problem+json`. | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-17 | The current `OpenApiSpecIntegrationTest`: the committed spec equals the live spec. | `src/test/java/com/pereira_a/sky/common/openapi/OpenApiSpecIntegrationTest.java` | integration | AC-1, AC-5 |
| T-18 | The current `OpenApiConventionsTest` and `ArchitectureTest`: documentation rules and layer rules. | `src/test/java/com/pereira_a/sky/common/openapi/OpenApiConventionsTest.java`, `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | unit | AC-1 |

Generic `406` and wrong credentials stay in `GlobalExceptionHandlerTest` and `AuthenticationIntegrationTest` (C-11, ingest A-2). The endpoint has no role rule, so it has no `403` test.

## Phases and steps

### P-1: Service method and domain error

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Create the branch `feature/T09` from `main`. | git | AC-7, C-18 |
| S-2 | Add the tests T-1 to T-5 to `UserServiceTest`. | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | T-1, T-2, T-3, T-4, T-5 |
| S-3 | Create `UserNotFoundException extends UserException` with `NOT_FOUND`, `user-not-found`, and the DR-2 title and detail. | `src/main/java/com/pereira_a/sky/user/service/UserNotFoundException.java` (NEW) | AC-2, C-2, C-9, DR-2 |
| S-4 | Add `@Transactional(readOnly = true) public UserResult getUser(Caller caller, String username)` to `UserService` with the Approach logic. | `src/main/java/com/pereira_a/sky/user/service/UserService.java` | AC-2, C-4, C-6, C-7, C-8, C-17 |
| S-5 | Change the `UserResult` Javadoc to "A user without the password hash." | `src/main/java/com/pereira_a/sky/user/service/UserResult.java` | AC-2, C-8 |

S-4 details:
- If `!caller.canAccess(username)`, throw `new UserNotFoundException()`.
- Return `userRepository.findByUsername(username).map(...)` to `new UserResult(entity.getUsername(), entity.getEmail(), entity.getName())`.
- Call `.orElseThrow(UserNotFoundException::new)` on the result.
- Add a Javadoc with `@throws UserNotFoundException` for both cases.

**Verify:** Run `./gradlew test --tests "*UserServiceTest"`.
**Expected result:** All tests pass. T-1 to T-5 pass.

### P-2: Controller operation and documentation

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-6 | Add the tests T-6 to T-9 and a `getUser(String username)` request helper to `UserControllerTest`. | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | T-6, T-7, T-8, T-9 |
| S-7 | Add `@GetMapping("/{username}") public UserResponse getUser(Caller caller, String username)` to `UserController`. | `src/main/java/com/pereira_a/sky/user/api/UserController.java` | AC-3, C-6, C-8 |
| S-8 | Add the springdoc annotations from the S-8 details to `getUser`. | `src/main/java/com/pereira_a/sky/user/api/UserController.java` | AC-5, C-3, C-14, DR-1, DR-3 |
| S-9 | If T-7 fails because `Caller` does not resolve, add `CallerWebMvcConfiguration.class` to the `@Import` of `UserControllerTest`. | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | T-7, R-1 |

S-7 details:
- Annotate `caller` with `@Parameter(hidden = true)` (E-2).
- Annotate `username` with `@PathVariable` and `@Parameter(description = "Username of the user, ignoring letter case.", example = "alice")`.
- Return `UserResponse.from(userService.getUser(caller, username))`.

S-8 details:
- `@Operation(operationId = "getUser", summary = "Get a user", description = ...)`.
- The description states these facts:
  - The admin can get any user. A user can get only their own user.
  - The username lookup ignores letter case.
  - An unknown username, the user of a different caller, and the admin username give 404 with type #user-not-found.
- `@ApiResponse(responseCode = "200", description = "The user.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class)))`.
- `@ApiResponse` refs for `401` `Unauthorized`, `404` `NotFound`, `406` `NotAcceptable`, `500` `InternalServerError`.

**Verify:** Run `./gradlew test --tests "*UserControllerTest"`.
**Expected result:** All tests pass. T-6 to T-9 pass.

### P-3: Integration test

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-10 | Create `RetrieveUserIntegrationTest` with the T-10 to T-16 tests and the setup from the S-10 details. | `src/test/java/com/pereira_a/sky/user/api/RetrieveUserIntegrationTest.java` (NEW) | T-10, T-11, T-12, T-13, T-14, T-15, T-16, C-13 |

S-10 details:
- Copy the class annotations, constants, constructor and `@BeforeEach` truncate from `CreateUserIntegrationTest`.
- Add `createUser(String username, String email)`. It posts `CreateUserRequestFixtures.aCreateUserRequest()` with those fields as the admin and expects `201`.
- Add `getUser(String path, String username, String password)`. It returns the `RestTestClient.ResponseSpec` of a `GET` with Basic authentication.
- For T-10, read the `Location` from `returnResult().getResponseHeaders().getLocation()` (E-3).
- For T-13, read each body with `returnResult(new ParameterizedTypeReference<Map<String, Object>>() {}).getResponseBody()` (E-3).
- Use `DEFAULT_PASSWORD` for created users and `AdminFixtures.PASSWORD` for the admin.

**Verify:** Run `./gradlew test --tests "*RetrieveUserIntegrationTest"`.
**Expected result:** All 7 tests pass.

### P-4: Problem catalogue and OpenAPI spec

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-11 | Add the `user-not-found` row, status `404`, with the DR-2 title, to the `problems.md` catalogue in slug order. | `docs/api/problems.md` | AC-6, C-16 |
| S-12 | Run `mise exec -- ./gradlew generateOpenApiDocs`. | `docs/api/openapi.yaml` | AC-5, C-15 |
| S-13 | If `git diff docs/api/openapi.yaml` shows more than the new `/api/v1/users/{username}` path, stop and report. | `docs/api/openapi.yaml` | AC-5 |

S-11 row text for "When it happens": "No user with the username exists, ignoring letter case, or the user belongs to a different caller and the caller is not the admin."

CAUTION: Do not edit `docs/api/openapi.yaml` by hand. Only `generateOpenApiDocs` writes it (C-15).

**Verify:** Run `./gradlew spotlessApply` and then `./gradlew build`.
**Expected result:** Both commands exit 0. T-17 and T-18 pass. `grep user-not-found docs/api/problems.md` shows one row.

### P-5: Commit

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-14 | Commit all changes with the message `feat(user): retrieve user by username`. | all changed files | AC-7, C-18 |

**Verify:** Run `git log -1 --format=%s` and `git branch --show-current`.
**Expected result:** The subject is `feat(user): retrieve user by username`. The branch is `feature/T09`.

The draft PR is the work of the `pear-pr` phase.

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-2 to S-13 | T-17, T-18 |
| AC-2 | S-2, S-3, S-4, S-5 | T-1, T-2, T-3, T-4, T-5 |
| AC-3 | S-6, S-7, S-9 | T-6, T-7, T-8, T-9 |
| AC-4 | S-7, S-10 | T-10, T-11, T-12, T-13, T-14, T-15, T-16 |
| AC-5 | S-7, S-8, S-12, S-13 | T-17 |
| AC-6 | S-11 | grep in the P-4 verify |
| AC-7 | S-1, S-14 | P-5 verify, then `pear-pr` |

## Do not change

| Item | Reason |
|------|--------|
| `SecurityConfiguration` | `GET /api/v1/users/{username}` already falls under `.anyRequest().authenticated()` (C-4, C-7). |
| `OpenApiConfiguration` and the `NotFound` component | A-3 and AC-5: the operation uses the shared component. |
| `Caller`, `CallerArgumentResolver`, `CallerWebMvcConfiguration` | The task uses them as they are (C-6). |
| `UserRepository` | `findByUsername` already ignores letter case. |
| `GlobalExceptionHandler` | It already maps every `ApiException` to a `ProblemDetail` (C-9). |
| `GlobalExceptionHandlerTest`, `AuthenticationIntegrationTest` | Generic behavior does not change (C-11). |
| `src/main/resources/db/migration/`, `docs/decisions/`, `docs/tasks/`, `lombok.config`, `AGENTS.md` | Off-limits paths (C-19). |
| `docs/api/openapi.yaml` by hand | Generated file (C-15). |

## Not planned

| Item | Reason |
|------|--------|
| A `spec_containsGetUserOperation` test in `OpenApiConventionsTest` | `OpenApiSpecIntegrationTest` already fails when the spec does not contain the operation. The task does not ask for it. |
| A shared private `toResult(UserEntity)` method for `createUser` and `getUser` | It changes `createUser`. The task does not ask for a refactor. |
| A change to the `Caller` Javadoc ("used by controllers") | Services now also use `Caller`. The task does not ask for it. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 1 | Review: approved by the user. Feedback verbatim: "All DRs accepted. Approved". DR-1, DR-2 and DR-3 accepted as proposed. |
