---
task_id: T12
phase: plan
version: 2
based_on_ingest_version: 1
based_on_research_version: 2
status: complete
review: approved
phases: 6
steps: 14
decisions_for_review: 2
created_at: 2026-12-22T03:18:03Z
model: claude-opus-5-5
---

# Plan: T12 - List external projects

## Summary

The change adds `GET /api/v1/users/{username}/external-projects` to the `externalproject` feature. `ExternalProjectService` gets the method `listExternalProjects`, and `ExternalProjectController` gets the `GET` operation. A new response record `ExternalProjectList` wraps the items, and `docs/api/openapi.yaml` is generated again.

## Approach

The service method copies the access rule of `UserService.getUser`. If `caller.canAccess(username)` is false, the method throws `UserNotFoundException` before it reads data. Then it gets the user id from `UserService.getUserId`, as `addExternalProject` does. It reads the rows with the existing `findByUserIdOrderByExternalIdAsc` in a read-only transaction.

The controller adds one `@GetMapping` method on the existing class path. The method calls one service method and maps the result to `ExternalProjectList`. The `items` field uses `@ArraySchema(arraySchema = @Schema(...))`, so the description and the example go on the array property (E-1, E-2). This handles R-2.

`SecurityConfiguration` does not change. The `GET` request falls to `anyRequest().authenticated()`, and the integration tests prove the access rules (R-1). The integration tests use only lowercase `externalId` values, so the database collation does not change the expected order (R-3).

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12, C-13, C-14, C-15, C-16, C-17, C-18, C-19, C-20, C-21.

## External sources

| ID  | Source | Version | Confirms |
|-----|--------|---------|----------|
| E-1 | `io/swagger/v3/oas/annotations/media/ArraySchema.class` in `swagger-annotations-3.0.0.jar` (Gradle cache, `javap`), and <https://github.com/swagger-api/swagger-core/blob/master/modules/swagger-annotations/src/main/java/io/swagger/v3/oas/annotations/media/ArraySchema.java> | 3.0.0 (dependency of springdoc 3.3.0) | `@ArraySchema` has the members `arraySchema()` and `schema()`. `arraySchema()` sets the properties of the array schema, not of the items. `@ArraySchema` and `@Schema` cannot be on the same element. |
| E-2 | `io/swagger/v3/core/jackson/ModelResolver.java` in `swagger-core-3.0.0-sources.jar` (Gradle cache), lines 2442-2463 and 3530-3532 | 3.0.0 | The resolver applies the `arraySchema()` members to the array schema. It parses an `example` string as JSON, so a JSON array example renders as an array. |

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| Put `@Schema(description, example)` directly on the `List<ExternalProjectResponse> items` component. | E-1 makes `@ArraySchema` the annotation for array elements. `@Schema` on a list can apply to the items instead of the array, and then `everyBodyField_hasDescription` fails (R-2). |
| Add a `requestMatchers(HttpMethod.GET, "/api/v1/users/*/external-projects").authenticated()` rule. | The default rule `anyRequest().authenticated()` gives the same result today. The task does not ask for a security change, and the change makes the diff larger. |
| Let the controller check `Caller` before the service call. | C-11 forbids business logic in controllers, and ADR-006 puts the ownership check in the service (C-1). |

## Decisions for review

| ID   | Decision | Proposal | Reason |
|------|----------|----------|----------|
| DR-1 | RQ-2: the `External projects` tag description says only "A user adds external projects to their own user". | Resolved (v2): S-14 changes the tag text to a generic description of the external project resource. | The user decided this. The user also accepted the tag change in the `openapi.yaml` diff as an exception to AC-5 (R-4). |
| DR-2 | RQ-3: the `ExternalProjectService` class Javadoc says "Adds external projects to users." | Resolved (v2): S-4 changes it to a generic description of the external project resource. | The user decided this. The Javadoc is not in the API contract. |

## Test plan

