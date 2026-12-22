## Context and Problem Statement

The brief asks for at least basic auth. ADR-007 addresses users by username, answers `404` when a caller asks for another user's resources, and keeps `403` for operations that need a role. Only the admin creates and deletes users, and the admin can act on any user. Every other account is a regular user.

How does a request get authenticated, how are passwords stored and checked, and how does the application tell an admin from a regular user?

## Decision Drivers

Constraints:

- **C-1** At least basic auth (brief).
- **C-2** Spring MVC on Spring Boot 4.2, with Spring Security 7 (ADR-001).
- **C-3** Users are addressed by username. Another user's resources return `404`, role-gated operations return `403`, and errors are problem details (ADR-007).
- **C-4** Only the health endpoint is public. Every other endpoint needs authentication.
- **C-5** Secrets come from environment variables, never from the repository.

Functional requirements:

- **FR-1** The admin creates and deletes users. A user reads and updates their own user.
- **FR-2** A user adds and lists their own external projects.
- **FR-3** There is exactly one admin, and no API creates or promotes admins.

Non-functional requirements:

- **NFR-1 Security:** passwords are stored with an adaptive one-way hash, and responses do not reveal whether a username exists.
- **NFR-2 Standards:** follow RFC 7617 (Basic), the OWASP Password Storage Cheat Sheet and NIST SP 800-63B.
- **NFR-3 Simplicity:** use what Spring Security provides, with no extra services.
- **NFR-4 Testability:** every rule can be checked with slice and integration tests.
- **NFR-5 Performance:** the cost of authenticating one request stays small and bounded.

## Considered Options

Decision A, authentication scheme:

1. **A1** HTTP Basic on every request, stateless
2. **A2** HTTP Basic once, then a server session cookie
3. **A3** HTTP Basic at a token endpoint, then a signed bearer token (JWT)
4. **A4** OAuth 2.0 / OpenID Connect with an external identity provider

Decision B, password hashing:

1. **B1** `DelegatingPasswordEncoder` with bcrypt (Spring Security default)
2. **B2** `DelegatingPasswordEncoder` with Argon2id
3. **B3** `DelegatingPasswordEncoder` with PBKDF2

Decision C, the admin:

1. **C1** One static admin account defined in configuration, with the `ADMIN` role
2. **C2** A `role` column on the user table, with the admin row seeded at startup
3. **C3** A regular user whose username matches a configured value, checked by name

Decision D, where ownership is enforced:

1. **D1** In the service layer, against the authenticated caller
2. **D2** Method security (`@PreAuthorize`) on the service or controller
3. **D3** Request rules in the security filter chain, using path variables

## Decision Outcome

Chosen options: "A1", "B1", "C1" and "D1".

- **A1:** it is the basic auth the brief asks for, with nothing to issue or revoke (C-1, NFR-3).
- **B1:** an adaptive hash that is cheap on memory, which matters when every request checks a password (NFR-1, NFR-5).
- **C1:** admin is a role held by one account that exists from startup, so users can be created, and the API cannot create, change or delete it (FR-1, FR-3, C-5).
- **D1:** the only option that gives the same `404` for another user and a missing one (C-3, NFR-1).

### Authentication flow

1. The client sends `Authorization: Basic base64(username:password)` on every request.
2. `BasicAuthenticationFilter` decodes the header and passes the username and password to `DaoAuthenticationProvider`.
3. `UserDetailsService` looks the username up, ignoring case:
   - the configured admin username returns the admin account with `ROLE_ADMIN`;
   - any other username is loaded from the user table with `ROLE_USER`;
   - an unknown username throws `UsernameNotFoundException`. The provider still runs a password hash, so the response time does not reveal whether the user exists.
4. `DelegatingPasswordEncoder` reads the `{bcrypt}` prefix of the stored hash and checks the password with `BCryptPasswordEncoder`.
5. On success the authentication lives in the security context for this request only. No session is created.
6. On failure the response is `401` with `WWW-Authenticate: Basic realm="sky"` and a problem detail body. Unknown username and wrong password get the same response.

### Authorization rules

- Only the health endpoint is open. Everything else needs authentication.
- Endpoints for the admin only, `POST /api/v1/users`, listing all users and `DELETE /api/v1/users/{username}`, require `ROLE_ADMIN` in the filter chain. A regular user gets `403`.
- For every path with `{username}` that a regular user may call, the service checks the caller: the admin, or the user whose username matches, ignoring case. Anyone else gets the feature's not-found exception, so the response equals a missing user. Admin-only operations such as `DELETE /api/v1/users/{username}` are enforced in the filter chain, so their service methods take no `Caller`.
- Authorization always checks the role. Code never compares a username with the admin username.

### Concretely

