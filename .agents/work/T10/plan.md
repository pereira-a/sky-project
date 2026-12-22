---
task_id: T10
phase: plan
version: 1
based_on_ingest_version: 1
based_on_research_version: 2
status: complete
review: approved
phases: 6
steps: 17
decisions_for_review: 2
created_at: 2026-12-22T00:40:43Z
model: claude-opus-5-5
---

# Plan: T10 - Delete user

## Summary

The change adds `DELETE /api/v1/users/{username}` for the admin only. The filter chain in `common.security` rejects every other caller with `403`. `UserService.deleteUser` finds the user, ignoring letter case, and deletes the row in one transaction. The database cascade deletes the external projects of the user.

## Approach

The plan adds one filter-chain rule before `.anyRequest()`. The first matching rule wins, so the new rule must come before the catch-all rule (R-2, E-1). The controller calls one service method and returns `204` with no body. The service reuses `UserRepository.findByUsername` and `UserNotFoundException` from T09. It takes no `Caller` and never compares a username with the admin username.

The database deletes the external projects through `fk_tb_user_external_project_tb_user`. The plan adds no migration and no JPA association. The OpenAPI documentation reuses the existing shared responses, so the spec diff adds only the new operation (A-1).

Tests follow the existing patterns: Mockito unit tests in `UserServiceTest`, `@WebMvcTest` slice tests in `UserControllerTest`, and one HTTP integration test class per use case. The integration test adds external project rows with `JdbcClient` SQL, because no external project API exists (R-3).

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12, C-13, C-14, C-15, C-16, C-17, C-18, C-19, C-20.

## External sources

| ID  | Source | Version | Confirms |
|-----|--------|---------|----------|
| E-1 | <https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html> | Spring Security 7 (reference for Spring Boot 4.2) | `authorizeHttpRequests` applies only the first matching rule, in the declared order. A `/**` pattern matches the path and all paths below it. `requestMatchers(HttpMethod, String...)` limits a rule to one HTTP method. |
| E-2 | <https://springdoc.org/faq.html> ("How can I return an empty content as response?") | springdoc-openapi 3.x (project uses 3.3.0) | `@ApiResponse(..., content = @Content)` documents a response with no content. |
| E-3 | <https://docs.spring.io/spring-framework/reference/data-access/jdbc/core.html> (`JdbcClient` section) | Spring Framework 7.1 | `jdbcClient.sql(...).param(name, value).update()` runs an insert. `.query(Long.class).single()` returns one value. |
| E-4 | <https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/test/web/servlet/client/RestTestClient.BodyContentSpec.html> | Spring Framework 7.1.1 | `RestTestClient` `expectBody().isEmpty()` asserts that the response body is empty. |

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| Add a bulk JPQL `@Modifying` delete query to `UserRepository` that returns the row count. | It needs a new repository method. `findByUsername` plus `delete(entity)` reuses the tested case-insensitive lookup and the `getUser` pattern (C-9). |
| Use the matcher `/api/v1/users/*` for the `DELETE` rule. | The task names `DELETE /api/v1/users/**`. Both patterns match `/api/v1/users/{username}` (E-1). |
| Return `void` with `@ResponseStatus(HttpStatus.NO_CONTENT)`. | The controller already uses `ResponseEntity` for `createUser`. `ResponseEntity.noContent().build()` keeps the same style. |
| Add external project rows through `ExternalProjectRepository` and `ExternalProjectFixtures`. | The `user.api` test then depends on `externalproject.persistence`. `RetrieveUserIntegrationTest` already uses `JdbcClient`, and plain SQL keeps the test independent (C-14, E-3). |

## Decisions for review

| ID   | Decision | Proposal | Reason |
|------|----------|----------|--------|
| DR-1 | Change the `user-not-found` row in `docs/api/problems.md` for delete (RQ-2)? | Keep the row unchanged. | The row says "No user with the username exists, ignoring letter case". This text also covers delete, a repeated delete and the admin username. The ingest reuses the problem unchanged. |
| DR-2 | Which statuses does the `deleteUser` operation document? | Document `204`, `401`, `403`, `404` and `500`. Do not document `406`. | The task table lists `401`, `403` and `404`. A `204` response has no body, so content negotiation does not give `406`. `GlobalExceptionHandlerTest` tests `406` for the whole API. |

## Test plan