| ID  | Test | Location | Type | Proves |
|-----|------|----------|------|--------|
| T-1 | `listExternalProjects_asOwner_withUsernameInAnyCase_returnsProjectsInRepositoryOrder` | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | unit | AC-2 |
| T-2 | `listExternalProjects_asAdmin_returnsProjectsOfAnyUser` | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | unit | AC-2 |
| T-3 | `listExternalProjects_asOtherUser_throwsUserNotFoundAndReadsNothing` | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | unit | AC-2 |
| T-4 | `listExternalProjects_withUnknownUsername_throwsUserNotFoundAndReadsNoProjects` | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | unit | AC-2 |
| T-5 | `listExternalProjects_withoutProjects_returnsEmptyList` | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | unit | AC-2 |
| T-6 | `listExternalProjects_returns200WithItemsWithoutIds` | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | slice | AC-3 |
| T-7 | `listExternalProjects_withoutProjects_returns200WithEmptyItems` | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | slice | AC-3 |
| T-8 | `listExternalProjects_passesCallerAndPathUsernameToService` | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | slice | AC-3 |
| T-9 | `listExternalProjects_whenUserNotFound_returns404UserNotFound` | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | slice | AC-3 |
| T-10 | `listExternalProjects_withoutCredentials_returns401` | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | slice | AC-3 |
| T-11 | `user_listsOwnProjects_orderedByExternalId` | `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` (NEW) | integration | AC-4 |
| T-12 | `user_listsOnlyOwnProjects_whenOtherUserHasSameExternalId` | `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` (NEW) | integration | AC-4 |
| T-13 | `admin_listsProjectsOfAnyUser` | `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` (NEW) | integration | AC-4 |
| T-14 | `user_withoutProjects_getsEmptyItems` | `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` (NEW) | integration | AC-4 |
| T-15 | `user_listingOtherUser_gets404SameAsUnknownUsername` | `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` (NEW) | integration | AC-4 |
| T-16 | `adminUsername_returns404ForAdmin` | `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` (NEW) | integration | AC-4 |
| T-17 | `listExternalProjects_withoutCredentials_returns401` | `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` (NEW) | integration | AC-4 |
| T-18 | Existing `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest` | `src/test/java/com/pereira_a/sky/common/openapi/` | integration, unit | AC-1, AC-5 |
| T-19 | Existing `ArchitectureTest` and `TestCodeArchitectureTest` | `src/test/java/com/pereira_a/sky/` | architecture | AC-1 |

### Test details

All service tests use the existing mocks `externalProjectRepository` and `userService`, and the service from `setUp()`. Build entities with `ExternalProjectFixtures.anExternalProject()`.

**T-1:** Use `@ParameterizedTest` with `@ValueSource(strings = {"alice", "ALICE", "Alice"})`. The caller is `new Caller("alice", false)`.
- Stub `userService.getUserId(username)` to return `7L`.
- Stub `externalProjectRepository.findByUserIdOrderByExternalIdAsc(7L)` to return two entities: (`a-project`, `A project`) and (`b-project`, `B project`), both with user id `7L`.
- Assert that the result `containsExactly(new ExternalProjectResult("a-project", "A project"), new ExternalProjectResult("b-project", "B project"))`.

**T-2:** The caller is `new Caller(AdminFixtures.USERNAME, true)` and the username is `alice`. Stub `getUserId("alice")` to return `7L`. Stub the repository to return one entity (`a-project`, `A project`). Assert that the result `containsExactly(new ExternalProjectResult("a-project", "A project"))`.

**T-3:** The caller is `new Caller("bob", false)` and the username is `alice`. Assert that the call throws exactly `UserNotFoundException`. Call `verifyNoInteractions(userService, externalProjectRepository)`.

**T-4:** The caller is `new Caller("nobody", false)` and the username is `nobody`. Stub `getUserId("nobody")` to throw `new UserNotFoundException()`. Assert that the call throws exactly `UserNotFoundException`. Call `verifyNoInteractions(externalProjectRepository)`.

**T-5:** The caller is `new Caller("alice", false)` and the username is `alice`. Stub `getUserId("alice")` to return `7L`. Stub the repository to return `List.of()`. Assert that the result `isEmpty()`.

All slice tests use the class default `@WithMockUser(username = "alice", roles = "USER")` and `PROJECTS_PATH`. Add the helper `getProjects(String path)` that returns `mvc.get().uri(path)`.

**T-6:** Stub `externalProjectService.listExternalProjects(any(), any())` to return two results: (`a-project`, `A project`) and (`b-project`, `B project`). Assert:
- status `200` and content type `application/json`
- `$` as a map `containsOnlyKeys("items")`
- `$.items` as an array `hasSize(2)`
- `$.items[0]` as a map `containsOnlyKeys("externalId", "name")`
- `$.items[0].externalId` is `a-project`, and `$.items[1].externalId` is `b-project`

**T-7:** Stub the service to return `List.of()`. Assert status `200` and `$.items` as an array `isEmpty()`.

**T-8:** Stub the service to return `List.of()`. Send `GET /api/v1/users/ALICE/external-projects`. Assert status `200`. Call `verify(externalProjectService).listExternalProjects(new Caller("alice", false), "ALICE")`.

