## Context and Problem Statement

Which test levels does the project have, what does each level test, which tools does it use, and which database do tests run against?

## Decision Drivers

Constraints:

- **C-1** Unit tests for controllers and services (brief).
- **C-2** Spring Boot 4.2 with JUnit Jupiter 6 (ADR-001).
- **C-3** PostgreSQL 18 (ADR-003).
- **C-4** Every check runs in the normal Gradle build, the same on a laptop and in CI (ADR-002).

Functional requirements:

- **FR-1** Create, retrieve, update and delete users.
- **FR-2** Add and list a user's external projects.
- **FR-3** HTTP Basic, with the admin and ownership rules (ADR-006).

Non-functional requirements:

- **NFR-1 Fidelity:** tests fail on the defects production would show, including database constraints and security rules.
- **NFR-2 Fast feedback:** most tests run in milliseconds, without Docker or a Spring context.
- **NFR-3 Isolation:** a failing test points at one class or one flow, and tests do not depend on each other or on run order.
- **NFR-4 Maintainability:** tests check behaviour, not implementation details, so refactoring does not break them.
- **NFR-5 Consistency:** each kind of code has one way to be tested.

## Considered Options

Decision A, test levels:

1. **A1** Pyramid: many unit tests, controller and repository slice tests, few full integration tests
2. **A2** Integration-heavy: mostly `@SpringBootTest` tests through the API, few unit tests
3. **A3** Unit tests only

Decision B, database in tests:

1. **B1** PostgreSQL 18 in Testcontainers
2. **B2** H2 in PostgreSQL compatibility mode
3. **B3** Embedded PostgreSQL binaries started by a test library

Decision C, isolating units:

1. **C1** Mockito mocks for collaborators, with strict stubs
2. **C2** Hand-written fakes, such as in-memory repositories
3. **C3** No test doubles, real collaborators wired by hand

## Decision Outcome

Chosen options: "A1", "B1" and "C1".

- **A1:** each level tests what only it can see, so most tests stay fast and failures stay local (NFR-2, NFR-3).
- **B1:** tests run on the same database engine and version as production (C-3, NFR-1).
- **C1:** each unit is tested alone with full control over its collaborators, with no fake code to maintain (NFR-3, NFR-4).

### The pyramid

| Level | Tests | Tools | Spring context | Docker |
| --- | --- | --- | --- | --- |
| Unit | Logic in services, mappers, validators and security helpers | JUnit, Mockito, AssertJ | None | No |
| Controller slice | HTTP mapping, validation, security rules and error bodies of one controller | `@WebMvcTest`, `MockMvcTester`, `@MockitoBean`, Spring Security Test | Web layer only | No |
| Repository slice | Custom queries, constraints and cascades | `@DataJpaTest`, Testcontainers | JPA layer only | Yes |
| Integration | A full use case through HTTP, such as "Create user" or "List external projects" | `@SpringBootTest(webEnvironment = RANDOM_PORT)`, `RestTestClient`, Testcontainers | Full | Yes |

Unit tests are the large base. Each endpoint has slice tests. Each use case has a few integration tests: the main flow and the failures that depend on the database or on real authentication.

### Unit tests