| ID   | Test | Location | Type | Proves |
|------|------|----------|------|--------|
| T-1  | `deleteUser_withUsernameInAnyCase_deletesUser`, parameterized with `alice`, `ALICE`, `Alice` | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | unit | AC-2 |
| T-2  | `deleteUser_withUnknownUsername_throwsUserNotFoundAndDeletesNothing` | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | unit | AC-2 |
| T-3  | `deleteUser_asAdmin_returns204WithEmptyBody` | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | slice | AC-3 |
| T-4  | `deleteUser_passesPathUsernameToService` | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | slice | AC-3 |
| T-5  | `deleteUser_whenUserNotFound_returns404UserNotFound` | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | slice | AC-3 |
| T-6  | `deleteUser_withoutCredentials_returns401` | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | slice | AC-3 |
| T-7  | `deleteUser_asRegularUser_returns403` | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | slice | AC-3 |
| T-8  | `admin_deletesUser_andLaterGetReturns404` | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-9  | `deletedUser_credentialsGet401` | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-10 | `deleteUser_removesOwnExternalProjects_andKeepsOtherUsersProjects` | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-11 | `regularUser_gets403_andNoUserIsDeleted`, parameterized with `alice`, `bob`, `nobody` | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-12 | `deleteSameUserTwice_returns204Then404` | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-13 | `adminUsername_returns404` | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-14 | `deleteUser_withoutCredentials_returns401_andDeletesNothing` | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | integration | AC-4 |
| T-15 | Existing `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest` in `./gradlew build` | `src/test/java/com/pereira_a/sky/ArchitectureTest.java`, `src/test/java/com/pereira_a/sky/common/openapi/` | architecture, contract | AC-1, AC-5 |

### Test details

**T-1:** Stub `userRepository.findByUsername(username)` to return `UserFixtures.aUser().build()`. Call `userService.deleteUser(username)`. Verify `userRepository.delete(entity)` with the same entity instance.

**T-2:** Stub `userRepository.findByUsername("nobody")` to return `Optional.empty()`. Assert that `deleteUser("nobody")` throws exactly `UserNotFoundException`. Verify `userRepository.delete(any(UserEntity.class))` with `never()`.

**T-3:** As the class-default admin, send `DELETE /api/v1/users/alice`. Assert status `204` and `result.bodyText().isEmpty()`.

**T-4:** Send `DELETE /api/v1/users/ALICE`. Assert status `204`. Verify `userService.deleteUser("ALICE")`.

**T-5:** Stub `doThrow(new UserNotFoundException()).when(userService).deleteUser(any())`. Send `DELETE /api/v1/users/alice`. Assert the same body values as `getUser_whenUserNotFound_returns404UserNotFound`:
- status `404` and content type `application/problem+json`
- `$.type` is `BASE_URI + "#user-not-found"`
- `$.title` is `User not found`, `$.status` is `404`
- `$.detail` is `The user does not exist.`
- `$.instance` is `/api/v1/users/alice`

**T-6:** Use `@WithAnonymousUser`. Assert status `401`, content type `application/problem+json` and `$.type` `about:blank`. Call `verifyNoInteractions(userService)`.

**T-7:** Use `@WithMockUser(username = "bob", roles = "USER")`. Assert status `403`, content type `application/problem+json`, `$.type` `about:blank`, `$.status` `403` and `$.instance` `/api/v1/users/alice`. Call `verifyNoInteractions(userService)`.

**T-8:** Create `alice`. As the admin, delete `alice` and assert `204` with `expectBody().isEmpty()`. As the admin, get `/api/v1/users/alice` and assert `404` with `$.type` `BASE_URI + "#user-not-found"`.

**T-9:** Create `alice`. As the admin, delete `alice`. Get `/api/v1/users/alice` with the credentials of `alice` and assert `401`.

**T-10:** Create `alice` and `bob`. Add the external projects `project-1` and `project-2` for `alice`, and `project-1` for `bob`. Read the id of `alice` before the delete. As the admin, delete `alice`. Assert that `tb_user_external_project` has 0 rows for the id of `alice` and 1 row for `bob`.

**T-11:** Create `alice` and `bob`. As `alice`, delete `/api/v1/users/{target}`. Assert `403` with `$.type` `about:blank`. Assert that `tb_user` still has 2 rows.

**T-12:** Create `alice`. As the admin, delete `alice` two times. Assert `204` for the first call. Assert `404` with `$.type` `BASE_URI + "#user-not-found"` for the second call.

**T-13:** As the admin, delete `/api/v1/users/` + `AdminFixtures.USERNAME`. Assert `404` with `$.type` `BASE_URI + "#user-not-found"`.

**T-14:** Create `alice`. Delete `/api/v1/users/alice` with no credentials. Assert `401` with content type `application/problem+json`. Assert that `tb_user` still has 1 row.

## Phases and steps

### P-1: Start the feature branch

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Create the branch `feature/T10` from `main`. | none | AC-6, C-20 |

**Verify:** Run `git branch --show-current`.
**Expected result:** The output is `feature/T10`.

