## Context and Problem Statement

ADR-008 asks every controller slice test class to cover `404`, `415` and `406`, and ADR-007 asks controller tests to assert every error path. In practice each endpoint repeats the same tests for behavior that Spring, Jackson and the global configuration own: malformed JSON, unknown fields, media types and wrong credentials. These tests do not depend on the endpoint, so they add run time and maintenance without finding new defects. Which behavior do endpoint tests check?

## Decision Drivers

- **NFR-1 Relevance:** a test fails because of a defect in the code it is about.
- **NFR-2 Fast feedback:** the suite stays small and fast as endpoints are added (ADR-008).
- **NFR-3 Security:** the role rules of every endpoint stay tested (ADR-006).

## Considered Options

1. Every endpoint tests every error status (ADR-008 as written).
2. Endpoint tests check feature behavior and role rules. Generic behavior is tested once for the whole API.

## Decision Outcome

Chosen option: 2. Supersedes the parts of ADR-008 "Controller slice tests" that require `415` and `406` per endpoint, and refines the ADR-007 Confirmation "Controller tests assert ... the ProblemDetail body for every error path" to every feature error path.

### Concretely

- Slice tests per endpoint: success (status, headers, body), each validation rule of its request, each domain error (`type`, status, body), `404` when its service throws not-found, and its role rules: `401` without credentials and `403` for each role it does not allow.
- Integration tests per use case: the main flow, the failures that depend on the database, and the role rules through real Basic authentication.
- Generic behavior is tested once: `GlobalExceptionHandlerTest` for malformed JSON, unknown fields, wrong types, unknown routes, `405`, `406`, `415` and `500`; `AuthenticationIntegrationTest` for wrong credentials, the `401` body and the Basic challenge.
- Responses that a slice test checks never contain the password or its hash.

### Consequences

- Good, because each test fails only for a defect in its own feature (NFR-1).
- Good, because the suite grows with features, not with features times generic statuses (NFR-2).
- Good, because role rules are still tested per endpoint, in a slice and through real HTTP (NFR-3).
- Bad, because a controller that overrides generic behavior, for example with its own `consumes`, needs its own test, and review has to notice it.

### Confirmation

- Code review rejects endpoint tests that repeat a case listed under generic behavior.
- A deliberate break of a role rule, such as opening `POST /api/v1/users`, still fails a slice test and an integration test.