- Security configuration: `httpBasic`, `SessionCreationPolicy.STATELESS`, request cache, form login and logout disabled. CSRF protection is disabled, see Consequences.
- An `AuthenticationEntryPoint` and an `AccessDeniedHandler` write `401` and `403` as `application/problem+json`.
- Password encoder bean: `PasswordEncoderFactories.createDelegatingPasswordEncoder()`. It stores `{bcrypt}` hashes with strength 10, which fit `password_hash varchar(255)`.
- Password rules on create and update: 15 to 64 characters, and at most 72 bytes in UTF-8. A longer password is rejected with `400`, never truncated.
- Admin settings: `sky.security.admin.username` and `sky.security.admin.password-hash`, read from `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH`. The hash is stored in `{id}` format, never as plain text. The application does not start if either is missing.
- The admin is not a row in the user table. It has no user resource and no external projects. Creating a user with the admin username, in any case, returns `409`, the same as any taken username.
- There is no self-registration. A new user gets their username and initial password from the admin.
- Changing the admin password means a new hash in the environment and a restart.
- Controllers build a `Caller` record (username, admin flag) from the authenticated principal and pass it to the service methods that a regular user may call. Services do not depend on Spring Security types.
- Regular users are loaded through the user service, never through the user repository from outside the feature.

### Consequences

- Good, because the scheme is a published standard that any HTTP client supports, with no token store, signing key or extra service (C-1, NFR-2, NFR-3).
- Good, because passwords are only stored as salted adaptive hashes, and the encoder can move to another algorithm later without resetting existing hashes (NFR-1).
- Good, because unknown usernames, wrong passwords and other users' resources all look the same to the caller (NFR-1, C-3).
- Good, because the admin cannot be created, promoted or deleted through the API, and its secret lives in the environment (FR-3, C-5).
- Good, because no anonymous request can write data, so there is no open sign-up to abuse (C-4, NFR-1).
- Good, because ownership checks are plain service code, covered by unit tests without a Spring context (NFR-4).
- Bad, because every request runs a bcrypt check, so each authenticated request costs a password hash (NFR-5).
- Bad, because Basic sends the password on every request in a reversible encoding. Any deployment outside a local machine needs TLS (NFR-1).
- Bad, because browsers resend Basic credentials automatically, so a browser client would be exposed to CSRF. The API targets non-browser clients, accepts only `application/json` bodies and has no CORS rules, which blocks cross-site forms and cross-origin JSON calls (NFR-1).
- Bad, because every service method with a username that a regular user can reach must check the caller. A missing check is a broken object level authorization bug, and only tests and review catch it (NFR-1, NFR-4). Admin-only operations rely on the filter-chain rule instead of a service check.
- Bad, because the admin chooses each new user's initial password, and nothing forces the user to change it (NFR-1).
- Bad, because there is no logout, lockout or rate limit. A client stops sending credentials to log out, and brute force protection is out of scope (NFR-1).

### Confirmation

- A request without credentials returns `401` with `WWW-Authenticate: Basic` and a problem detail body.
- A wrong password and an unknown username return identical `401` responses.
- A regular user requesting another user gets a `404` identical to an unknown username. The admin gets `200` on the same request.
- `POST /api/v1/users` returns `401` without credentials, `403` for a regular user and `201` for the admin.
- `DELETE /api/v1/users/{username}` returns `401` without credentials, `403` for a regular user (including for their own user) and `204` for the admin when the user exists.
- A regular user calling any other admin-only endpoint gets `403`.
- The admin creating a user stores a hash that starts with `{bcrypt}`, and no response contains the password or the hash.
- Passwords of 14 characters and of 73 bytes are rejected with `400`.
- The admin creating a user with the admin username in any case gets `409`.
- No response sets a cookie.
- The application fails to start when either admin variable is missing.
- Code review checks that every service method with a username parameter that a regular user can reach checks the caller, and that every admin-only operation is enforced in the filter chain.

## Pros and Cons of the Options

### Decision A

| Driver | A1 Basic, stateless | A2 Basic, then session | A3 Bearer JWT | A4 External IdP |
| --- | --- | --- | --- | --- |
| C-1 Basic auth | Meets | Meets | Meets at the token endpoint | More than needed |
| NFR-1 Security | Needs TLS | Needs CSRF protection | Good, needs key and expiry handling | Good |
| NFR-3 Simplicity | Good | Good | Token issuing and signing keys | Extra service |
| NFR-5 Performance | Hash per request | Hash once per session | Hash once per token | Hash at the provider |

#### A1 HTTP Basic, stateless

- Good, because it is RFC 7617 and works with any client, curl included (C-1, NFR-2).
- Good, because nothing is stored between requests, so there is nothing to expire, revoke or share between instances (NFR-3).
- Bad, because the password travels on every request and is hashed on every request (NFR-1, NFR-5).

