---
task_id: T11
phase: plan
version: 2
based_on_ingest_version: 1
based_on_research_version: 1
status: complete
review: approved
phases: 7
steps: 22
decisions_for_review: 5
created_at: 2026-12-22T01:36:39Z
model: claude-opus-5-5
---

# Plan: T11 - Add external project

## Summary

The change adds `POST /api/v1/users/{username}/external-projects` for regular users only. The filter chain gives `403` to the admin. `ExternalProjectService` checks `Caller.isSelf`, gets the internal user id from `UserService`, and saves the row in one transaction. The database constraints decide duplicates, and the service translates their violations into domain errors.

## Approach

The filter chain gets one new `ROLE_USER` rule before `.anyRequest().authenticated()` (C-1). The service does not trust the filter chain alone. It calls `caller.isSelf(username)` first, so the admin and other users get `UserNotFoundException` and nothing is saved (C-2, C-3). `isSelf` checks the `admin` flag and never compares a username with the admin username (C-4, RQ-1).

The external project feature calls a new method `UserService.getUserId(String username)`. It never uses `UserRepository` (C-6). The method throws `UserNotFoundException` for an unknown username, like `deleteUser` (RQ-3). The internal id stays in the service layer (C-5).

The service uses `saveAndFlush` and translates `DataIntegrityViolationException` by the constraint name, as `UserService.translate` does (C-8). The unique constraint gives `ExternalProjectAlreadyExistsException`. The foreign key gives `UserNotFoundException` with the cause. Every other violation goes out unchanged. No migration is necessary (C-8, C-17).

The controller validates the request, calls one service method and maps the result (C-5, C-10). It builds `Location` with `UriComponentsBuilder.encode()`, so the `externalId` is percent-encoded as opaque data (R-3, E-1). The documentation reuses the shared responses in `OpenApiConfiguration`, so the spec diff adds only the operation, two schemas and one tag (C-12, AC-6).

Tests follow the patterns in the repo: Mockito unit tests, `@WebMvcTest` slice tests with the real security configuration, and one HTTP integration test class for the use case (C-13, C-14).

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12, C-13, C-14, C-15, C-16, C-17, C-18, C-19.

## External sources

| ID  | Source | Version | Confirms |
|-----|--------|---------|----------|
| E-1 | `UriComponentsBuilder.encode()` Javadoc in `spring-web-7.1.1-sources.jar` (Gradle cache). Online: <https://docs.spring.io/spring-framework/docs/7.1.x/javadoc-api/org/springframework/web/util/UriComponentsBuilder.html#encode()> | Spring Framework 7.1.1 (project version) | `encode()` on the builder pre-encodes the template. It encodes URI variables "more strictly, by also escaping characters with reserved meaning", so `/` in a variable becomes `%2F`. |
| E-2 | `PathPattern` Javadoc in `spring-web-7.1.1-sources.jar` (Gradle cache) | Spring Framework 7.1.1 | `*` matches zero or more characters within one path segment. `/api/v1/users/*/external-projects` matches one username segment only. |
| E-3 | `ValidationAnnotationsUtils.applyNotBlankConstraint`, `applySizeConstraint` and `ModelResolver` line 942 in `swagger-core-3.0.0-sources.jar` (Gradle cache) | swagger-core 3.0.0 (used by springdoc 3.3.0) | `@NotBlank` sets `minLength: 1`. `@Size` then sets `minLength` to `min()`, so `@Size(max = n)` writes `minLength: 0`. Bean validation runs after `@Schema` members, so `@Schema(minLength)` does not win. |
| E-4 | `AbstractJsonValueAssert.asMap()` and `AbstractJsonContentAssert.doesNotHavePath` in `spring-test-7.1.1-sources.jar` (Gradle cache) | Spring Framework 7.1.1 | `bodyJson().extractingPath("$").asMap()` returns an AssertJ map assert. `containsOnlyKeys` is then available. |

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| Check the caller with `caller.canAccess(username)` in the service. | `canAccess` is true for the admin. The task requires the service to refuse the admin too (C-2). |
| Return `Optional<Long>` from `UserService.getUserId`. | Every caller then repeats `orElseThrow(UserNotFoundException::new)`. `deleteUser` and `getUser` already throw `UserNotFoundException` (RQ-3). |
| Check for a duplicate with `findByUserIdAndExternalId` before the insert. | Two concurrent requests pass the check. ADR-004 lets the database decide the race (C-8, AC-5). |
| Build `Location` with `UriComponentsBuilder.fromPath(...).buildAndExpand(...).encode()`. | `UriComponents.encode()` keeps `/` in a path, so `repo/a` stays two segments (E-1, R-3). |
| Put the `Location` path in `ExternalProjectResult` with the stored username. | The task does not name a username in the result. DR-2 proposes the path value. |

## Decisions for review

