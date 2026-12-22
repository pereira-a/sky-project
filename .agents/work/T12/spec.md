## Description

Implement `GET /api/v1/users/{username}/external-projects` end to end, from the controller to the database. A user lists their own external projects, and the admin lists any user's. Any other request gets the same `404` as a username that does not exist (ADR-006, ADR-007). The endpoint is documented in the controller, and the committed spec is regenerated.

**Endpoint**

- `GET /api/v1/users/{username}/external-projects`, any authenticated caller.
- The path lookup ignores case. The path value is not validated: any value that does not match a user the caller may see returns `404`.
- Response `200 OK` with an `ExternalProjectList` body: `{ "items": [ ... ] }`, each item an `ExternalProjectResponse` from T11 with `externalId` and `name`. No internal id or user id.
- Items are ordered by `externalId`, ascending.
- A user with no projects gets `200` with `items: []`. An unknown user gets `404`, never an empty list.
- No pagination: the full list is returned.

| Error | Status | `type` |
| --- | --- | --- |
| No or wrong credentials | `401` | `about:blank` |
| User does not exist, or belongs to another user and the caller is not the admin | `404` | `#user-not-found` |

- The `404` body is the same in both cases. Its `detail` does not repeat the username.
- The admin is not a row in `tb_user`, so the admin username returns `404`, even for the admin.

**External project feature**

- `externalproject.api`: `ExternalProjectController` gains the operation, and `ExternalProjectList` wraps the items. The `Caller` comes from the argument resolver.
- `externalproject.service`:
  - `ExternalProjectService.listExternalProjects(Caller, String username)` returns a list of `ExternalProjectResult`, in a read-only transaction;
  - it throws the user feature's `UserNotFoundException` when `caller.canAccess(username)` is false or the user does not exist;
  - it resolves the user's internal id through the user service, as in T11, and reads with `findByUserIdOrderByExternalIdAsc`.

**API documentation**

- The operation is documented like `POST .../external-projects`: `operationId`, summary, a description that states who may call it, the order of the items, that an empty list means the user has no projects, and that other users' resources return `404`, every status with when it happens, the `username` path parameter, and the `items` field with a description and an example.
- `docs/api/openapi.yaml` is regenerated. The diff adds only this operation and the `ExternalProjectList` schema.

## Acceptance Criteria

Run on a clean clone with Docker running:

1. `./gradlew build` exits 0, including `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`.
2. Unit tests for `ExternalProjectService.listExternalProjects` prove that:
   - a user lists their own projects, with the username in any letter case;
   - the admin lists any user's projects;
   - a user listing another user's projects gets `UserNotFoundException`, the same exception as for an unknown username, and the repository is never read for that user;
   - a user with no projects gets an empty list.
3. Controller slice tests for `GET /api/v1/users/{username}/external-projects` prove:
   - `200` with an `items` array, and no item has an internal id or user id;
   - `200` with `items: []` when the service returns an empty list;
   - `404` with type `#user-not-found` when the service throws `UserNotFoundException`;
   - `401` without credentials.
4. `ListExternalProjectsIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:
   - a user lists exactly the projects they added through `POST .../external-projects`, ordered by `externalId`;
   - the list contains only that user's projects, even when another user has projects with the same `externalId`;
   - the admin lists any user's projects;
   - a user with no projects gets `items: []`;
   - a user listing another existing user's projects gets a `404` with the same `type`, `title` and `detail` as for an unknown username;
   - the admin username returns `404`;
   - a request without credentials returns `401`.
5. The `docs/api/openapi.yaml` diff contains only this endpoint and the `ExternalProjectList` schema.
6. Branch `feature/T12`, Conventional Commits, draft PR with the template filled in.

## Out of scope

- Pagination, filtering and sorting parameters.
- Retrieving, updating or deleting a single external project.

## Dependencies

- [[T11 - Add external project]]

## Related ADRs

- [[ADR-005 - Identifiers]]
- [[ADR-006 - Authentication and authorization]]
- [[ADR-007 - API conventions]]
- [[ADR-008 - Testing strategy]]

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
