# AGENTS.md

## Project overview

Backend REST API built for the Sky Java Developer exercise. It manages users and the external projects linked to each user, protected by HTTP Basic authentication. It is a single Spring Boot service backed by PostgreSQL, delivered as a Docker image with a Compose setup for local runs.

**Components:**

- `.`: user and external project API, single Spring Boot application (Java 21, Gradle)
- `src/main/resources/db/migration/`: Flyway migrations, the source of truth for the database schema
- `docs/decisions/`: Architecture Decision Records
- `docs/tasks/`: Tasks and their acceptance criteria (to showcase the SDLC pipeline)
- `docs/api/`: REST API contract

## Environment

- **Runtime:** JDK 21, Spring Boot 4.2, Gradle (Kotlin DSL) via the wrapper
- **Required services for tests:** Docker (for Testcontainers)
- **Environment variables:** defined in `mise.toml` under `[env]`.
  Run tools through mise or load them with `mise env` so these variables are set.
- **Setup:** `./gradlew build`
- **JDK tooling:** JDK 21 is pinned in `mise.toml` (mise) and `.sdkmanrc` (sdkman).
  - **mise:** run `mise install` once and keep mise active (`mise activate` or the shell profile). `mise current` must show `java 21.x`.
    For local runs, use mise so the `[env]` variables from `mise.toml` are loaded, for example `mise exec -- ./gradlew bootRun`.
  - **sdkman:** run `sdk env` (or enable `sdkman_auto_env`) to load `.sdkmanrc`.
  - **Verify:** `java -version` prints `21.x` and `echo "$JAVA_HOME"` points to a JDK 21 directory. A `NoSuchFieldError ... endPositions` from `spotlessCheck` means the daemon ran on JDK 24+.

## Commands

| Purpose | Command |
|---------|---------|
| Install / build | `./gradlew build -x test` |
| Format (write) | `./gradlew spotlessApply` |
| Format (check only) | `./gradlew spotlessCheck` |
| Lint | `./gradlew compileJava compileTestJava` (Error Prone runs during compilation) |
| All tests | `./gradlew test` |
| One test class | `./gradlew test --tests "*ClassName"` |
| Integration tests | `./gradlew test --tests "*IntegrationTest"` |
| Run locally | `mise exec -- ./gradlew bootRun` (loads the env vars from `mise.toml`) |
| Generate OpenAPI spec | `mise exec -- ./gradlew generateOpenApiDocs` |

**Gate:** `pear-implement` runs format (write), lint and all tests. `pear-verify` runs
format (check only), lint and all tests. Every gate command must exit 0.
The test command is required. A pipeline run cannot start without it.
When the change touches the API spec, `pear-implement` runs `mise exec -- ./gradlew generateOpenApiDocs` before the test command.

## Testing strategy

- **Pyramid:** mostly unit tests for services, slice tests for controllers and repositories, a few full-context integration tests for end-to-end flows. Architecture rules run as tests.
- **Unit tests:** JUnit 6, Mockito and AssertJ, in `src/test/java/<same package>/`, named `<ClassName>Test.java`
- **Controller slice tests:** `@WebMvcTest` with Spring Security enabled, named `<ControllerName>Test.java`
- **Integration tests:** `@DataJpaTest` and `@SpringBootTest` against PostgreSQL in Testcontainers, in `src/test/java/<same package>/`, named `<ClassName>IntegrationTest.java`
- **Architecture tests:** ArchUnit, in `src/test/java/<base package>/ArchitectureTest.java`
- **Test data:** builders in `src/test/java/<base package>/fixtures/`, named `<Entity>Fixtures.java`
- **Not unit-tested on purpose:** the main application class, `@Configuration` classes, DTO records without logic
- **Rules:**
  - One behavior per test. Test names describe the behavior.
  - Use AssertJ for all assertions. Do not use JUnit `assertEquals`.
  - Never use H2 or another in-memory database. Database tests run against PostgreSQL in Testcontainers.
  - Do not mock repositories in integration tests. Mock them only in service unit tests.
  - Tests check the behavior of the feature under change. Do not repeat tests for generic framework behavior in feature tests.
  - Every controller endpoint has slice tests for: the success case, each of its own validation rules, each domain error it can return, and its role rules (`401` without credentials, `403` for each role that the endpoint does not allow).
  - Generic behavior has tests in one place for the whole API: malformed JSON, unknown fields, wrong types, `404` for unknown routes, `405`, `406`, `415` and `500` in `GlobalExceptionHandlerTest`; wrong credentials, the `401` body and the Basic challenge in `AuthenticationIntegrationTest`. Change these tests only when the generic behavior changes.
  - Every new domain error has a test that asserts the status code and the `ProblemDetail` body, including `type`.