- One class under test. Its collaborators (repositories, other features' services, the password encoder, the clock) are mocked. Records, DTOs, entities and value objects are real objects, never mocks.
- No Spring context. Use `@ExtendWith(MockitoExtension.class)` and `@Mock`.
- Create the class under test with its constructor in the test, not with `@InjectMocks`, which does not report when it fails to inject.
- Keep Mockito's strict stubs, the default of `MockitoExtension`. An unused or mismatched stub fails the test. `lenient()` needs a comment that explains it.
- Assert on results first: returned values, thrown exceptions, captured arguments. Use `verify` only when the call is the behaviour, such as a save or a delete, and `verify(..., never())` to prove a failure path changed nothing.
- Use `ArgumentCaptor` to check what was passed to a repository, instead of stubbing with complex matchers.
- One behaviour per test, in given, when, then order. The name says the behaviour, for example `createUser_withTakenUsername_throwsUsernameTakenException`.
- No logic in tests: no loops, no conditions. Input variations use `@ParameterizedTest`.
- Deterministic: time comes from an injected `Clock`, never from `Instant.now()` in the class under test. No sleeps, no random data without a fixed seed.
- Test the public behaviour of the class, never private methods.
- Assertions use AssertJ only, including `assertThatThrownBy` for exceptions.
- Test data comes from fixture builders, so a test only sets the fields it cares about.

### Controller slice tests

- `@WebMvcTest(UserController.class)` with the security configuration and the exception handler imported, so the real filter chain and error mapping run.
- The service is a `@MockitoBean`. Business rules are not tested here.
- Requests and assertions use `MockMvcTester`.
- Each endpoint covers: the success status, headers such as `Location`, and the JSON body; validation errors as `400` problem details; `401` without credentials; `403` for a role it lacks; `404` when the service throws not-found; `415` and `406` for wrong media types.
- The caller is set with `@WithMockUser(username = ..., roles = ...)`. Real password checks belong to integration tests.
- Each test asserts that no response contains the password or its hash.

### Repository slice tests

- `@DataJpaTest` against the Testcontainers PostgreSQL, with the Flyway migrations applied.
- Only what the database decides: case-insensitive uniqueness of username and email, the `(user_id, external_id)` unique constraint, cascade on user delete, optimistic locking and custom queries.
- Derived Spring Data methods without custom logic are not tested.

### Integration tests

- `@SpringBootTest(webEnvironment = RANDOM_PORT)` with `RestTestClient` bound to the running server, so requests go through real HTTP, the real filter chain and real Basic authentication.
- One test class per use case, named after it: `CreateUserIntegrationTest`, `ListUsersIntegrationTest`, `AddExternalProjectIntegrationTest`.
- A test drives the use case only through the API, then checks the response and, where it matters, the database state.
- Every test starts from a clean database: tables are truncated before each test. Tests are not `@Transactional`, because the server handles requests on other threads and would not roll back.
- No `@MockitoBean` in integration tests. Every integration test uses the same context configuration, so Spring reuses one cached context.
- The admin credentials come from test properties.

### Shared test infrastructure

- One `@TestConfiguration` declares the `postgres:18` container as a `@Bean` with `@ServiceConnection`. Repository slices and integration tests import it, so one container serves the whole test run.
- Fixture builders live in `src/test/java/<base package>/fixtures/`.
- `ArchitectureTest` keeps running with the unit tests.
- Side setting: JaCoCo produces a coverage report and fails the build below 80% line coverage, excluding configuration classes and the main class. The number is a floor, not a target.

### Consequences

- Good, because most tests are plain Java and run in milliseconds, so the suite gives fast feedback while coding (NFR-2).
- Good, because constraint, cascade and case-insensitivity bugs show up in tests, not in production (C-3, NFR-1).
- Good, because security rules are tested in two places: rules per endpoint in slices, real Basic authentication in integration tests (FR-3, NFR-1).
- Good, because each layer has one tool set and one set of rules (NFR-5).
- Bad, because repository and integration tests need Docker, on every machine and in CI (C-4, NFR-2).
- Bad, because mocks encode how a class uses its collaborators, so changing those calls means changing tests (NFR-4).
- Bad, because slices and integration tests repeat some checks, such as status codes. That is deliberate: slices cover every case quickly, integration tests prove the wiring (NFR-2, NFR-4).
- Bad, because a line coverage floor can be met with weak assertions. Review still judges test quality (NFR-1).

### Confirmation

- `./gradlew test` runs every level and passes with Docker running.
- A service test class starts no Spring context, checked in review and by its runtime.
- A deliberate break, such as removing the case-insensitive unique index, fails a repository test.
- A deliberate break in the security rules, such as opening `POST /api/v1/users`, fails a controller slice test and an integration test.
- The JaCoCo check runs in the build and fails below the floor.
- Code review checks for `@InjectMocks`, unexplained `lenient()` and `@Transactional` on integration tests.

## Pros and Cons of the Options

### Decision A

| Driver | A1 Pyramid | A2 Integration-heavy | A3 Unit only |
| --- | --- | --- | --- |
| C-1 Controller and service tests | Meets | Meets | Meets |
| NFR-1 Fidelity | Good | Good | Fails (no DB, no real security) |
| NFR-2 Fast feedback | Good | Weaker | Good |
| NFR-3 Isolation | Good | Weaker | Good |
| NFR-4 Maintainability | Good | Good | Weaker (all mocks) |

#### A1 Pyramid

- Good, because each level tests what only it can see: logic in units, HTTP and security in slices, the database in repository tests, the wiring in integration tests (NFR-1, NFR-3).
- Good, because the slow tests are few, so the suite stays fast as it grows (NFR-2).
- Bad, because there are four kinds of tests to learn, each with its own rules (NFR-5).

#### A2 Integration-heavy

- Good, because tests go through the real stack, so they survive internal refactoring (NFR-1, NFR-4).
- Bad, because every test needs a Spring context and the database, so the suite is slower (NFR-2).
- Bad, because a failure can come from any layer, and error branches deep in a service are hard to reach through the API (NFR-3).

#### A3 Unit tests only

- Good, because it is the fastest possible suite (NFR-2).
- Bad, because constraints, migrations, security configuration and JSON mapping are never tested (NFR-1).

### Decision B

| Driver | B1 Testcontainers | B2 H2 | B3 Embedded PostgreSQL |
| --- | --- | --- | --- |
| C-3 PostgreSQL 18 | Meets | Fails | Depends on the library's binaries |
| NFR-1 Fidelity | Good | Weaker | Good |
| NFR-2 Fast feedback | Container start, once per run | Good | Binary start, once per run |
| C-4 Same everywhere | Needs Docker | Good | Native binaries per OS |

#### B1 Testcontainers

- Good, because tests run against the same image as production, so SQL, constraints and migrations behave the same (C-3, NFR-1).
- Good, because `@ServiceConnection` wires the connection with no properties (NFR-5).
- Bad, because Docker must run wherever tests run (C-4).
- Bad, because the first start pulls an image and takes seconds (NFR-2).

#### B2 H2 in PostgreSQL mode

- Good, because it starts in memory, with no Docker (NFR-2).
- Bad, because compatibility mode does not cover all PostgreSQL behaviour, such as expression indexes and some SQL, so tests can pass on code that fails in production (C-3, NFR-1).

#### B3 Embedded PostgreSQL binaries

- Good, because it is real PostgreSQL without Docker (NFR-1).
- Bad, because it depends on a third-party library publishing binaries for each PostgreSQL version and operating system (C-3, C-4).

### Decision C

| Driver | C1 Mockito | C2 Hand-written fakes | C3 No doubles |
| --- | --- | --- | --- |
| NFR-3 Isolation | Good | Good | Weaker |
| NFR-4 Maintainability | Weaker (coupled to calls) | Fakes to keep in sync | Good |
| NFR-5 Consistency | Good | Good | Good |

#### C1 Mockito, strict stubs

- Good, because each test controls exactly what collaborators return or throw, so every error branch is easy to reach (NFR-3).
- Good, because strict stubs fail on unused or mismatched stubs, which keeps tests short and honest (NFR-4).
- Bad, because tests know which collaborator methods a class calls (NFR-4).

#### C2 Hand-written fakes

- Good, because tests check state, not calls, so they survive refactoring (NFR-4).
- Bad, because fakes are code that must match the real behaviour, such as unique constraints, and nothing checks that they do (NFR-1, NFR-4).

#### C3 No test doubles

- Good, because tests use real code, so they never test a mock (NFR-4).
- Bad, because services depend on repositories, so without doubles a service test needs a database and stops being a unit test (NFR-2, NFR-3).