#### A2 HTTP Basic, then a server session

- Good, because the password is checked once per session (NFR-5).
- Bad, because a session cookie brings CSRF protection, session storage, and sticky sessions or a shared store for more instances (NFR-1, NFR-3).

#### A3 Bearer JWT

- Good, because the password is sent once and the token is checked without a database call (NFR-5).
- Bad, because it adds a token endpoint, a signing key, expiry and refresh. A token cannot be revoked before it expires without a deny list (NFR-1, NFR-3).
- Bad, because clients use two schemes, Basic for the token and Bearer for the API (NFR-3).

#### A4 External identity provider

- Good, because credential storage, MFA and lockout move to a dedicated product (NFR-1).
- Bad, because it adds a service to run and configure, far more than basic auth needs (C-1, NFR-3).

### Decision B

| Driver | B1 bcrypt | B2 Argon2id | B3 PBKDF2 |
| --- | --- | --- | --- |
| NFR-1 Security | Good, cost 10 or more | Best | Good with 600,000 iterations |
| NFR-2 Standards | OWASP: for legacy systems | OWASP first choice | OWASP: for FIPS-140 |
| NFR-3 Simplicity | Default, no dependency | Extra dependency | No dependency |
| NFR-5 Performance | About 4 KB per hash | At least 19 MiB per hash | CPU only |

#### B1 bcrypt

- Good, because it is the default of `DelegatingPasswordEncoder`, with no extra dependency (NFR-3).
- Good, because it uses about 4 KB of memory per hash, so concurrent requests that each check a password do not pile up memory (NFR-5).
- Bad, because OWASP ranks it behind Argon2id and scrypt for new systems (NFR-2).
- Bad, because it only reads 72 bytes, so long passwords must be rejected (NFR-1).

#### B2 Argon2id

- Good, because it is memory-hard and OWASP's first choice (NFR-1, NFR-2).
- Bad, because Spring's encoder needs Bouncy Castle (NFR-3).
- Bad, because each check needs at least 19 MiB, and with Basic every request runs one, so memory grows with concurrent requests (NFR-5).

#### B3 PBKDF2

- Good, because it is built into the JDK and FIPS-140 approved (NFR-3).
- Bad, because it is not memory-hard, so GPUs crack it faster than bcrypt or Argon2id at a similar cost (NFR-1).

### Decision C

| Driver | C1 Static admin in config | C2 Role column, seeded | C3 Username check |
| --- | --- | --- | --- |
| FR-3 One admin, no admin API | Good | Good | Good |
| C-5 Secrets in environment | Good | Good, seeding needs it too | Good |
| NFR-1 Security | Good | Good | Weaker |
| NFR-3 Simplicity | No schema change | Schema change and seeding | No schema change |

#### C1 One static admin in configuration

- Good, because admin is a role, so authorization reads the same as with more roles later (NFR-4).
- Good, because the admin exists as soon as the application starts, so the first user can be created without seeding (FR-1).
- Good, because no schema change, migration or seeding is needed, and no API path can make a user an admin (FR-3, NFR-3).
- Bad, because there are two sources of accounts, and the admin username must be reserved at user creation (NFR-3).
- Bad, because changing the admin password needs a restart (FR-3).

#### C2 Role column, admin seeded at startup

- Good, because all accounts live in one table, and more admins only need data (FR-3).
- Bad, because it adds a column, startup seeding with a secret, and a rule that no API sets the column, for one row (NFR-3).

#### C3 Regular user checked by username

- Good, because it needs nothing new (NFR-3).
- Bad, because no admin exists until a user with that username is created, and only an admin can create users, so it needs seeding anyway (FR-1).
- Bad, because authorization compares names instead of roles, spread through the code (NFR-4).

### Decision D

| Driver | D1 Service layer | D2 `@PreAuthorize` | D3 Filter chain rules |
| --- | --- | --- | --- |
| C-3 `404` for other users | Good | Needs a custom denial handler | Needs a custom denial handler |
| NFR-3 Simplicity | Good | Good | Good |
| NFR-4 Testability | Unit tests | Needs a Spring context | Needs a Spring context |

#### D1 Service layer

- Good, because the check throws the same exception as a missing user, so the `404` is identical (C-3, NFR-1).
- Good, because it is plain Java, unit-tested without Spring (NFR-4).
- Bad, because each method must call the check, and nothing enforces it at compile time (NFR-1).

#### D2 Method security

- Good, because the rule sits on the method as an annotation, visible in review (NFR-3).
- Bad, because a denial is `403` by default. Returning `404` needs `@HandleAuthorizationDenied` or a custom handler (C-3).

#### D3 Filter chain rules

- Good, because all access rules are in one class (NFR-3).
- Bad, because a denial is `403`, and path patterns must stay in sync with the controllers (C-3, NFR-4).