| ID   | Decision | Proposal | Reason |
|------|----------|----------|--------|
| DR-1 | Which `@Size` goes on `externalId` and `name`? `@Size(min = 1, ...)` gives `minLength: 1` in the spec, but `""` then gives two `errors` entries for one field (E-3). | Use `@NotBlank @Size(max = 200)` and `@NotBlank @Size(max = 120)`. The spec then shows `minLength: 0`, as for `email` and `name` of `CreateUserRequest` today. The field description states "1 to 200 characters" and "1 to 120 characters". | AC-4 asks for one `errors` entry per invalid field. `@NotBlank` already rejects `""`, so the lower limit stays enforced. |
| DR-2 | Which letter case of the username goes into `Location` (A-2, RQ-2)? | Use the path value as the caller sent it. `POST /api/v1/users/ALICE/...` gives `Location: /api/v1/users/ALICE/external-projects/{externalId}`. | Ingest assumption A-2. Path lookups ignore case (C-18), so the URL identifies the same user. The result record stays without a username. |
| DR-3 | AC-4 asks for slice tests for unknown field, malformed JSON and `415`. ADR-009 says review rejects endpoint tests that repeat this generic behavior (R-1). | Version 2, from the user feedback "DR-3: follow the ADR": do not add the three tests. `GlobalExceptionHandlerTest` keeps the generic tests. AC-4 has a known gap for these three bullets. State the gap in "Notes for reviewers" of the PR. | The user chose ADR-009 and accepted the AC-4 gap in chat. `pear-verify` will report AC-4 as not fully met for these bullets. |
| DR-4 | ADR-007 says "An admin can act on any user", and ADR-006 lets the service accept the admin for `{username}` paths. The task gives the admin `403` for this endpoint. | Follow the task. Do not edit ADR-006 or ADR-007. If the task owner sees a conflict, a new ADR that supersedes the ADR-007 text is separate work. State this in the PR. | ADR-007 also says `403` is for operations that need a role the caller does not have. The task defines this operation as `ROLE_USER` only. Research found no blocker. |
| DR-5 | The plan has 22 steps, more than 20. Split the task? | Continue as one task. | The steps form one endpoint end to end. AC-1, AC-6 and AC-8 need one PR with the regenerated spec. |

## Test plan