## Code conventions

- Application and test code are Java 21 only. Never write Kotlin source files.
- The only Kotlin files are the Gradle build scripts (`build.gradle.kts`, `settings.gradle.kts`).
- Use Spring Boot 4 APIs: `jakarta.*` imports and Jackson 3. Do not use Spring Boot 3 or `javax.*` APIs.
- Use constructor injection only. No field or setter injection.
- Lombok: only `@RequiredArgsConstructor`, `@Slf4j`, `@Getter`, `@Setter` and `@NoArgsConstructor` are allowed.
- Lombok: `lombok.config` forbids every other annotation. Never change `lombok.config` to allow one.
- Lombok on JPA entities: `@Getter` on the class, `@Setter` only on fields that change after creation, and `@NoArgsConstructor(access = AccessLevel.PROTECTED)`.
- JPA entities implement `equals()` and `hashCode()` by hand, based on the identifier, with a constant `hashCode()`.
- JPA entities implement `toString()` by hand and never include associations.
- Composite keys are Java records.
- Request and response DTOs are Java records.
- Controllers never return JPA entities. Map entities to response DTOs.
- Responses never contain the password or the password hash.
- Controllers contain no business logic. They validate input, call one service method and map the result.
- `@Transactional` goes on service methods, never on controllers.
- Validate request DTOs with Jakarta Bean Validation annotations and `@Valid`.
- Domain errors are custom exceptions that extend one base exception per feature.
- One `@RestControllerAdvice` maps every exception to an RFC 9457 `ProblemDetail`.
- Return `Optional` only from methods. Never use `Optional` for fields or parameters.
- Log with SLF4J placeholders. No string concatenation in log calls. No `System.out`.
- Javadoc: write it on public APIs (services, controllers, domain types) where it adds context the signature cannot, such as behavior, side effects, errors or constraints. Do not overuse it: omit Javadoc that only restates the name, parameter types or obvious getters and setters. Keep it short, clear and readable for humans.
- Use `java.time` for dates and times.
- Error Prone warnings fail the build. Never suppress a check without a comment that explains why.
- Follow the 3-layer architecture: controllers, services and repositories. Never call a repository from a controller.
- Keep `README.md` current: when a change matters to its readers, describe it there in plain language.

## Architecture

- **ADRs:** `docs/decisions/`. Only ADRs with status Accepted are binding. Never edit an Accepted ADR. If a change conflicts with one, stop and report the conflict. ADRs follow the MADR template. New ADRs must reference the previous ADRs they supersede.
- **Key boundaries:**
  - Packages are by feature: `user`, `externalproject`, plus `common` for shared code (error handling, security, configuration).
  - Inside a feature, dependencies go one way: `api` (controllers, DTOs) to `service` to `persistence` (entities, repositories).
  - `persistence` and `service` never import from `api`.
  - A feature never uses the repositories of another feature. It calls the other feature's service.
  - `ArchitectureTest` enforces these rules.