### P-2: Add `UserService.deleteUser`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-2 | Add the parameterized test `deleteUser_withUsernameInAnyCase_deletesUser` to `UserServiceTest`, as in "Test details". | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | T-1, AC-2 |
| S-3 | Add the test `deleteUser_withUnknownUsername_throwsUserNotFoundAndDeletesNothing` to `UserServiceTest`, as in "Test details". | `src/test/java/com/pereira_a/sky/user/service/UserServiceTest.java` | T-2, AC-2 |
| S-4 | Add the method `deleteUser(String username)` to `UserService`, as in "Step details". | `src/main/java/com/pereira_a/sky/user/service/UserService.java` | AC-2, C-3, C-4, C-7, C-9, C-13, C-15 |

**Step details (S-4):**

```java
/**
 * Deletes a user. The database deletes the external projects of the user.
 *
 * @throws UserNotFoundException when no user has the username, ignoring letter case
 */
@Transactional
public void deleteUser(String username) {
    UserEntity user = userRepository.findByUsername(username).orElseThrow(UserNotFoundException::new);
    userRepository.delete(user);
}
```

**Verify:** Run `./gradlew test --tests "*UserServiceTest"`.
**Expected result:** All tests pass, including T-1 and T-2.

### P-3: Add the endpoint and the filter-chain rule

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-5 | Add the private helper `deleteUser(String username)` to `UserControllerTest`. It returns `mvc.delete().uri(USERS_PATH + "/" + username)`. | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | T-3, T-4, T-5, T-6, T-7 |
| S-6 | Add the tests T-3, T-4, T-5, T-6 and T-7 to `UserControllerTest`, as in "Test details". | `src/test/java/com/pereira_a/sky/user/api/UserControllerTest.java` | T-3, T-4, T-5, T-6, T-7, AC-3 |

CAUTION: Put the new rule before `.anyRequest().authenticated()`. A rule after it never applies (R-2, E-1).

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-7 | In `securityFilterChain`, add `.requestMatchers(HttpMethod.DELETE, "/api/v1/users/**").hasRole("ADMIN")` after the `GET` rule. | `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java` | AC-3, AC-4, C-1, C-2, C-3, C-4, E-1 |
| S-8 | Add the method `deleteUser` with `@DeleteMapping("/{username}")` to `UserController`, as in "Step details". | `src/main/java/com/pereira_a/sky/user/api/UserController.java` | AC-3, C-8, C-13 |
| S-9 | Add the `@Operation`, `@ApiResponse` and `@Parameter` annotations to `UserController.deleteUser`, as in "Step details". | `src/main/java/com/pereira_a/sky/user/api/UserController.java` | AC-5, C-10, C-12, DR-2, E-2 |

**Step details (S-8, S-9):** Add the import `org.springframework.web.bind.annotation.DeleteMapping`. Put the method after `getUser`.

```java
@Operation(operationId = "deleteUser", summary = "Delete a user", description = """
                Only the admin can call this operation. A regular user gets 403, also for their own user and for an
                unknown username. The operation deletes the user and all external projects of the user. The username
                lookup ignores letter case. An unknown username, a deleted user and the admin username give 404 with
                type #user-not-found.
                """)
@ApiResponse(
        responseCode = "204",
        description = "The user and the external projects of the user were deleted.",
        content = @Content)
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
@ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
@DeleteMapping("/{username}")
public ResponseEntity<Void> deleteUser(
        @PathVariable @Parameter(description = "Username of the user, ignoring letter case.", example = "alice")
                String username) {
    userService.deleteUser(username);
    return ResponseEntity.noContent().build();
}
```

**Verify:** Run `./gradlew test --tests "*UserControllerTest"`.
**Expected result:** All tests pass, including T-3 to T-7.

### P-4: Add `DeleteUserIntegrationTest`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-10 | Create `DeleteUserIntegrationTest` with the class annotations, constructor and `setUp()` of `RetrieveUserIntegrationTest`. | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | AC-4, C-17, C-18 |
| S-11 | Add the private helpers from "Step details" to `DeleteUserIntegrationTest`. | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | T-8 to T-14, C-14, E-3 |
| S-12 | Add the tests T-8 to T-14 to `DeleteUserIntegrationTest`, as in "Test details". | `src/test/java/com/pereira_a/sky/user/api/DeleteUserIntegrationTest.java` (NEW) | T-8 to T-14, AC-4, C-5, C-6, C-15, E-4 |