| ID   | Test | Location | Type | Proves |
|------|------|----------|------|--------|
| T-1  | `isSelf_withSameUsernameInAnyCase_returnsTrue`, parameterized with `alice`, `ALICE`, `Alice` | `src/test/java/com/pereira_a/sky/common/security/CallerTest.java` | unit | AC-2 |
| T-2  | `isSelf_withAnotherUsername_returnsFalse` | `src/test/java/com/pereira_a/sky/common/security/CallerTest.java` | unit | AC-2 |
| T-3  | `isSelf_asAdmin_returnsFalse`, parameterized with `AdminFixtures.USERNAME`, `alice` | `src/test/java/com/pereira_a/sky/common/security/CallerTest.java` | unit | AC-2 |
| T-4  | `getUserId_withUsernameInAnyCase_returnsId`, parameterized with `alice`, `ALICE`, `Alice` | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | unit | AC-3 |
| T-5  | `getUserId_withUnknownUsername_throwsUserNotFoundException` | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | unit | AC-3 |
| T-6  | `addExternalProject_asOwner_withUsernameInAnyCase_savesAndReturnsProject`, parameterized with `alice`, `ALICE`, `Alice` | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` (NEW) | unit | AC-3 |
| T-7  | `addExternalProject_asOtherUser_throwsUserNotFoundAndSavesNothing` | same file as T-6 | unit | AC-3 |
| T-8  | `addExternalProject_withUnknownUsername_throwsUserNotFoundAndSavesNothing` | same file as T-6 | unit | AC-3 |
| T-9  | `addExternalProject_asAdmin_throwsUserNotFoundAndSavesNothing`, parameterized with `AdminFixtures.USERNAME`, `alice` | same file as T-6 | unit | AC-3 |
| T-10 | `addExternalProject_withUniqueConstraintViolation_throwsExternalProjectAlreadyExists` | same file as T-6 | unit | AC-3 |
| T-11 | `addExternalProject_withForeignKeyViolation_throwsUserNotFound` | same file as T-6 | unit | AC-3 |
| T-12 | `addExternalProject_withOtherConstraintViolation_rethrowsSameException` | same file as T-6 | unit | AC-3 |
| T-13 | `addExternalProject_withViolationWithoutConstraintName_rethrowsSameException` | same file as T-6 | unit | AC-3 |
| T-14 | `addExternalProject_asOwner_returns201WithLocationAndBodyWithoutIds` | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` (NEW) | slice | AC-4 |
| T-15 | `addExternalProject_withReservedCharactersInExternalId_percentEncodesLocation` | same file as T-14 | slice | AC-4, R-3 |
| T-16 | `addExternalProject_passesCallerPathUsernameAndCommandToService` | same file as T-14 | slice | AC-4, C-18 |
| T-17 | `addExternalProject_withPathUsernameInOtherCase_usesPathValueInLocation` | same file as T-14 | slice | AC-4, DR-2 |
| T-18 | `addExternalProject_withInvalidField_returns400WithOneErrorForThatField`, parameterized | same file as T-14 | slice | AC-4, C-10 |
| T-19 | Removed in version 2 (DR-3). Do not add `addExternalProject_withUnknownField_returns400`. | none | none | DR-3 |
| T-20 | Removed in version 2 (DR-3). Do not add `addExternalProject_withMalformedJson_returns400`. | none | none | DR-3 |
| T-21 | `addExternalProject_withoutCredentials_returns401` | same file as T-14 | slice | AC-4 |
| T-22 | `addExternalProject_asAdmin_returns403` | same file as T-14 | slice | AC-4, C-1 |
| T-23 | `addExternalProject_whenUserNotFound_returns404UserNotFound` | same file as T-14 | slice | AC-4, C-3 |
| T-24 | `addExternalProject_whenProjectExists_returns409ExternalProjectAlreadyExists` | same file as T-14 | slice | AC-4, C-11 |
| T-25 | Removed in version 2 (DR-3). Do not add `addExternalProject_withNonJsonBody_returns415`. | none | none | DR-3 |
| T-26 | `user_addsProjectToOwnUser_storesRowWithUserId` | `src/test/java/com/pereira_a/sky/externalproject/api/AddExternalProjectIntegrationTest.java` (NEW) | integration | AC-5 |
| T-27 | `admin_gets403_andNothingIsSaved`, parameterized with `alice`, `nobody`, `AdminFixtures.USERNAME` | same file as T-26 | integration | AC-5, C-1 |
| T-28 | `sameExternalIdTwice_returns201Then409` | same file as T-26 | integration | AC-5, C-8 |
| T-29 | `twoUsers_canAddSameExternalId` | same file as T-26 | integration | AC-5, C-9 |
| T-30 | `externalIdDifferingOnlyInCase_isDifferentProject` | same file as T-26 | integration | AC-5, C-9 |
| T-31 | `user_addingToOtherUser_gets404SameAsUnknownUsername_andNothingIsSaved` | same file as T-26 | integration | AC-5, C-3 |
| T-32 | `addExternalProject_withoutCredentials_returns401_andNothingIsSaved` | same file as T-26 | integration | AC-5 |
| T-33 | `concurrentRequests_withSameUserAndExternalId_returnOne201AndOne409` | same file as T-26 | integration | AC-5, C-8, R-9 |
| T-34 | The current `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest` in `./gradlew build` | `src/test/java/com/pereira_a/sky/ArchitectureTest.java`, `src/test/java/com/pereira_a/sky/common/openapi/` | architecture, contract | AC-1, AC-6 |

### Test details

**Common data.** `AddExternalProjectRequestFixtures.anAddExternalProjectRequest()` gives `externalId` `sky-project` and `name` `Sky project`. `BASE_URI` is `https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md`, as in `UserControllerTest`.

**T-1:** `new Caller("alice", false).isSelf(username)` is true.

**T-2:** `new Caller("alice", false).isSelf("bob")` is false.

**T-3:** `new Caller(AdminFixtures.USERNAME, true).isSelf(username)` is false. Use `@ValueSource(strings = {AdminFixtures.USERNAME, "alice"})`.

**T-4:** Stub `userRepository.findByUsername(username)` to return `UserFixtures.aUser().withId(7L).build()`. Assert that `userService.getUserId(username)` is `7L`.

**T-5:** Stub `userRepository.findByUsername("nobody")` to return `Optional.empty()`. Assert that `getUserId("nobody")` throws exactly `UserNotFoundException`.

**ExternalProjectServiceTest setup:** `@ExtendWith(MockitoExtension.class)`. `@Mock ExternalProjectRepository externalProjectRepository` and `@Mock UserService userService`. In `@BeforeEach`, build `new ExternalProjectService(externalProjectRepository, userService)`. Copy the `violation(String constraintName)` helper from `UserServiceTest`.

**T-6:** Caller `new Caller("alice", false)`. Stub `userService.getUserId(username)` to return `7L`. Stub `externalProjectRepository.saveAndFlush(any(ExternalProjectEntity.class))` to return its argument. Call with the fixture command. Capture the saved entity:
- `getUserId()` is `7L`, `getExternalId()` is `sky-project`, `getName()` is `Sky project`
- the result equals `new ExternalProjectResult("sky-project", "Sky project")`

**T-7:** Caller `new Caller("bob", false)`, username `alice`. Assert exactly `UserNotFoundException`. Call `verifyNoInteractions(userService, externalProjectRepository)`.

**T-8:** Caller `new Caller("nobody", false)`, username `nobody`. Stub `userService.getUserId("nobody")` to throw `new UserNotFoundException()`. Assert exactly `UserNotFoundException`. Call `verifyNoInteractions(externalProjectRepository)`.