**T-9:** Stub the service to throw `new UserNotFoundException()`. Assert:
- status `404` and content type `application/problem+json`
- `$.type` is `BASE_URI + "#user-not-found"`
- `$.title` is `User not found`, and `$.detail` is `The user does not exist.`
- `$.instance` is `PROJECTS_PATH`

**T-10:** Add `@WithAnonymousUser`. Assert status `401`, content type `application/problem+json` and `$.type` `about:blank`. Call `verifyNoInteractions(externalProjectService)`.

`ListExternalProjectsIntegrationTest` copies the class annotations, the constants, the constructor and `setUp()` of `AddExternalProjectIntegrationTest`. It also copies the helper `createUser`. Add these helpers:
- `addProject(String username, String externalId, String name)`: as `username` with `DEFAULT_PASSWORD`, post `AddExternalProjectRequestFixtures.anAddExternalProjectRequest().with("externalId", externalId).with("name", name).toJson()` to the own user. Assert `201`.
- `listProjects(String pathUsername, String username, String password)`: return the `RestTestClient.ResponseSpec` of `GET USERS_PATH + "/" + pathUsername + "/external-projects"` with Basic authentication.
- `body(RestTestClient.ResponseSpec response)`: return `returnResult(new ParameterizedTypeReference<Map<String, Object>>() {}).getResponseBody()`.

**T-11:** Create `alice`. As `alice`, add `c-project`, `a-project` and `b-project`, in that order. List as `alice`. Assert `200`. Assert that the body equals `Map.of("items", List.of(Map.of("externalId", "a-project", "name", "A project"), ...))` for `a-project`, `b-project` and `c-project`.

**T-12:** Create `alice` and `bob`. As `alice`, add (`sky-project`, `Alice project`). As `bob`, add (`sky-project`, `Bob project`) and (`bob-project`, `Bob only`). List as `alice`. Assert `200`. Assert that the body equals `Map.of("items", List.of(Map.of("externalId", "sky-project", "name", "Alice project")))`.

**T-13:** Create `alice`. As `alice`, add (`a-project`, `A project`). List `alice` as `AdminFixtures.USERNAME` with `AdminFixtures.PASSWORD`. Assert `200`. Assert that the body equals `Map.of("items", List.of(Map.of("externalId", "a-project", "name", "A project")))`.

**T-14:** Create `alice`. List as `alice`. Assert `200`. Assert that the body equals `Map.of("items", List.of())`.

**T-15:** Create `alice` and `bob`. As `alice`, add (`a-project`, `A project`). As `bob`, list `alice`, then `nobody`. Assert:
- both statuses are `404`
- `type` is `BASE_URI + "#user-not-found"`
- `type`, `title` and `detail` are equal in the two bodies

**T-16:** List `AdminFixtures.USERNAME` as the admin. Assert `404` with `$.type` `BASE_URI + "#user-not-found"`.

**T-17:** Create `alice`. Send the `GET` with no credentials. Assert `401` with content type `application/problem+json`.

## Phases and steps

### P-1: Start the feature branch

CAUTION: Do not add `.pi-token-usage.json` or `.agents/` to a commit. They are local files.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Create the branch `feature/T12` from `main`. | none | AC-6, C-21 |

**Verify:** Run `git branch --show-current`.
**Expected result:** The output is `feature/T12`.

### P-2: Add `ExternalProjectService.listExternalProjects`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-2 | Add the tests T-1 to T-5 to `ExternalProjectServiceTest`, as in "Test details". | `src/test/java/com/pereira_a/sky/externalproject/service/ExternalProjectServiceTest.java` | T-1 to T-5, AC-2, C-14 |
| S-3 | Add the method `listExternalProjects` to `ExternalProjectService` after `addExternalProject`, as in "Step details". | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java` | AC-2, C-1, C-2, C-7, C-8, C-10, C-11 |
| S-4 | Change the class Javadoc of `ExternalProjectService` to "Manages the external projects of users." | `src/main/java/com/pereira_a/sky/externalproject/service/ExternalProjectService.java` | DR-2 (v2 feedback: "The service javadoc same same") |

**Step details (S-3):** Add the import `java.util.List`.

```java
/**
 * Returns the external projects of a user that the caller may see, ordered by external id,
 * ascending. The list is empty when the user has no external projects.
 *
 * @throws UserNotFoundException when the caller is not the admin and the username is not the
 *     caller's username, or when no user has the username
 */
