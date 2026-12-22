## Description

Implement `GET /api/v1/users/{username}` end to end, from the controller to the database. A user retrieves their own user, and the admin retrieves any user. Any other request gets the same `404` as a username that does not exist (ADR-006, ADR-007). The endpoint is documented in the controller, and the committed spec is regenerated.

**Endpoint**

- `GET /api/v1/users/{username}`, any authenticated caller.
- The path lookup ignores case. The path value is not validated: any value that does not match a user the caller may see returns `404`.
- Response `200 OK` with the `UserResponse` from T08: `username`, `email` and `name`. No id, password or hash.

| Error | Status | `type` |
| --- | --- | --- |
| No or wrong credentials | `401` | `about:blank` |
| User does not exist, or belongs to another user and the caller is not the admin | `404` | `#user-not-found` |
| Client does not accept `application/json` | `406` | `about:blank` |

- The `404` body is the same in both cases. Its `detail` does not repeat the username.
- The admin is not a row in `tb_user`, so the admin username returns `404`, even for the admin.

**User feature**

- `user.api`: `UserController` gains the operation. The `Caller` comes from the argument resolver.
- `user.service`:
  - `UserService.getUser(Caller, String username)` returns `UserResult`, in a read-only transaction;
  - it throws `UserNotFoundException` when the user does not exist or `caller.canAccess(username)` is false. The access check uses the username from the path, and both cases throw the same exception;
  - `UserNotFoundException` extends `UserException`.
- `docs/api/problems.md` gains `user-not-found`.

**API documentation**

- The operation is documented like `POST /users`: `operationId`, summary, a description that states who may call it and that other users' resources return `404`, every status with when it happens, and the `username` path parameter with a description and an example.
- `docs/api/openapi.yaml` is regenerated. The diff adds only this operation, the `404` response and the `user-not-found` reference.

## Acceptance Criteria

Run on a clean clone with Docker running:

1. `./gradlew build` exits 0, including `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`.
2. Unit tests for `UserService.getUser` prove that:
   - a user gets their own user, with the username in any letter case;
   - the admin gets any user;
   - a user asking for another user gets `UserNotFoundException`, the same exception as for an unknown username, and the repository result is never returned;
   - the result never contains the password hash.
3. Controller slice tests for `GET /api/v1/users/{username}` prove:
   - `200` with the `UserResponse` body, and the body never contains `password`;
   - `404` with type `#user-not-found` when the service throws `UserNotFoundException`;
   - `401` without credentials;
1. `RetrieveUserIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:
   - the `Location` returned by `POST /api/v1/users` resolves to `200` for the admin;
   - a user gets their own user, also with the username in another letter case;
   - a user asking for another existing user gets a `404` with the same `type`, `title` and `detail` as for an unknown username;
   - the admin gets any user;
   - the admin username returns `404`;
   - a request without credentials returns `401`.
5. The `docs/api/openapi.yaml` diff contains only this endpoint and the components it needs.
6. `docs/api/problems.md` lists `user-not-found`.
7. Branch `feature/T09`, Conventional Commits, draft PR with the template filled in.

## Out of scope

- Listing all users (`GET /api/v1/users`).
- Updating and deleting users (T13, T10).

## Dependencies

- [[T08 - Create user]]

## Related ADRs

- [[ADR-005 - Identifiers]]
- [[ADR-006 - Authentication and authorization]]
- [[ADR-007 - API conventions]]
- [[ADR-008 - Testing strategy]]

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