**T-9:** Caller `new Caller(AdminFixtures.USERNAME, true)`. Assert exactly `UserNotFoundException`. Call `verifyNoInteractions(userService, externalProjectRepository)`.

**T-10 to T-13:** Caller `new Caller("alice", false)`, username `alice`. Stub `userService.getUserId("alice")` to return `7L`. Stub `saveAndFlush` to throw the violation:
- T-10: `violation("uk_tb_user_external_project_user_id_external_id")`. Assert `ExternalProjectAlreadyExistsException` with `getCause()` same as the violation.
- T-11: `violation("fk_tb_user_external_project_tb_user")`. Assert `UserNotFoundException` with `getCause()` same as the violation.
- T-12: `violation("other_constraint")`. Assert that the thrown exception is the same violation.
- T-13: `new DataIntegrityViolationException("other")`. Assert that the thrown exception is the same violation.

**ExternalProjectControllerTest setup:** Copy the class annotations of `UserControllerTest`, with two changes:
- `@WebMvcTest(ExternalProjectController.class)`
- `@WithMockUser(username = "alice", roles = "USER")` on the class

Add `@MockitoBean ExternalProjectService externalProjectService`. Set `PROJECTS_PATH` to `/api/v1/users/alice/external-projects`. Add the helper `postProject(String path, MediaType contentType, String body)`. It returns `mvc.post().uri(path).contentType(contentType).content(body)`.

**T-14:** Stub `addExternalProject(any(), any(), any())` to return `new ExternalProjectResult("sky-project", "Sky project")`. Post the fixture JSON. Assert:
- status `201` and content type `application/json`
- header `Location` is `/api/v1/users/alice/external-projects/sky-project`
- `$.externalId` is `sky-project` and `$.name` is `Sky project`
- `bodyJson().extractingPath("$").asMap().containsOnlyKeys("externalId", "name")` (E-4)

**T-15:** Stub the service to return `new ExternalProjectResult("repo/a b", "Sky project")`. Post the fixture with `externalId` `repo/a b`. Assert status `201` and header `Location` `/api/v1/users/alice/external-projects/repo%2Fa%20b`.

**T-16:** Post the fixture JSON to `/api/v1/users/ALICE/external-projects`. Verify `addExternalProject(new Caller("alice", false), "ALICE", fixture.toCommand())`.

**T-17:** Stub the service with `any()` arguments. Post to `/api/v1/users/ALICE/external-projects`. Assert header `Location` `/api/v1/users/ALICE/external-projects/sky-project`.

**T-18:** Arguments: `externalId` with `null`, `""`, `"   "`, `"a".repeat(201)`. `name` with `null`, `""`, `"   "`, `"a".repeat(121)`. A `null` value removes the field with `without(field)`. Assert:
- status `400`, content type `application/problem+json`, `$.type` `about:blank`
- `$.instance` is `PROJECTS_PATH`
- `$.errors` has size 1, and `$.errors[0].field` is the field
- `verifyNoInteractions(externalProjectService)`

**T-19:** Removed in version 2 (DR-3).

**T-20:** Removed in version 2 (DR-3).

**T-21:** Use `@WithAnonymousUser`. Assert status `401`, content type `application/problem+json`, `$.type` `about:blank`. Call `verifyNoInteractions(externalProjectService)`.

**T-22:** Use `@WithMockUser(username = AdminFixtures.USERNAME, roles = "ADMIN")`. Assert status `403`, content type `application/problem+json`, `$.type` `about:blank`, `$.status` `403`, `$.instance` `PROJECTS_PATH`. Call `verifyNoInteractions(externalProjectService)`.

**T-23:** Stub the service to throw `new UserNotFoundException()`. Assert:
- status `404`, content type `application/problem+json`
- `$.type` is `BASE_URI + "#user-not-found"`, `$.title` is `User not found`
- `$.detail` is `The user does not exist.`, `$.instance` is `PROJECTS_PATH`

**T-24:** Stub the service to throw `new ExternalProjectAlreadyExistsException()`. Assert:
- status `409`, content type `application/problem+json`
- `$.type` is `BASE_URI + "#external-project-already-exists"`
- `$.title` is `External project already exists`
- `$.detail` is `The user already has an external project with this external id.`
- `$.instance` is `PROJECTS_PATH`

**T-25:** Removed in version 2 (DR-3).

**AddExternalProjectIntegrationTest setup:** Copy the class annotations, constructor and `setUp()` of `CreateUserIntegrationTest`. The `truncate ... cascade` also empties `tb_user_external_project`. Add these private helpers:
- `createUser(String username, String email)`: copy it from `RetrieveUserIntegrationTest`.
- `addProject(String pathUsername, String username, String password, String json)`: post to `/api/v1/users/{pathUsername}/external-projects` with Basic authentication and `application/json`. It returns the `ResponseSpec`.
- `userId(String username)`: `select id from tb_user where username = :username`, `.query(Long.class).single()`.
- `countExternalProjects()`: `select count(*) from tb_user_external_project`, `.query(Long.class).single()`.