**Step details (S-10, S-11):**
- Copy the constants `USERS_PATH`, `BASE_URI` and `DEFAULT_PASSWORD` from `RetrieveUserIntegrationTest`.
- `setUp()` runs `truncate table tb_user restart identity cascade`. The cascade also empties `tb_user_external_project`.
- `createUser(String username, String email)`: copy it from `RetrieveUserIntegrationTest`.
- `deleteUser(String path, String username, String password)`: `client.delete().uri(path)` with `setBasicAuth(username, password)`, then `exchange()`.
- `getUser(String path, String username, String password)`: copy it from `RetrieveUserIntegrationTest`.
- `addExternalProject(String username, String externalId)`: run `insert into tb_user_external_project (user_id, external_id, name) select id, :externalId, :name from tb_user where username = :username`. Use `externalId` as the name.
- `userId(String username)`: run `select id from tb_user where username = :username` with `.query(Long.class).single()`.
- `countUsers()`: run `select count(*) from tb_user` with `.query(Long.class).single()`.
- `countExternalProjects(long userId)`: run `select count(*) from tb_user_external_project where user_id = :userId` with `.query(Long.class).single()`.

**Verify:** Run `./gradlew test --tests "*DeleteUserIntegrationTest"`.
**Expected result:** All tests pass, T-8 to T-14. Docker must run.

### P-5: Regenerate the spec and run the gate

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-13 | Run `mise exec -- ./gradlew generateOpenApiDocs` to regenerate the spec. | `docs/api/openapi.yaml` | AC-5, C-11 |
| S-14 | Run `git diff docs/api/openapi.yaml`. Make sure that the diff adds only the `delete` operation under `/api/v1/users/{username}`. | `docs/api/openapi.yaml` | AC-5, R-4, A-1 |
| S-15 | If the diff changes other operations or components, stop and report the difference to the user. | `docs/api/openapi.yaml` | AC-5 |
| S-16 | Run `./gradlew spotlessApply`. | all changed Java files | AC-1 |

**Verify:** Run `./gradlew spotlessCheck`, then `./gradlew build`.
**Expected result:** Both commands exit 0. The build runs T-15 (`ArchitectureTest`, `OpenApiSpecIntegrationTest`, `OpenApiConventionsTest`) and all other tests.

### P-6: Commit the change

CAUTION: Do not add `.pi-token-usage.json` to the commit (R-5).

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-17 | Commit the changed files with the message `feat(user): delete user by username`. | all files from S-2 to S-16 | AC-6, C-20 |

**Verify:** Run `git log --oneline -1` and `git status --short`.
**Expected result:** The last commit is `feat(user): delete user by username`. `git status --short` shows only `?? .pi-token-usage.json`.

The draft PR is the work of `pear-pr`. This plan does not open it.

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-13, S-16 | T-15 |
| AC-2 | S-2, S-3, S-4 | T-1, T-2 |
| AC-3 | S-5, S-6, S-7, S-8 | T-3, T-4, T-5, T-6, T-7 |
| AC-4 | S-7, S-10, S-11, S-12 | T-8, T-9, T-10, T-11, T-12, T-13, T-14 |
| AC-5 | S-9, S-13, S-14, S-15 | T-15 |
| AC-6 | S-1, S-17 | none (delivery check, the draft PR comes from `pear-pr`) |

## Do not change

| Item | Reason |
|------|--------|
| `src/main/resources/db/migration/` | C-15, C-16: the existing `on delete cascade` does the work. Applied migrations are immutable. |
| `docs/decisions/`, `docs/tasks/`, `AGENTS.md`, `lombok.config`, `gradle/wrapper/` | Off-limits paths in `AGENTS.md`. |
| `docs/api/openapi.yaml` by hand | C-11: only `generateOpenApiDocs` writes this file. |
| `docs/api/problems.md` | DR-1: the `user-not-found` row stays unchanged. |
| The `POST` and `GET` rules in `SecurityConfiguration` | C-2: the existing role rules stay the same. Only the `DELETE` rule is new. |
| `UserNotFoundException`, `GlobalExceptionHandler`, `OpenApiConfiguration` | C-7, A-1: the plan reuses them unchanged. |
| `UserService.getUser`, `UserController.getUser`, `UserController.createUser` | T09 and T08 behavior. The task does not change them. |
| `GlobalExceptionHandlerTest`, `AuthenticationIntegrationTest` | C-6, ADR-009: generic behavior stays tested in one place. |
| `ExternalProjectEntity`, `ExternalProjectRepository` | C-14, C-15: the user feature does not use them. |
| `.pi-token-usage.json` | R-5: untracked local file. Do not commit it. |

## Not planned

| Item | Reason |
|------|--------|
| An integration test that deletes `/api/v1/users/ALICE` | T-1 covers the letter case in the service. `UserRepositoryIntegrationTest` covers the case-insensitive query. No AC asks for it. |
| A test `spec_containsDeleteUserOperation` in `OpenApiConventionsTest` | R-4. `OpenApiSpecIntegrationTest` already fails if the spec misses the operation. No AC asks for it. |
| A new text for the `user-not-found` row in `docs/api/problems.md` | DR-1. The user decides. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 1 | User approved the plan in chat ("LGTM"). Set `review: approved`. No other change. |