- **Contracts that must stay compatible:**
  - Public REST API under `/api/v1`, described in `docs/api/`.
  - Database schema in Flyway migrations. Never edit a migration that is already on `main`. Add a new migration.

## API contract

- Every endpoint is documented in its controller with springdoc annotations: a tag, an `operationId`, a summary, a description that says who can call it, every status it can return, and every DTO field with a description, an example and its constraints.
- Documentation annotations (`io.swagger..`) are used only in `..api..` packages and in `common.openapi`. `ArchitectureTest` enforces this.
- `docs/api/openapi.yaml` is generated from the code by the springdoc Gradle plugin. Never edit it by hand.
- Every change to the API spec requires `mise exec -- ./gradlew generateOpenApiDocs` (needs Docker) before the PR is opened. A change to the API spec is a change to a controller mapping or its documentation annotations, a request or response DTO, `OpenApiConfiguration`, or the `springdoc` settings.
- Commit the generated `docs/api/openapi.yaml` in the same PR as the change. `OpenApiSpecIntegrationTest` always runs and fails while the committed file is out of date.
- The `openapi.yaml` diff in a PR shows exactly the endpoint changes of that PR.
- `OpenApiSpecIntegrationTest` fails when the committed spec differs from the code. `OpenApiConventionsTest` fails when an operation breaks the documentation rules.

## Off-limits paths

- `src/main/resources/db/migration/` migrations already on `main`: applied schema history, add a new versioned migration instead
- `docs/decisions/` ADRs with status Accepted: immutable, supersede with a new ADR
- `docs/tasks/` task descriptions and acceptance criteria: immutable, and controlled by developers, not agents
- `gradle/wrapper/`: managed by `./gradlew wrapper` only
- `build/`: generated output
- `lombok.config`: enforces the allowed Lombok annotations
- `AGENTS.md`: this file, only changed by the project owner

## Security

- Never commit secrets, tokens or credentials. Secrets live in environment variables.
- Never log passwords, password hashes, email addresses or `Authorization` headers.
- Hash passwords with the `DelegatingPasswordEncoder` (BCrypt). Never store or compare plain-text passwords.
- Every endpoint except the health endpoint requires authentication.
- A caller can only read, change or delete their own user and their own external projects.
- New dependencies need a note in the PR description.

## Git

- **Base branch:** `main`
- **Branch name:** Conventional branch. By default use `feature/<task-id>` for feature tasks.
- **Commit format:** Conventional Commits: `<type>(<scope>): <summary>`. Scope is the feature or area, for example `user`, `externalproject`, `ci`, `docker`.
- **Commit limits:** subject 72 characters or fewer, imperative mood
- Agents never force-push, rewrite history or push to the base branch.

## Pull requests

- **Title format:** `<type>: <summary> (<task-id>)`
- **Description:** template in `.github/pull_request_template.md`. Fill in every section. Do not leave placeholders.
- **Task link format:** none. Tasks are tracked outside the repository. Put the task ID in the title.
- **Labels:** none
- **Reviewers:** none
- **Open as:** draft
- **Merge strategy:** squash (for reference only, agents never merge)

## Tooling

| Role | Configured? | Tool and access |
|------|-------------|-----------------|
| Issue tracker | no | Tasks live in a private Obsidian vault. The task note is given to the pipeline as input. |
| Task ID format | yes | `T01` to `T20` for tasks, `ADR-001` to `ADR-010` for decisions |
| Git host | yes | GitHub via `gh` |
| Docs / wiki | no | Project docs live in `docs/` in this repository |
| JDK version manager | yes | mise (`mise.toml`) and sdkman (`.sdkmanrc`), both pin JDK 21 |

## Agent working files

- `.agents/work/` holds local working files for the `pear-*` pipeline, one folder
  per task: `.agents/work/<task-id>/`. Keep `.agents/work/` in `.gitignore`.
- Edit or delete files in `.agents/work/` only inside the folder of the task you are
  working on. Never touch the folders of other tasks.