@Transactional(readOnly = true)
public List<ExternalProjectResult> listExternalProjects(Caller caller, String username) {
    if (!caller.canAccess(username)) {
        throw new UserNotFoundException();
    }
    long userId = userService.getUserId(username);
    return externalProjectRepository.findByUserIdOrderByExternalIdAsc(userId).stream()
            .map(project -> new ExternalProjectResult(project.getExternalId(), project.getName()))
            .toList();
}
```

**Verify:** Run `./gradlew test --tests "*ExternalProjectServiceTest"`.
**Expected result:** All tests pass, also T-1 to T-5.
**Commit message:** `feat(externalproject): add the service to list external projects`

### P-3: Add the `GET` operation

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-5 | Add the tests T-6 to T-10 and the helper `getProjects` to `ExternalProjectControllerTest`, as in "Test details". | `src/test/java/com/pereira_a/sky/externalproject/api/ExternalProjectControllerTest.java` | T-6 to T-10, AC-3, C-15 |
| S-6 | Create the record `ExternalProjectList`, as in "Step details". | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectList.java` (NEW) | AC-3, AC-5, C-4, C-5, C-9, C-12 |
| S-7 | Add the method `listExternalProjects` to `ExternalProjectController` after `addExternalProject`, as in "Step details". | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java` | AC-3, AC-5, C-3, C-6, C-11, C-12 |
| S-14 | Change the `@Tag` description of `ExternalProjectController` to the text in "Step details (S-14)". | `src/main/java/com/pereira_a/sky/externalproject/api/ExternalProjectController.java` | DR-1 (v2 feedback: "The tag should drescribe the resource external project."), C-12 |

**Step details (S-6):** Use `io.swagger.v3.oas.annotations.media.ArraySchema` (E-1). Do not put `@Schema` on the `items` component (E-1).

```java
package com.pereira_a.sky.externalproject.api;

import com.pereira_a.sky.externalproject.service.ExternalProjectResult;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Response body of the list external projects endpoint. ADR-007 wraps collections in an object.
 */
@Schema(description = "The external projects of a user.")
public record ExternalProjectList(
        @ArraySchema(
                arraySchema =
                        @Schema(
                                description = "External projects of the user, ordered by externalId, ascending."
                                        + " The array is empty when the user has no external projects.",
                                example = "[{\"externalId\": \"sky-project\", \"name\": \"Sky project\"}]"))
        List<ExternalProjectResponse> items) {

    public static ExternalProjectList from(List<ExternalProjectResult> results) {
        return new ExternalProjectList(
                results.stream().map(ExternalProjectResponse::from).toList());
    }
}
```

**Step details (S-7):** Add the imports `java.util.List` and `org.springframework.web.bind.annotation.GetMapping`.

```java
@Operation(operationId = "listExternalProjects", summary = "List the external projects of a user", description = """
                Any authenticated caller can call this operation. The admin can list the external projects of any
                user. A user can list only their own external projects. The username lookup ignores letter case.
                The items are ordered by externalId, ascending. An empty items array means that the user has no
                external projects. An unknown username, the user of a different caller and the admin username
                give 404 with type #user-not-found.
                """)
@ApiResponse(
        responseCode = "200",
        description = "The external projects of the user.",
        content =
                @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = ExternalProjectList.class)))
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
@ApiResponse(responseCode = "406", ref = "#/components/responses/NotAcceptable")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
@GetMapping
public ExternalProjectList listExternalProjects(
        @Parameter(hidden = true) Caller caller,
        @PathVariable @Parameter(description = "Username of the user, ignoring letter case.", example = "alice")
                String username) {
    return ExternalProjectList.from(externalProjectService.listExternalProjects(caller, username));
}
```

**Step details (S-14):** Keep `name = "External projects"`. Set the description to this text:

```java
description = "External projects of a user. An external project links a user to a project in an external"
        + " system. The externalId identifies a project of a user."
