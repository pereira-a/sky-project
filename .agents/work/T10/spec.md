## Description

Implement `DELETE /api/v1/users/{username}` end to end, from the controller to the database. Only the admin deletes users. A regular user gets `403`, including for their own user. Deleting a user also deletes their external projects. The endpoint is documented in the controller, and the committed spec is regenerated.

**Endpoint**

- `DELETE /api/v1/users/{username}`, `ROLE_ADMIN` only. The rule is enforced in the security filter chain, before the controller.
- The path lookup ignores case. The path value is not validated: any value that does not match a user returns `404`.
- Response `204 No Content`, with no body.

| Error | Status | `type` |
| --- | --- | --- |
| No or wrong credentials | `401` | `about:blank` |
| Caller is not the admin | `403` | `about:blank` |
| User does not exist | `404` | `#user-not-found` |

- A regular user gets `403` whether the username exists or not, so the response reveals nothing about other users.
- Deleting is not repeated silently: a second delete of the same user returns `404`.
- The admin is not a row in `tb_user`, so the admin username returns `404`.
- After a user is deleted, their credentials no longer authenticate.

**Security configuration**

- The filter chain in `common.security` gains `DELETE /api/v1/users/**` as `ROLE_ADMIN` only.

**User feature**

- `user.api`: `UserController` gains the operation.
- `user.service`:
  - `UserService.deleteUser(String username)`, in one transaction. It takes no `Caller`, because the filter chain already allows only the admin;
  - it throws the `UserNotFoundException` from T09 when the user does not exist;
  - external projects are removed by the database cascade (`fk_tb_user_external_project_tb_user`), not by the service.

**API documentation**

- The operation is documented like the other user operations: `operationId`, summary, a description that states only the admin may call it and that the user's external projects are deleted too, every status with when it happens, and the `username` path parameter.
- `docs/api/openapi.yaml` is regenerated. The diff adds only this operation.

## Acceptance Criteria

Run on a clean clone with Docker running:

1. `./gradlew build` exits 0, including `ArchitectureTest`, `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest`.
2. Unit tests for `UserService.deleteUser` prove that:
   - an existing user is deleted, with the username in any letter case;
   - an unknown username throws `UserNotFoundException` and nothing is deleted.
3. Controller slice tests for `DELETE /api/v1/users/{username}` prove:
   - `204` with an empty body;
   - `404` with type `#user-not-found` when the service throws `UserNotFoundException`;
   - `401` without credentials;
   - `403` for a regular user.
4. `DeleteUserIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:
   - the admin deletes a user, a later `GET` by the admin returns `404`, and the deleted user's credentials now get `401`;
   - deleting a user removes their external projects from `tb_user_external_project`, and leaves other users' projects untouched;
   - a regular user gets `403` when deleting their own user, another existing user or an unknown username, and no user is deleted;
   - deleting the same user twice returns `204`, then `404`;
   - the admin username returns `404`;
   - a request without credentials returns `401`.
1. The `docs/api/openapi.yaml` diff contains only this endpoint.
2. Branch `feature/T10`, Conventional Commits, draft PR with the template filled in.

## Out of scope

- Updating users (T13).
- Soft delete or recovery of deleted users.

## Dependencies

- [[T09 - Retrieve user]]

## Related ADRs

- [[ADR-004 - Persistence and migrations]]
- [[ADR-006 - Authentication and authorization]]
- [[ADR-007 - API conventions]]
- [[ADR-008 - Testing strategy]]

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
