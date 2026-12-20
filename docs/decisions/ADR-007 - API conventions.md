## Context and Problem Statement

The brief asks for a RESTful API that follows best practices, "including proper HTTP methods, error handling, and response formats (e.g., JSON)", and evaluates API design on "clarity, consistency, and adherence to best practices". ADR-001 fixed Spring MVC on Spring Boot 4.2. ADR-005 removed internal ids from the API. A user acts on their own user and projects, and an admin acts on any user, so users must be addressable without exposing ids.

Which conventions do all endpoints follow for paths, methods, status codes, representations and errors?

## Decision Drivers

Constraints:

- **C-1** RESTful API with proper HTTP methods, error handling and JSON responses (brief).
- **C-2** Spring MVC on Spring Boot 4.2 (ADR-001).
- **C-3** No internal ids in the API (ADR-005).
- **C-4** A user acts on their own user and projects. An admin acts on any user.

Functional requirements (brief):

- **FR-1** Create, retrieve, update (optional) and delete a user.
- **FR-2** Add an external project to a user and retrieve a user's external projects.
- **FR-3** Basic auth.

Non-functional requirements:

- **NFR-1 Standards:** follow HTTP semantics (RFC 9110) and published standards over home-made formats.
- **NFR-2 Consistency:** every endpoint and every error has the same shape.
- **NFR-3 Client usability:** errors are machine-readable, with field-level detail for invalid input.
- **NFR-4 Security:** errors never leak internals or reveal whether another user exists, and requests cannot set fields the API does not accept.
- **NFR-5 Evolvability:** the API can grow without breaking existing clients.
- **NFR-6 Simplicity:** use what Spring provides, with little custom code.

## Considered Options

Decision A, error format:

1. **A1** RFC 9457 Problem Details (`application/problem+json`)
2. **A2** Custom error envelope (`{ "error": { "code", "message" } }`)
3. **A3** Spring Boot's default error body (`timestamp`, `status`, `error`, `path`)

Decision B, versioning:

1. **B1** Fixed path prefix `/api/v1`
2. **B2** Spring Framework 7 API versioning, resolved from a request header
3. **B3** No versioning

Decision C, updating a user:

1. **C1** `PUT` with the full set of editable fields
2. **C2** `PATCH` with JSON Merge Patch (RFC 7396)

Decision D, addressing users:

1. **D1** `/users/{username}`, with `404` for another user's resources
2. **D2** `/users/{username}`, with `403` for another user's resources
3. **D3** `/users/me` only

## Decision Outcome

Chosen options: "A1", "B1", "C1" and "D1".

- **A1:** the IETF standard, supported natively by Spring (NFR-1, NFR-6).
- **B1:** one visible version, no configuration, enough for one API version (NFR-6).
- **C1:** simple, idempotent, and needs no special null handling (NFR-6).
- **D1:** admins can reach any user, and other callers cannot tell whether a user exists (C-4, NFR-4).

### Concretely

**Resources and paths**

- Base path `/api/v1`.
- Plural nouns in kebab-case. No verbs in paths.
- A user is `/users/{username}`. Their projects are `/users/{username}/external-projects`, and one project is `/users/{username}/external-projects/{externalId}`.
- The username is the public identifier of a user, so it never changes after creation. Path lookups ignore case.

**Access to other users**

- An admin can act on any user.
- Any other caller can act only on their own user. A request for another user's resources returns `404`, the same response as a username that does not exist.
- `403` is only for operations that need a role the caller does not have, such as listing all users. It never depends on whether a user exists.

**Methods and status codes**

| Request | Success | Body |
| --- | --- | --- |
| `POST` create | `201 Created` with `Location` of the new resource | the created resource |
| `GET` | `200 OK` | the resource or collection |
| `PUT` replace | `200 OK` | the updated resource |
| `DELETE` | `204 No Content` | none |

- Every created resource has a `GET` endpoint, so `Location` always points somewhere real.

| Status                       | When                                                                     |
| ---------------------------- | ------------------------------------------------------------------------ |
| `400 Bad Request`            | malformed JSON, unknown fields, wrong types, failed validation           |
| `401 Unauthorized`           | missing or invalid credentials, with the `WWW-Authenticate` header       |
| `403 Forbidden`              | authenticated, but the operation needs a role the caller lacks           |
| `404 Not Found`              | resource or route does not exist, or belongs to another user             |
| `405 Method Not Allowed`     | method not supported on the path                                         |
| `406 Not Acceptable`         | client does not accept `application/json`                                |
| `409 Conflict`               | duplicate email, username or external project id, or a concurrent update |
| `415 Unsupported Media Type` | request body is not `application/json`                                   |
| `500 Internal Server Error`  | anything unexpected                                                      |

**Representations**

- Requests and responses are `application/json`. Errors are `application/problem+json`.
- Request and response bodies are DTO records, separate per operation (`CreateUserRequest`, `UserResponse`).
- Property names are camelCase. Timestamps are ISO-8601 in UTC.
- Null fields are included, so a response always has the same shape.
- Collections are wrapped in an object: `{ "items": [ ... ] }`. Paging or totals can be added later without breaking clients.
- Unknown request fields are rejected: `spring.jackson.deserialization.fail-on-unknown-properties: true`. Spring Boot and Jackson 3 both ignore them by default.
- Responses never contain passwords, password hashes or internal ids.

**Errors**

