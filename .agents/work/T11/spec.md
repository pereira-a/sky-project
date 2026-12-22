## Description

Implement `POST /api/v1/users/{username}/external-projects` end to end, from the controller to the database. Only a user adds external projects, and only to their own user. The admin cannot add projects to anyone and gets `403`. A user adding to another user gets the same `404` as a username that does not exist (ADR-006, ADR-007). The endpoint is documented in the controller, and the committed spec is regenerated.

**Endpoint**

- `POST /api/v1/users/{username}/external-projects`, `ROLE_USER` only. The role rule is enforced in the security filter chain, before the controller.
- The path lookup ignores case. The path value is not validated: any value that is not the caller's own username returns `404`.
- Request `AddExternalProjectRequest`:

| Field | Required | Rules |
| --- | --- | --- |
| `externalId` | yes | 1 to 200 characters, not blank |
| `name` | yes | 1 to 120 characters, not blank |

- Response `201 Created`, with `Location: /api/v1/users/{username}/external-projects/{externalId}` (the `externalId` percent-encoded) and an `ExternalProjectResponse` body with `externalId` and `name`. No internal id or user id.
- `externalId` is stored as given and compared exactly, matching the `(user_id, external_id)` unique constraint. Two users can add the same `externalId`.

| Error | Status | `type` |
| --- | --- | --- |
| Invalid or missing field, unknown field, malformed JSON | `400` | `about:blank`, with `errors` for invalid fields |
| No or wrong credentials | `401` | `about:blank` |
| Caller is the admin | `403` | `about:blank` |
| User does not exist, or is not the caller | `404` | `#user-not-found` |
| The user already has a project with this `externalId` | `409` | `#external-project-already-exists` |
| Body is not `application/json` | `415` | `about:blank` |

- The `404` body is the same in both cases. Its `detail` does not repeat the username.
- The admin gets `403` for any username, existing or not, so the response reveals nothing about users.

**Security**

- The filter chain in `common.security` gains `POST /api/v1/users/*/external-projects` as `ROLE_USER` only.
- `Caller` gains `isSelf(String username)`: true only when the username matches the caller's, ignoring case. Unlike `canAccess`, it is false for the admin.

**External project feature**

- `externalproject.api`: `ExternalProjectController`, mapped under `/api/v1/users/{username}/external-projects`, with `AddExternalProjectRequest`, `ExternalProjectResponse` and the mapping to the service records. The `Caller` comes from the argument resolver.
- `externalproject.service`:
  - `ExternalProjectService.addExternalProject(Caller, String username, AddExternalProjectCommand)` returns `ExternalProjectResult`, in one transaction;
  - it throws the user feature's `UserNotFoundException` when `caller.isSelf(username)` is false or the user does not exist, and saves nothing. The service does not rely on the filter chain alone, so the admin is also refused here;
  - it resolves the user through the user service, never through the user repository. The user service gains a method that returns a user's internal id by username. The id never leaves the service layer;
  - duplicates are decided by the database. A violation of `uk_tb_user_external_project_user_id_external_id` becomes `ExternalProjectAlreadyExistsException`. A violation of `fk_tb_user_external_project_tb_user`, when the user is deleted in between, becomes `UserNotFoundException`. Any other violation is not translated;
  - `ExternalProjectException` extends `ApiException`, and `ExternalProjectAlreadyExistsException` extends it.
- `docs/api/problems.md` gains `external-project-already-exists`.

**API documentation**

- A new tag, `External projects`, with a description of the resource.
- The operation is documented like the user operations: `operationId`, summary, a description that states only a user may add projects to their own user, that the admin gets `403`, that `externalId` is unique per user, and that other users' resources return `404`, every status with when it happens, the `username` path parameter, and every request and response field with a description, an example and its constraints.
- `docs/api/openapi.yaml` is regenerated. The diff adds only this operation, its schemas, the tag and the `external-project-already-exists` reference.

## Acceptance Criteria

Run on a clean clone with Docker running:

1. `./gradlew build` exits 0, including `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`.
2. A unit test for `Caller.isSelf` proves it is true for the same username in any letter case, and false for another user and for the admin.
3. Unit tests for `ExternalProjectService.addExternalProject` prove that:
   - a user adds a project to their own user, with the username in any letter case;
   - a user adding to another user gets `UserNotFoundException`, the same exception as for an unknown username, and nothing is saved;
   - an admin `Caller` gets `UserNotFoundException`, and nothing is saved;
   - a violation of the unique constraint becomes `ExternalProjectAlreadyExistsException`, a violation of the foreign key becomes `UserNotFoundException`, and any other violation is rethrown unchanged.
4. Controller slice tests for `POST /api/v1/users/{username}/external-projects` prove:
   - `201` with `Location` and the response body, and the body has no internal id or user id;
   - `400` with one `errors` entry per invalid field, for each rule in the request table;
   - `400` for an unknown field and for malformed JSON;
   - `401` without credentials;
   - `403` for the admin;
   - `404` with type `#user-not-found` and `409` with type `#external-project-already-exists`, when the service throws them;
   - `415` for a body that is not JSON.
5. `AddExternalProjectIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:
   - a user adds a project to their own user, and the row is stored with their user id;
   - the admin gets `403` for an existing user, an unknown username and the admin username, and nothing is saved;
   - adding the same `externalId` twice to one user returns `201`, then `409`;
   - two users can each add the same `externalId`;
   - an `externalId` that differs only in letter case is a different project;
   - a user adding to another existing user gets a `404` with the same `type`, `title` and `detail` as for an unknown username, and nothing is saved;
   - a request without credentials returns `401`;
   - two concurrent requests with the same user and `externalId` return one `201` and one `409`.
6. The `docs/api/openapi.yaml` diff contains only this endpoint and the components it needs.
7. `docs/api/problems.md` lists `external-project-already-exists`.
8. Branch `feature/T11`, Conventional Commits, draft PR with the template filled in.

## Out of scope

- Listing external projects (T12).
- Retrieving, updating or deleting a single external project. The `Location` header points to a resource with no `GET` yet.

## Dependencies

- [[T09 - Retrieve user]]

## Related ADRs

- [[ADR-004 - Persistence and migrations]]
- [[ADR-005 - Identifiers]]
- [[ADR-006 - Authentication and authorization]]
- [[ADR-007 - API conventions]]
- [[ADR-008 - Testing strategy]]

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