All users have the password `correct-horse-battery` (`DEFAULT_PASSWORD`).

**T-26:** Create `alice`. As `alice`, add the fixture to `alice`. Assert `201`, `$.externalId` `sky-project` and `$.name` `Sky project`. Assert that `select user_id from tb_user_external_project where external_id = 'sky-project'` equals `userId("alice")`.

**T-27:** Create `alice`. As the admin, add the fixture to the parameter username. Assert `403` with `$.type` `about:blank`. Assert that `countExternalProjects()` is 0.

**T-28:** Create `alice`. As `alice`, add the fixture two times. Assert `201`, then `409` with `$.type` `BASE_URI + "#external-project-already-exists"`.

**T-29:** Create `alice` and `bob`. Each user adds the fixture to their own user. Assert `201` two times. Assert that `countExternalProjects()` is 2.

**T-30:** Create `alice`. As `alice`, add `externalId` `sky-project`, then `SKY-PROJECT`. Assert `201` two times. Assert that `countExternalProjects()` is 2.

**T-31:** Create `alice` and `bob`. As `bob`, add the fixture to `alice`, then to `nobody`. Read both bodies with `ParameterizedTypeReference<Map<String, Object>>`. Assert:
- both statuses are `404`
- `type` is `BASE_URI + "#user-not-found"`
- `type`, `title` and `detail` are equal in the two bodies
- `countExternalProjects()` is 0

**T-32:** Create `alice`. Post the fixture to `alice` with no credentials. Assert `401` with content type `application/problem+json`. Assert that `countExternalProjects()` is 0.

**T-33:** Create `alice`. Use the `CountDownLatch` and two futures of `CreateUserIntegrationTest.concurrentRequests_withSameUsername_returnOne201AndOne409`. Both futures add the fixture as `alice`. Assert that the statuses are 201 and 409 in any order.

## Phases and steps

### P-1: Start the feature branch

CAUTION: Do not add `.pi-token-usage.json` to a commit. It is an untracked local file.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Create the branch `feature/T11` from `main`. | none | AC-8, C-19 |

**Verify:** Run `git branch --show-current`.
**Expected result:** The output is `feature/T11`.

### P-2: Add `Caller.isSelf`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-2 | Add the tests T-1, T-2 and T-3 to `CallerTest`, as in "Test details". | `src/test/java/com/pereira_a/sky/common/security/CallerTest.java` | T-1, T-2, T-3, AC-2 |
| S-3 | Add the method `isSelf(String username)` to `Caller`, as in "Step details". | `src/main/java/com/pereira_a/sky/common/security/Caller.java` | AC-2, C-4 |

**Step details (S-3):**

```java
/**
 * Returns {@code true} when this caller is not an admin and the username matches this caller's
 * username, ignoring case.
 */
public boolean isSelf(String username) {
    return !admin && this.username.equalsIgnoreCase(username);
}
```

**Verify:** Run `./gradlew test --tests "*CallerTest"`.
**Expected result:** All tests pass, also T-1 to T-3.
**Commit message:** `feat(security): add Caller.isSelf for own-user checks`

### P-3: Add `UserService.getUserId`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-4 | Add the tests T-4 and T-5 to `UserServiceTest`, as in "Test details". | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | T-4, T-5, AC-3 |
| S-5 | Add the constructor `UserNotFoundException(Throwable cause)` with the same status, slug, title and detail. | `src/main/java/com/pereira_a/sky/user/service/UserNotFoundException.java` | AC-3, C-3, C-8 |
| S-6 | Add the method `getUserId(String username)` to `UserService` after `getUser`, as in "Step details". | `src/main/java/com/pereira_a/sky/user/service/UserService.java` | AC-3, C-2, C-5, C-6, C-18 |

**Step details (S-5):**

```java
public UserNotFoundException(Throwable cause) {
    super(STATUS, SLUG, TITLE, DETAIL, cause);
}
```

**Step details (S-6):**

```java
/**
 * Returns the internal id of a user, for other services. The id never leaves the service layer.
 *
 * @throws UserNotFoundException when no user has the username, ignoring letter case
 */
@Transactional(readOnly = true)
public long getUserId(String username) {
    return userRepository
            .findByUsername(username)
            .map(UserEntity::getId)
            .orElseThrow(UserNotFoundException::new);
}
```

**Verify:** Run `./gradlew test --tests "*UserServiceTest"`.
**Expected result:** All tests pass, also T-4 and T-5.
**Commit message:** `feat(user): look up the internal id of a user by username`