- Every error, including `401`, `403`, `404` for unknown routes and `500`, is a `ProblemDetail` with `type`, `title`, `status`, `detail` and `instance`.
- `spring.mvc.problemdetails.enabled: true`, plus one `@RestControllerAdvice` extending `ResponseEntityExceptionHandler` for domain exceptions.
- `type` is `about:blank` for plain HTTP errors. Domain errors use an absolute URI to their documentation, for example `https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md#email-already-registered`.
- `instance` is the request path. Set it explicitly, because Spring Framework 7.1 no longer fills it in.
- Validation errors add an `errors` member: `[{ "field": "email", "message": "must be a well-formed email address" }]`.
- `detail` is written for the client. It never contains stack traces, exception class names, SQL or constraint names.
- A `500` always has a generic `detail`.

### Consequences

- Good, because clients get one error format, defined by an IETF standard, with a stable `type` to switch on (NFR-1, NFR-2, NFR-3).
- Good, because Spring renders its own exceptions as Problem Details, so little custom code is needed (NFR-6).
- Good, because rejecting unknown fields stops clients from setting fields the API does not expose (NFR-4).
- Good, because wrapped collections and a versioned path let the API grow without breaking clients (NFR-5).
- Good, because admins use the same paths as users, and non-admins cannot discover other usernames (C-4, NFR-4).
- Bad, because `PUT` makes clients send every editable field, even to change one (FR-1).
- Bad, because rejecting unknown fields is stricter than most APIs. A client that sends an extra field gets a `400` (NFR-5).
- Bad, because usernames can never change, since they appear in URLs (C-4).
- Bad, because a `404` hides a permission problem, which makes some client errors harder to diagnose (NFR-3).
- Bad, because `401` and `403` come from the security filter chain, not the controller advice, so they need their own Problem Details handlers (NFR-2).

### Confirmation

- Controller tests assert status, headers (`Location`, `Content-Type`) and the `ProblemDetail` body for every error path.
- A test sends an unknown field and asserts `400`.
- A test asserts that `401`, `403` and an unknown route return `application/problem+json`.
- A test asserts that a non-admin requesting another user gets a `404` identical to an unknown username, and that an admin gets `200`.
- Code review checks paths, methods and status codes against the tables above.

## Pros and Cons of the Options

### Decision A

| Driver | A1 Problem Details | A2 Custom envelope | A3 Boot default |
| --- | --- | --- | --- |
| NFR-1 Standards | Good | Fails | Fails |
| NFR-2 Consistency | Good | Good | Weaker |
| NFR-3 Client usability | Good | Good | Weaker |
| NFR-6 Simplicity | Good | More code | Good |

#### A1 RFC 9457 Problem Details

- Good, because it is an IETF standard with its own media type (NFR-1).
- Good, because Spring Framework and Spring Boot support it out of the box (NFR-6).
- Good, because extension members carry extra data such as field errors (NFR-3).
- Bad, because domain problem types need documented URIs (NFR-3).

#### A2 Custom error envelope

- Good, because it can be shaped exactly as wanted (NFR-3).
- Bad, because it is a home-made format every client must learn (NFR-1).
- Bad, because Spring's own exceptions must be mapped to it by hand (NFR-6).

#### A3 Spring Boot default error body

- Good, because it needs no code (NFR-6).
- Bad, because it is not a standard and has no problem type to switch on (NFR-1, NFR-3).
- Bad, because domain errors would still need custom handling, so formats would mix (NFR-2).

### Decision B

| Driver | B1 Path prefix | B2 Header version | B3 None |
| --- | --- | --- | --- |
| NFR-5 Evolvability | Good | Good | Fails |
| NFR-6 Simplicity | Good | Weaker | Good |

#### B1 Fixed path prefix `/api/v1`

- Good, because the version is visible in every URL, logs and docs (NFR-6).
- Good, because a `v2` can sit next to `v1` (NFR-5).
- Bad, because a new version duplicates routes (NFR-6).

#### B2 Spring Framework 7 API versioning, by header

- Good, because Spring routes by version natively, and URLs stay stable (NFR-5).
- Bad, because the version is hidden from URLs and needs configuration, which a single-version API does not need (NFR-6).

#### B3 No versioning

- Good, because there is nothing to configure (NFR-6).
- Bad, because the first breaking change breaks every client (NFR-5).

### Decision C

| Driver | C1 `PUT` | C2 `PATCH` Merge Patch |
| --- | --- | --- |
| NFR-1 Standards | Good | Good |
| NFR-3 Client usability | Weaker | Good |
| NFR-6 Simplicity | Good | Weaker |

#### C1 `PUT` with all editable fields

- Good, because it is idempotent and maps to one request record (NFR-1, NFR-6).
- Good, because `null` simply means "no value", with no special case (NFR-6).
- Bad, because clients send every editable field to change one (NFR-3).

#### C2 `PATCH` with JSON Merge Patch

- Good, because clients send only what changes (NFR-3).
- Bad, because Merge Patch uses `null` to remove a field. The server must tell "absent" from "null", which plain records cannot do, so it needs a JSON tree or wrapper types (NFR-6).

### Decision D

| Driver | D1 Username, 404 | D2 Username, 403 | D3 `/users/me` only |
| --- | --- | --- | --- |
| C-4 Admin access | Good | Good | Fails |
| NFR-2 Consistency | Good | Good | Good |
| NFR-4 Security | Good | Weaker | Good |

#### D1 `/users/{username}`, `404` for others

- Good, because every user has a path, so admins act on any user with the same endpoints (C-4).
- Good, because a non-admin gets the same answer for an existing and a missing user, so usernames cannot be enumerated (NFR-4).
- Bad, because the username must be immutable (C-4).

#### D2 `/users/{username}`, `403` for others

- Good, because the status code states the real reason (NFR-3).
- Bad, because `403` confirms that a username exists, so any logged-in caller can enumerate usernames (NFR-4).

#### D3 `/users/me` only

- Good, because no user identifier appears in the API (NFR-4).
- Bad, because an admin has no way to address another user (C-4).
