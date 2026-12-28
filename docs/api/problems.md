# Problem catalogue

Errors from this API follow RFC 9457 (Problem Details for HTTP APIs). Every error response has the media type `application/problem+json` and these members:

| Member | Description |
|--------|-------------|
| `type` | A URI that identifies the problem type. Plain HTTP errors use `about:blank`. Domain errors use `<base-uri>#<slug>`, where `<base-uri>` is the `sky.problems.base-uri` property. |
| `title` | A short, human-readable summary of the problem type. |
| `status` | The HTTP status code. |
| `detail` | A human-readable explanation for this occurrence, written for the client. It never contains stack traces, exception class names, SQL, constraint names or sensitive input values. |
| `instance` | The request path that caused the error. |
| `errors` | Optional. Present on validation errors. Each entry has `field` and `message`. |

## How to add an entry

1. Add one base exception per feature in the feature's `service` package. It extends `ApiException` and states its HTTP status, slug, title and client-facing detail. Concrete exceptions extend that base.
2. Add a row to the table below with the slug, the HTTP status, the title and when the error happens.
3. The problem `type` becomes `<base-uri>#<slug>`, so the slug matches the anchor `#<slug>` of this section.

## Catalogue

| Slug | Status | Title | When it happens |
|------|--------|-------|-----------------|
| `email-already-registered` | 409 | Email already registered | A user with the same email, ignoring letter case, exists. |
| `external-project-already-exists` | 409 | External project already exists | The user already has an external project with the same `externalId`. The comparison uses letter case. |
| `user-concurrent-update` | 409 | User concurrent update | Another request changed the user during the update. The client gets the user again and repeats the update. |
| `user-not-found` | 404 | User not found | No user with the username exists, ignoring letter case, or the user belongs to a different caller and the caller is not the admin. |
| `username-already-taken` | 409 | Username already taken | A user with the same username, ignoring letter case, exists, or the username is the admin username. |