### P-4: Add `ExternalProjectService`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-7 | Create the classes `ExternalProjectException` and `ExternalProjectAlreadyExistsException`, as in "Step details". | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectException.java` (NEW), `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectAlreadyExistsException.java` (NEW) | AC-3, C-7, C-11 |
| S-8 | Create the records `AddExternalProjectCommand` and `ExternalProjectResult`, as in "Step details". | `src/main/java/com/pereira_a/sky/externalproject/service/AddExternalProjectCommand.java` (NEW), `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectResult.java` (NEW) | AC-3, C-5 |
| S-9 | Create the fixture `AddExternalProjectRequestFixtures`, as in "Step details". | `src/test/java/com/pereira_a/sky/fixtures/AddExternalProjectRequestFixtures.java` (NEW) | T-6, T-14, T-26, C-13 |
| S-10 | Create `ExternalProjectServiceTest` with the tests T-6 to T-13, as in "Test details". | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` (NEW) | T-6 to T-13, AC-3 |
| S-11 | Create the class `ExternalProjectService`, as in "Step details". | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java` (NEW) | AC-3, C-2, C-5, C-6, C-8, C-9 |

**Step details (S-7):** Copy the structure of `UserException` and `EmailAlreadyRegisteredException`.
- `ExternalProjectException`: `public abstract class ExternalProjectException extends ApiException`, with the two protected constructors of `UserException`. Javadoc: "Base exception for domain errors of the external project feature."
- `ExternalProjectAlreadyExistsException extends ExternalProjectException`, with a no-argument constructor and a `Throwable cause` constructor. Javadoc: "The user already has an external project with the same external id."
  - `STATUS` is `HttpStatus.CONFLICT`
  - `SLUG` is `external-project-already-exists`
  - `TITLE` is `External project already exists`
  - `DETAIL` is `The user already has an external project with this external id.`

**Step details (S-8):**

```java
/**
 * Input for {@link ExternalProjectService#addExternalProject}.
 */
public record AddExternalProjectCommand(String externalId, String name) {}
```

```java
/**
 * An external project of a user, without the internal id and the user id.
 */
public record ExternalProjectResult(String externalId, String name) {}
```

**Step details (S-9):** Copy the structure of `CreateUserRequestFixtures`.
- The constructor puts `externalId` `sky-project` and `name` `Sky project`.
- The factory method is `anAddExternalProjectRequest()`.
- Keep `with`, `without` and `toJson`.
- `toCommand()` returns `new AddExternalProjectCommand((String) fields.get("externalId"), (String) fields.get("name"))`.

**Step details (S-11):** Copy the `translate` loop of `UserService`. Replace only the two constraint checks.

```java
/**
 * Adds external projects to users.
 */
@Service
@RequiredArgsConstructor
public class ExternalProjectService {

    private static final String USER_EXTERNAL_ID_CONSTRAINT = "uk_tb_user_external_project_user_id_external_id";
    private static final String USER_FOREIGN_KEY = "fk_tb_user_external_project_tb_user";

    private final ExternalProjectRepository externalProjectRepository;
    private final UserService userService;

    /**
     * Adds an external project to the caller's own user. The database decides duplicates.
     *
     * @throws UserNotFoundException when the caller is the admin or another user, or when no user
     *     has the username
     * @throws ExternalProjectAlreadyExistsException when the user already has a project with the
     *     external id
     */
    @Transactional
    public ExternalProjectResult addExternalProject(
            Caller caller, String username, AddExternalProjectCommand command) {
        if (!caller.isSelf(username)) {
            throw new UserNotFoundException();
        }
        long userId = userService.getUserId(username);
        ExternalProjectEntity entity = new ExternalProjectEntity(userId, command.externalId(), command.name());
        try {
            ExternalProjectEntity saved = externalProjectRepository.saveAndFlush(entity);
            return new ExternalProjectResult(saved.getExternalId(), saved.getName());
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex);
        }
    }

    // translate(DataIntegrityViolationException ex):
    //   USER_EXTERNAL_ID_CONSTRAINT -> new ExternalProjectAlreadyExistsException(ex)
    //   USER_FOREIGN_KEY            -> new UserNotFoundException(ex)
    //   any other name, or no name  -> ex
}
```

**Verify:** Run `./gradlew test --tests "*ExternalProjectServiceTest" --tests "*ArchitectureTest"`.
**Expected result:** All tests pass, also T-6 to T-13. `ArchitectureTest` passes with the new `externalproject.service` to `user.service` dependency.
**Commit message:** `feat(externalproject): add the service to add an external project`