```

**Verify:** Run `./gradlew test --tests "*ExternalProjectControllerTest" --tests "*ArchitectureTest"`.
**Expected result:** All tests pass, also T-6 to T-10.
**Commit message:** `feat(externalproject): add the list external projects endpoint`

### P-4: Add the integration test

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-8 | Create `ListExternalProjectsIntegrationTest` with the helpers and the tests T-11 to T-17, as in "Test details". | `src/test/java/com/pereira_a/sky/externalproject/api/ListExternalProjectsIntegrationTest.java` (NEW) | T-11 to T-17, AC-4, C-1, C-2, C-16 |

**Verify:** Run `./gradlew test --tests "*ListExternalProjectsIntegrationTest"` with Docker running.
**Expected result:** All tests pass, also T-11 to T-17.
**Commit message:** `test(externalproject): add the list external projects integration test`

### P-5: Generate the API spec again

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-9 | Run `mise exec -- ./gradlew generateOpenApiDocs` with Docker running. | `docs/api/openapi.yaml` | AC-5, C-13 |
| S-10 | Run `git diff docs/api/openapi.yaml`. If the diff has other changes than the `get` operation, `ExternalProjectList` and the tag description, stop. | `docs/api/openapi.yaml` | AC-5, DR-1, R-4 |

CAUTION: Do not edit `docs/api/openapi.yaml` by hand (C-13).

**Verify:** Run `./gradlew test --tests "*OpenApi*"` with Docker running.
**Expected result:** All tests pass. The `items` property of `ExternalProjectList` in `docs/api/openapi.yaml` has `type: array`, a `description` and an `example`.
**Commit message:** `docs(externalproject): regenerate spec for list external projects`

### P-6: Run the gate

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-11 | Run `./gradlew spotlessApply`. If files change, commit them with `style(externalproject): apply formatting`. | the files that P-2 to P-4 change | AC-1 |
| S-12 | Run `./gradlew compileJava compileTestJava`. Make sure that Error Prone gives no warnings. | none | AC-1, C-19 |
| S-13 | Run `./gradlew build` with Docker running. | none | AC-1, T-18, T-19 |

**Verify:** Run `./gradlew build` with Docker running.
**Expected result:** The command exits 0. `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest` pass.

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-11, S-12, S-13 | T-18, T-19 |
| AC-2 | S-2, S-3 | T-1, T-2, T-3, T-4, T-5 |
| AC-3 | S-5, S-6, S-7 | T-6, T-7, T-8, T-9, T-10 |
| AC-4 | S-8 | T-11, T-12, T-13, T-14, T-15, T-16, T-17 |
| AC-5 | S-6, S-7, S-9, S-10, S-14 (accepted exception, DR-1) | T-18 |
| AC-6 | S-1, the phase commit messages | none (delivery check, the draft PR comes from `pear-pr`) |

## Do not change

| Item | Reason |
|------|--------|
| `SecurityConfiguration` | C-3: the endpoint needs no role rule. `anyRequest().authenticated()` covers it (R-1). |
| `name` of the `@Tag` of `ExternalProjectController` | The operations of the feature use the tag name `External projects`. Only the description changes (S-14). |
| `OpenApiConfiguration` and the reusable `NotFound` response | AC-5: a change widens the `openapi.yaml` diff (R-4). |
| `ExternalProjectResponse` and `ExternalProjectResult` | The task reuses them from T11. A change alters the `addExternalProject` contract. |
| `ExternalProjectRepository` | `findByUserIdOrderByExternalIdAsc` exists and has a test. |
| `UserService`, `UserNotFoundException`, `Caller` | The task uses them as they are. `docs/api/problems.md` already has `user-not-found`. |
| `GlobalExceptionHandlerTest`, `AuthenticationIntegrationTest` | C-15: generic behavior tests change only when the generic behavior changes. |
| Migrations in `src/main/resources/db/migration/`, ADRs, `docs/tasks/`, `lombok.config`, `AGENTS.md`, `gradle/wrapper/` | C-17: off-limits paths. |

## Not planned

| Item | Reason |
|------|--------|
| A slice test that the admin gets `200` | AC-3 does not list it. T-13 proves the admin rule with real authentication. |
| A `SecurityConfiguration` rule for `GET /api/v1/users/*/external-projects` | The task does not ask for it. It protects against a future broad rule (R-1). |
| Tests with mixed-case or punctuated `externalId` order | A-1 makes the database collation decide the order. The task states no collation rule (R-3). |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 2 | Feedback: "DR-1, DR-2: change descriptives of this implementations generic for the external project resource. The tag should drescribe the resource external project. The service javadoc same same". The feedback conflicts with AC-5, because the tag text renders into `openapi.yaml`. The user accepted the tag change in the `openapi.yaml` diff as an exception to AC-5. Changed: DR-1 and DR-2 marked resolved. S-4 now uses a generic Javadoc. New step S-14 changes the tag description. S-10 permits the tag change in the diff. The traceability row AC-5 and the "Do not change" table follow. No step renumbered. |
| 2 | Approval: the user approved version 2 ("Approved"). Set `review: approved`. Nothing else changed. |
