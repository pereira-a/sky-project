## Description

Set up authentication and authorization as ADR-006 decides: stateless HTTP Basic on every endpoint except health, passwords checked with the `DelegatingPasswordEncoder`, one static admin from configuration with `ROLE_ADMIN`, regular users from `tb_user` with `ROLE_USER`, and `401` and `403` as problem details. It also provides what later endpoints need to check ownership. No user or external project endpoints.

**Dependencies**

- `spring-boot-starter-security`, and `spring-boot-starter-security-test` for tests.
- `spring-boot-starter-actuator`, exposing only the `health` endpoint over HTTP, with `show-details: never`.

**Admin configuration**

- `sky.security.admin.username` and `sky.security.admin.password-hash`, bound to a validated `@ConfigurationProperties` record in `common.security`.
- `application.yml` reads them from `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH`.
- Task should define in the local tooling (mise, sdkman), default environment variables to set up easily the local environment with a default admin user.
- Tests supply their own admin values without shadowing `application.yml`.

**Security configuration (`common.security`)**

- One `SecurityFilterChain`:
  - `httpBasic` with realm `sky`;
  - `SessionCreationPolicy.STATELESS`;
  - CSRF, form login, logout and the request cache disabled;
  - no CORS configuration.
- Request rules, in order:
  - `/actuator/health/**` is open;
  - `POST /api/v1/users` and `GET /api/v1/users` need `ROLE_ADMIN`;
  - every other request needs authentication.
- A `PasswordEncoder` bean from `PasswordEncoderFactories.createDelegatingPasswordEncoder()`.
- An `AuthenticationEntryPoint` writes `401` with `WWW-Authenticate: Basic realm="sky"`. An `AccessDeniedHandler` writes `403`. Both use `application/problem+json` and the problem detail format from T06.
- A `UserDetailsService`. Its behaviour:
  - the admin username, ignoring case, returns the admin with `ROLE_ADMIN`;
  - any other username is looked up through `CredentialsLookup` and returned with `ROLE_USER`;
  - when the lookup finds nothing, it throws `UsernameNotFoundException`.
- `CredentialsLookup`: an interface in `common.security` that returns the stored username and password hash for a username, ignoring case. It uses no Spring Security types.
- `Caller`: a record in `common.security` with `username` and `admin`. `canAccess(String username)` is true for the admin, or when the username matches, ignoring case.
- A `HandlerMethodArgumentResolver` that turns the authenticated principal into a `Caller` controller parameter.

**User feature**

- `user.service` implements `CredentialsLookup` on top of `UserRepository`, in a read-only transaction. This is the only change to the user feature.

## Acceptance Criteria

Run on a clean clone with Docker running:

1. `./gradlew build` exits 0.
2. `ArchitectureTest` passes.
3. With both admin variables set, `./gradlew bootRun` starts. Without either one, startup fails with a message that names the missing property.
4. `AuthenticationIntegrationTest` (`@SpringBootTest` on a random port, real HTTP, PostgreSQL in Testcontainers) proves that:
   - `GET /actuator/health` returns `200` without credentials, and the body has no details;
   - a request to `/api/v1/...` without credentials returns `401` with `WWW-Authenticate: Basic realm="sky"` and an `application/problem+json` body;
   - a wrong password and an unknown username return identical `401` responses;
   - the admin, with the username in any letter case, and a regular user stored in `tb_user` both get past authentication (the response is not `401`);
   - a regular user calling `POST /api/v1/users` or `GET /api/v1/users` gets `403` as a problem detail, and the admin gets past authorization (the response is neither `401` nor `403`);
   - no response sets a cookie.
5. Unit tests prove that:
   - the `UserDetailsService` returns the admin with `ROLE_ADMIN`, returns a stored user with `ROLE_USER`, and throws `UsernameNotFoundException` for an unknown username;
   - `Caller.canAccess` is true for the admin and for the same username in any case, and false for another user;
   - the `CredentialsLookup` implementation returns the stored hash, and returns nothing for an unknown username;
   - the admin properties reject a missing value and a hash without an `{id}` prefix.
6. The `PasswordEncoder` bean produces hashes that start with `{bcrypt}`.
7. No log line contains the `Authorization` header, a password or a password hash.
8. Production code changes only in `common.security`, the `CredentialsLookup` implementation in `user.service`, `application.yml` and `build.gradle.kts`.
9. Branch `feature/T07`, Conventional Commits, draft PR with the template filled in, and the new dependencies listed under "Notes for reviewers".

## Out of scope

- User and external project endpoints, and their ownership checks.
- Password length rules and rejecting the admin username when creating a user.
- TLS, rate limiting and account lockout.

## Dependencies

- [[T05 - Persistence layer]]
- [[T06 - Error handling]]

## Related ADRs

- [[ADR-002 - Architecture and quality gates]]
- [[ADR-006 - Authentication and authorization]]
- [[ADR-007 - API conventions]]
- [[ADR-008 - Testing strategy]]

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