### P-5: Add the endpoint and the filter-chain rule

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-12 | Create the records `AddExternalProjectRequest` and `ExternalProjectResponse`, as in "Step details". | `src/main/java/com/pereira_a/sky/externalproject/api/AddExternalProjectRequest.java` (NEW), `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectResponse.java` (NEW) | AC-4, AC-6, C-5, C-10, C-12, DR-1 |
| S-13 | Create `ExternalProjectControllerTest` with the tests T-14 to T-18 and T-21 to T-24 (DR-3). | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` (NEW) | T-14 to T-18, T-21 to T-24, AC-4, DR-3 |

CAUTION: Put the new rule before `.anyRequest().authenticated()`. A rule after it never applies.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-14 | In `securityFilterChain`, add `.requestMatchers(HttpMethod.POST, "/api/v1/users/*/external-projects").hasRole("USER")` after the `DELETE` rule. | `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` | AC-4, AC-5, C-1, E-2 |
| S-15 | Create the class `ExternalProjectController` with its documentation annotations, as in "Step details". | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java` (NEW) | AC-4, AC-6, C-5, C-7, C-12, C-18, DR-2, E-1 |

**Step details (S-12):**

```java
/**
 * Request body of {@code POST /api/v1/users/{username}/external-projects}.
 */
@Schema(description = "Data for a new external project.")
public record AddExternalProjectRequest(
        @Schema(
                description = "Identifier of the project in the external system, 1 to 200 characters and not"
                        + " blank. It is unique per user and compared with letter case.",
                example = "sky-project")
        @NotBlank
        @Size(max = 200)
        String externalId,

        @Schema(description = "Name of the project, 1 to 120 characters and not blank.", example = "Sky project")
        @NotBlank
        @Size(max = 120)
        String name) {

    public AddExternalProjectCommand toCommand() {
        return new AddExternalProjectCommand(externalId, name);
    }
}
```

```java
/**
 * Response body of the external project endpoints. It never contains the internal id or the user id.
 */
@Schema(description = "An external project of a user.")
public record ExternalProjectResponse(
        @Schema(description = "Identifier of the project in the external system. It is unique per user.",
                example = "sky-project")
        String externalId,

        @Schema(description = "Name of the project.", example = "Sky project")
        String name) {

    public static ExternalProjectResponse from(ExternalProjectResult result) {
        return new ExternalProjectResponse(result.externalId(), result.name());
    }
}
```

**Step details (S-15):**

```java
@RestController
@RequestMapping("/api/v1/users/{username}/external-projects")
@RequiredArgsConstructor
@Tag(
        name = "External projects",
        description = "External projects of a user. A user adds external projects to their own user. The"
                + " externalId identifies a project of a user.")
public class ExternalProjectController {

    private final ExternalProjectService externalProjectService;

    @Operation(operationId = "addExternalProject", summary = "Add an external project", description = """
                    Only a user can call this operation, and only for their own user. The admin gets 403 for any
                    username. The username lookup ignores letter case. The externalId is unique per user and is
                    compared with letter case. Another user, an unknown username and the admin username give 404
                    with type #user-not-found. An externalId that the user already has gives 409 with type
                    #external-project-already-exists.
                    """)
    @ApiResponse(
            responseCode = "201",
            description = "The external project was added.",
            headers = @Header(name = "Location", description = "URL of the added external project."),
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ExternalProjectResponse.class)))
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "406", ref = "#/components/responses/NotAcceptable")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "415", ref = "#/components/responses/UnsupportedMediaType")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    @PostMapping
    public ResponseEntity<ExternalProjectResponse> addExternalProject(
            @Parameter(hidden = true) Caller caller,
            @PathVariable
                    @Parameter(
                            description = "Username of the user, ignoring letter case. It must be the username of"
                                    + " the caller.",
                            example = "alice")
                    String username,
            @Valid @RequestBody AddExternalProjectRequest request) {
        ExternalProjectResult result =
                externalProjectService.addExternalProject(caller, username, request.toCommand());
        URI location = UriComponentsBuilder.fromPath("/api/v1/users/{username}/external-projects/{externalId}")
                .encode()
                .buildAndExpand(username, result.externalId())
                .toUri();
        return ResponseEntity.created(location).body(ExternalProjectResponse.from(result));
    }
}
```

**Verify:** Run `./gradlew test --tests "*ExternalProjectControllerTest" --tests "*UserControllerTest" --tests "*ArchitectureTest"`.
**Expected result:** All tests pass, also T-14 to T-18 and T-21 to T-24. The `UserControllerTest` role tests still pass.
**Commit message:** `feat(externalproject): add external project endpoint and access rule`

### P-6: Add `AddExternalProjectIntegrationTest`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-16 | Create `AddExternalProjectIntegrationTest` with the setup, helpers and tests T-26 to T-33 from "Test details". | `src/test/java/com/pereira_a/sky/externalproject/api/AddExternalProjectIntegrationTest.java` (NEW) | T-26 to T-33, AC-5, C-14 |

**Verify:** Run `./gradlew test --tests "*AddExternalProjectIntegrationTest"`. Docker must run.
**Expected result:** All tests pass, T-26 to T-33.
**Commit message:** `test(externalproject): add the add external project integration test`

