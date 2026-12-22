## Description

Implement `POST /api/v1/users` end to end, from the controller to the database. Only the admin can call it. This is the first controller, so the task also sets up API documentation generated from code with springdoc. The generated spec is committed under `docs/api`, and every later endpoint task extends it.

**Endpoint**

- `POST /api/v1/users`, `ROLE_ADMIN` only (ADR-006, enforced by the filter chain from T07).
- Request `CreateUserRequest`:

| Field      | Required | Rules                                                                                  |
| ---------- | -------- | -------------------------------------------------------------------------------------- |
| `username` | yes      | 3 to 50 characters, letters, digits, `.`, `_` and `-`, starting with a letter or digit |
| `email`    | yes      | valid email, at most 200 characters                                                    |
| `password` | yes      | 15 to 64 characters, at most 72 bytes in UTF-8                                         |
| `name`     | no       | at most 120 characters                                                                 |

- Response `201 Created`, with `Location: /api/v1/users/{username}` and a `UserResponse` body with `username`, `email` and `name`. No id, password or hash.
- Username and email are stored as given. Uniqueness ignores case.

| Error                                                               | Status | `type`                                          |
| ------------------------------------------------------------------- | ------ | ----------------------------------------------- |
| Invalid or missing field, unknown field, malformed JSON             | `400`  | `about:blank`, with `errors` for invalid fields |
| No or wrong credentials                                             | `401`  | `about:blank`                                   |
| Caller is not the admin                                             | `403`  | `about:blank`                                   |
| Username already taken, ignoring case, including the admin username | `409`  | `#username-already-taken`                       |
| Email already registered, ignoring case                             | `409`  | `#email-already-registered`                     |
| Body is not `application/json`                                      | `415`  | `about:blank`                                   |

**User feature**

- `user.api`: `UserController`, `CreateUserRequest`, `UserResponse`, and the mapping between them and the service records.
- `user.service`:
  - `UserService.createUser(CreateUserCommand)` returns `UserResult`. It hashes the password with the `PasswordEncoder`, saves the user in one transaction, and returns the result without the hash;
  - the admin username is rejected before anything is saved;
  - duplicates are decided by the database. A unique index violation is translated into the domain exception by its constraint name (`uk_tb_user_username`, `uk_tb_user_email`). Any other violation is not translated;
  - `UserException` extends `ApiException`, and `UsernameAlreadyTakenException` and `EmailAlreadyRegisteredException` extend it.
- `docs/api/problems.md` gains both slugs.

**API documentation with springdoc**

- Add springdoc-openapi (the 3.x line, for Spring Boot 4) without Swagger UI. Swagger UI belongs to T19.
- One OpenAPI configuration in `common`, which declares:
  - title, version and description, with a link to `docs/api/problems.md`;
  - HTTP Basic as the security scheme for every operation;
  - `ProblemDetail` and `ValidationProblem` schemas, and reusable error responses for `400`, `401`, `403`, `404`, `409`, `415` and `500` as `application/problem+json`.
- `/v3/api-docs` stays behind authentication. Only health is public (ADR-006).
- The controller documents the API for a reader who never sees the code:
  - a tag with a description of the users resource;
  - each operation has an `operationId`, a summary and a description that says who may call it, what it does and what it returns;
  - every status the operation can return is listed, with a description of when it happens;
  - every DTO field has a description, an example and its constraints.
- Documentation annotations are used only in `..api..` packages and the OpenAPI configuration.

**Committed spec**

- The generated spec is committed as `docs/api/openapi.yaml`, with stable ordering so that diffs only show real changes.
- `OpenApiSpecIntegrationTest` starts the application, fetches the spec and fails if it differs from the committed file. The failure message says how to regenerate it.
- One documented command regenerates `docs/api/openapi.yaml`.
- `OpenApiConventionsTest` reads the generated spec and fails if an operation is missing an `operationId`, a tag, a summary or a description, does not document `401`, returns a `4xx` or `5xx` that is not `application/problem+json`, or has a request or response body field without a description.
- This behavior needs to be added to AGENTS.md

## Acceptance Criteria

Run on a clean clone with Docker running:

1. `./gradlew build` exits 0.
2. `ArchitectureTest` passes, including a new rule: `io.swagger..` annotations are only used in `..api..` packages and the OpenAPI configuration.
3. Unit tests for `UserService` prove that:
   - the password is hashed before saving, and the result never contains the hash;
   - the admin username, in any letter case, is rejected and nothing is saved;
   - a violation of `uk_tb_user_username` becomes `UsernameAlreadyTakenException`, and of `uk_tb_user_email` becomes `EmailAlreadyRegisteredException`;
   - any other data integrity violation is rethrown unchanged.
4. Controller slice tests for `POST /api/v1/users` prove:
   - `201` with `Location` and the response body, and the body never contains `password`;
   - `400` with one `errors` entry per invalid field, for each rule in the request table;
   - `401` without credentials and `403` for a regular user;
   - `409` with the right `type` for each domain exception.

5. `CreateUserIntegrationTest` (real HTTP, real Basic authentication, PostgreSQL in Testcontainers) proves that:
   - the admin creates a user, the row stores a `{bcrypt}` hash, and the new user can authenticate with their password;
   - a username or email that differs only in letter case returns `409`;
   - the admin username returns `409`;
   - a regular user gets `403`, and a request without credentials gets `401`;
   - two concurrent requests with the same username return one `201` and one `409`.
6. `docs/api/openapi.yaml` is committed. `OpenApiSpecIntegrationTest` and `OpenApiConventionsTest` pass.
7. Changing a documented field, for example renaming `email` in `UserResponse`, makes `OpenApiSpecIntegrationTest` fail until the spec is regenerated.
8. `docs/api/problems.md` lists `username-already-taken` and `email-already-registered`.
9. `AGENTS.md` gains an "API contract" section: every endpoint is documented in its controller, the spec is regenerated and committed in the same PR, and the `openapi.yaml` diff shows exactly the endpoint changes.
10. Branch `feature/T08`, Conventional Commits, draft PR with the template filled in, and the new dependencies listed under "Notes for reviewers".

## Out of scope

- `GET /api/v1/users/{username}`. The `Location` header points to it, and T09 adds it.
- Swagger UI and the `.http` collection (T19).

## Dependencies

- [[T07 - Basic auth]]

## Related ADRs

- [[ADR-002 - Architecture and quality gates]]
- [[ADR-004 - Persistence and migrations]]
- [[ADR-006 - Authentication and authorization]]
- [[ADR-007 - API conventions]]
- [[ADR-008 - Testing strategy]]

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
