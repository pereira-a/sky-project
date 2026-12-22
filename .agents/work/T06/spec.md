## Description

Set up the common error handling in `common.error`, following ADR-007: every error is an RFC 9457 `ProblemDetail` served as `application/problem+json`. This task builds the mechanism only. It defines no feature exceptions. A later task adds a domain error, such as user not found, by creating one exception class and documenting it, without changing the handler.

**Configuration**

- `spring.mvc.problemdetails.enabled: true`.
- `spring.jackson.deserialization.fail-on-unknown-properties: true`.
- `sky.problems.base-uri`, the base URI of the problem catalogue: `https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md`.

**Extension point**

- `ApiException`: an abstract `RuntimeException` in `common.error`. A subclass states its HTTP status, a problem slug, a title and a client-facing detail.
- The problem `type` of a domain error is `<base-uri>#<slug>`, for example `...problems.md#user-not-found`.
- Each feature adds one base exception that extends `ApiException`, and concrete exceptions extend that base. None are created in this task.
- `docs/api/problems.md` holds the catalogue. This task creates it with an explanation of the format and an empty list. Each new slug gets an entry, with its status, title and when it happens.

**Handler**

One `@RestControllerAdvice` extending `ResponseEntityExceptionHandler`:

| Source | Status | `type` | Notes |
| --- | --- | --- | --- |
| `ApiException` subclass | from the exception | `<base-uri>#<slug>` | title and detail from the exception |
| Bean validation failure on body or parameters | `400` | `about:blank` | adds `errors: [{ "field", "message" }]` |
| Malformed JSON, unknown field, wrong type | `400` | `about:blank` | generic detail, no parser messages |
| Unknown route | `404` | `about:blank` | |
| Method, media type and other Spring MVC errors | `405`, `406`, `415`, ... | `about:blank` | as Spring renders them |
| Any other exception | `500` | `about:blank` | generic detail, logged with stack trace |

- Every response sets `instance` to the request path.
- `detail` never contains stack traces, exception class names, SQL, constraint names or input values that could be sensitive.
- `4xx` errors are logged without a stack trace. `5xx` errors are logged at `ERROR` with the stack trace.

**For code outside Spring MVC**

- A component in `common.error` that writes a `ProblemDetail` to an `HttpServletResponse` in the same format. The security filters use it for `401` and `403`.

**Architecture rule**

- `ArchitectureTest` gains one rule: subclasses of `ApiException` reside in `..service..` packages or in `common.error`.

## Acceptance Criteria

1. `./gradlew build` exits 0.
2. `ArchitectureTest` passes, including the new rule.
3. Controller slice tests, using a controller that exists only in the test sources, prove that:
   - a thrown `ApiException` subclass returns its status, `type` built from the base URI and slug, title, detail and `instance`;
   - a body that fails validation returns `400` with one `errors` entry per invalid field;
   - malformed JSON, an unknown field and a wrong type each return `400` with a generic detail;
   - an unknown route returns `404`, an unsupported method `405`, a wrong `Accept` `406` and a wrong `Content-Type` `415`;
   - an unexpected exception returns `500` with a generic detail and no exception class name or message;
   - every error response is `application/problem+json` and has `instance` set to the request path.
4. A unit test proves that the servlet response writer produces the same body and content type as the controller advice.
5. Adding a new `ApiException` subclass in a test needs no change to the handler to be rendered correctly.
6. `docs/api/problems.md` exists and explains how to add an entry.
7. Production code changes only in `common.error`, `application.yml` and `docs/api/problems.md`.
8. Branch `feature/T06`, Conventional Commits, draft PR with the template filled in.

## Out of scope

- Feature exceptions such as user not found or email already registered. Each feature task adds its own.
- The `401` and `403` handlers of the security filter chain.
- Translating database exceptions into domain exceptions. That happens in the services.

## Dependencies

- [[T03 - API contract]]

## Related ADRs

- [[ADR-002 - Architecture and quality gates]]
- [[ADR-007 - API conventions]]
- [[ADR-008 - Testing strategy]]

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