### P-7: Update the docs, regenerate the spec and run the gate

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-17 | Add the `external-project-already-exists` row after the `email-already-registered` row, as in "Step details". | `docs/api/problems.md` | AC-7, C-11 |
| S-18 | Run `mise exec -- ./gradlew generateOpenApiDocs` to regenerate the spec. Docker must run. | `docs/api/openapi.yaml` | AC-6, C-12 |
| S-19 | Run `git diff docs/api/openapi.yaml`. Make sure that the diff has only the changes in "Step details". | `docs/api/openapi.yaml` | AC-6 |
| S-20 | If the diff changes other operations or components, stop and report the difference to the user. | `docs/api/openapi.yaml` | AC-6 |
| S-21 | Run `./gradlew spotlessApply`. | all changed Java files | AC-1, C-15 |
| S-22 | Run `git diff --name-only main` and compare the list with the files of this plan. | none | AC-1 |

**Step details (S-17):**

```markdown
| `external-project-already-exists` | 409 | External project already exists | The user already has an external project with the same `externalId`. The comparison uses letter case. |
```

**Step details (S-19):** The diff contains only:
- the tag `External projects` with its description
- the path `/api/v1/users/{username}/external-projects` with the `post` operation `addExternalProject`
- the schemas `AddExternalProjectRequest` and `ExternalProjectResponse`

**Verify:** Run `./gradlew spotlessCheck`, then `./gradlew build`.
**Expected result:** Both commands exit 0. The build runs T-34 (`ArchitectureTest`, `OpenApiSpecIntegrationTest`, `OpenApiConventionsTest`) and all other tests.
**Commit message:** `docs(externalproject): regenerate spec and add the problem entry`

The draft PR is the work of `pear-pr`. This plan does not open it. The PR notes state DR-3, with the AC-4 gap, and DR-4.

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-18, S-21, S-22 | T-34 |
| AC-2 | S-2, S-3 | T-1, T-2, T-3 |
| AC-3 | S-4, S-5, S-6, S-7, S-8, S-9, S-10, S-11 | T-4 to T-13 |
| AC-4 | S-12, S-13, S-14, S-15 | T-14 to T-18, T-21 to T-24. Known gap (DR-3): no slice tests for unknown field, malformed JSON and `415`. |
| AC-5 | S-14, S-16 | T-26 to T-33 |
| AC-6 | S-12, S-15, S-18, S-19, S-20 | T-34 |
| AC-7 | S-17 | none (documentation check) |
| AC-8 | S-1, the phase commit messages | none (delivery check, the draft PR comes from `pear-pr`) |

## Do not change

| Item | Reason |
|------|--------|
| `src/main/resources/db/migration/` | C-8, C-17: the table and the named constraints exist. Applied migrations are immutable. |
| `docs/decisions/`, `docs/tasks/`, `AGENTS.md`, `lombok.config`, `gradle/wrapper/` | Off-limits paths in `AGENTS.md`. DR-4 does not edit ADR-006 or ADR-007. |
| `docs/api/openapi.yaml` by hand | C-12: only `generateOpenApiDocs` writes this file. |
| `Caller.canAccess`, `UserService.getUser`, `UserService.deleteUser`, `UserService.createUser` | T08 to T10 behavior. The task does not change them. |
| The current rules in `SecurityConfiguration` | C-1: only the new `POST` rule is added. |
| `GlobalExceptionHandler`, `OpenApiConfiguration`, `ProblemDetailResponseWriter` | C-11, C-12: the plan reuses the advice and the shared responses unchanged. |
| `ExternalProjectEntity`, `ExternalProjectRepository` | The current constructor and `saveAndFlush` are sufficient. |
| The `user-not-found` row in `docs/api/problems.md` | C-3: the endpoint reuses the problem unchanged. |
| `GlobalExceptionHandlerTest`, `AuthenticationIntegrationTest` | ADR-009: generic behavior stays tested in one place. |
| `.pi-token-usage.json` | Untracked local file. Do not commit it. |

## Not planned

| Item | Reason |
|------|--------|
| `GET /api/v1/users/{username}/external-projects/{externalId}` for the `Location` URL | Out of scope in the task. T12 lists projects. |
| Slice tests for the accepted limits, 200 and 120 characters | No AC asks for them. T-18 tests the rejected values. |
| A test `spec_containsAddExternalProjectOperation` in `OpenApiConventionsTest` | `OpenApiSpecIntegrationTest` already fails if the spec misses the operation. No AC asks for it. |
| A new ADR that supersedes the admin text of ADR-007 | DR-4. The task owner decides. |
| A JaCoCo coverage floor in `build.gradle.kts` | R-8. It is outside the scope of T11. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 2 | User feedback, verbatim: "DR-3: follow the ADR. Everything else LGTM and approved". On the AC-4 conflict, the user chose "Drop tests, accept AC-4 gap". Changed DR-3, removed T-19, T-20 and T-25, and changed S-13, the P-5 expected result, the PR note and the AC-4 traceability row. No other change. Set `review: pending`. |
| 2 | User approved the plan in chat ("approved"). Set `review: approved`. No other change. |
