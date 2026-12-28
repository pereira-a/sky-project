# Sky Project

This project is my solution to the [Java Developer Exercise](docs/Sky%20-%20Java%20Developer%20Exercise.pdf): a REST API that manages users and the external projects linked to them.

I also used it for something I had wanted to do for a while: build my own curated agentic SDLC, [pear-asdlc](https://github.com/pereira-a/pear-asdlc), and put it into practice on a real project. Read [A(gentic)SDLC](#agenticsdlc) in this README and the [Agentic (SDLC) post](https://pereira-a.github.io/brain-crumbs/asdlc/agentic-sdlc/) in my blog to have a clear view of what I intended and how I built it.

So this repository shows two things: the application, and how I approach software development with agents. The SDLC combines practices, principles and methodologies that I have learned and refined over the last months. I intend to keep refining it, use it on future projects and add capabilities such as orchestration, a ledger, evaluations and possibly a TUI.

## Tech stack


| Area                 | Choice                                                               |
| -------------------- | -------------------------------------------------------------------- |
| Language and runtime | Java 21                                                              |
| Framework            | Spring Boot 4.2 (Web MVC, Security, Data JPA, Validation, Actuator)  |
| Database             | PostgreSQL 18, schema managed by Flyway                              |
| API documentation    | OpenAPI 3.1, generated from the code by springdoc                    |
| Build                | Gradle (Kotlin DSL)                                                  |
| Testing              | JUnit, Mockito, AssertJ, Testcontainers, ArchUnit                    |
| Code quality         | Spotless (Palantir Java Format), Error Prone with warnings as errors |
| Container            | Two-stage Dockerfile, layered jar, non-root user                     |

## Build and Run

### Prerequisites

- JDK 21, pinned in [`mise.toml`](mise.toml) and [`.sdkmanrc`](.sdkmanrc).
- Docker with Compose, for the local database and the tests.
- [mise](https://mise.jdx.dev/) (recommended): installs the JDK and loads the local environment variables.

```bash
mise install    # or, with sdkman: sdk env install
```

### Run locally

```bash
mise exec -- ./gradlew bootRun
```

Spring Boot starts PostgreSQL from [`compose.yaml`](compose.yaml), Flyway creates the schema and the API listens on `http://localhost:8080`.

`mise.toml` defines a local-only admin: user `sky`, password `sky`. Without mise, set these variables yourself:


| Variable                  | Value                                |
| ------------------------- | ------------------------------------ |
| `SKY_ADMIN_USERNAME`      | Admin username                       |
| `SKY_ADMIN_PASSWORD_HASH` | Password hash in `{bcrypt}...` format |

### Try it

The admin creates users. Each user then manages their own external projects.

For the full set of cases, including errors and access rules, run [`docs/api/requests.http`](docs/api/requests.http) from top to bottom with the IntelliJ HTTP Client, against a running application.

```bash
# Health (the only public endpoint)
curl http://localhost:8080/actuator/health

# Admin creates a user (the password needs at least 15 characters)
curl -i -u sky:sky -H 'Content-Type: application/json' \
  -d '{"username":"alice","email":"alice@example.com","password":"correct-horse-battery","name":"Alice"}' \
  http://localhost:8080/api/v1/users

# Alice retrieves her user
curl -u alice:correct-horse-battery http://localhost:8080/api/v1/users/alice

# Alice adds an external project and lists her projects
curl -u alice:correct-horse-battery -H 'Content-Type: application/json' \
  -d '{"externalId":"sky-project","name":"Sky project"}' \
  http://localhost:8080/api/v1/users/alice/external-projects
curl -u alice:correct-horse-battery http://localhost:8080/api/v1/users/alice/external-projects

# Admin deletes the user and their projects
curl -i -u sky:sky -X DELETE http://localhost:8080/api/v1/users/alice
```

### Test and quality checks

```bash
./gradlew test             # unit, slice, integration and architecture tests (needs Docker)
./gradlew spotlessCheck    # formatting check (spotlessApply to fix)
./gradlew build            # everything above, plus compilation with Error Prone
```

After a change to the API, regenerate the committed spec. A test fails while it is out of date.

```bash
mise exec -- ./gradlew generateOpenApiDocs
```

### Run the container image

Build the jar first, then the image:

```bash
./gradlew bootJar && docker build -t sky-project .
```

The image needs a PostgreSQL database and the admin variables. To run both locally:

```bash
docker network create sky

docker run -d --name sky-db --network sky \
  -e POSTGRES_DB=sky -e POSTGRES_USER=sky -e POSTGRES_PASSWORD=sky postgres:18

# mise exec passes the local admin variables through to the container
mise exec -- docker run -d --name sky-app --network sky -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://sky-db:5432/sky \
  -e SPRING_DATASOURCE_USERNAME=sky \
  -e SPRING_DATASOURCE_PASSWORD=sky \
  -e SKY_ADMIN_USERNAME -e SKY_ADMIN_PASSWORD_HASH \
  sky-project

# Clean up
docker rm -f sky-app sky-db && docker network rm sky
```

These credentials are for local use only. HTTP Basic sends the password on every request, so any real deployment needs TLS.

## Features


| Feature                          | Endpoint                                          | Who can call it        |
| -------------------------------- | ------------------------------------------------- | ---------------------- |
| Create a user                    | `POST /api/v1/users`                              | Admin                  |
| Retrieve a user                  | `GET /api/v1/users/{username}`                    | The user, or the admin |
| Update a user                    | `PUT /api/v1/users/{username}`                    | The user, or the admin |
| Delete a user and their projects | `DELETE /api/v1/users/{username}`                 | Admin                  |
| Add an external project          | `POST /api/v1/users/{username}/external-projects` | The user               |
| List external projects           | `GET /api/v1/users/{username}/external-projects`  | The user, or the admin |
| Health check                     | `GET /actuator/health`                            | Anyone                 |

Across the API:

- **Security:** stateless HTTP Basic, BCrypt password hashes, and a single admin defined by configuration. Asking for another user's data returns the same `404` as an unknown user, so usernames cannot be discovered.
- **Errors:** every error is an RFC 9457 `ProblemDetail`. See the [problem catalogue](docs/api/problems.md).
- **Validation:** request bodies are validated, and unknown fields are rejected.
- **Contract:** the [OpenAPI spec](docs/api/openapi.yaml) is generated from the code and checked by the tests.
- **Architecture:** package by feature with three layers, enforced by ArchUnit tests.

### Changes to the data model

The exercise allows changes to the suggested model. These are the main ones:

- Users have a unique `username`, used to log in and to address them in the API.
- Internal ids are generated by the database and never exposed.
- External projects have their own generated key. The identifier supplied by the client is now `external_id`, unique per user ([ADR-005](docs/decisions/ADR-005%20-%20Identifiers.md)).
- Emails and usernames are unique regardless of letter case, and deleting a user cascades to their projects.

### Decisions

The fundamental decisions are recorded as ADRs in [`docs/decisions/`](docs/decisions/), following [MADR](https://adr.github.io/madr/) guidelines:


| ADR                                                                         | Decision                         |
| --------------------------------------------------------------------------- | -------------------------------- |
| [001](docs/decisions/ADR-001%20-%20Runtime%20and%20web%20stack.md)          | Runtime and web stack            |
| [002](docs/decisions/ADR-002%20-%20Architecture%20and%20quality%20gates.md) | Architecture and quality gates   |
| [003](docs/decisions/ADR-003%20-%20Database.md)                             | Database                         |
| [004](docs/decisions/ADR-004%20-%20Persistence%20and%20migrations.md)       | Persistence and migrations       |
| [005](docs/decisions/ADR-005%20-%20Identifiers.md)                          | Identifiers                      |
| [006](docs/decisions/ADR-006%20-%20Authentication%20and%20authorization.md) | Authentication and authorization |
| [007](docs/decisions/ADR-007%20-%20API%20conventions.md)                    | API conventions                  |
| [008](docs/decisions/ADR-008%20-%20Testing%20strategy.md)                   | Testing strategy                 |
| [009](docs/decisions/ADR-009%20-%20Test%20scope%20for%20endpoints.md)       | Test scope for endpoints         |

## A(gentic)SDLC

### How I worked

1. **Research.** I defined the SDLC I wanted: which practices, principles and methodologies to include.
2. **Implementation of the SDLC.** I built it as [pear-asdlc](https://github.com/pereira-a/pear-asdlc), a set of agent skills and templates.
3. **Planning.** I turned the exercise into a backlog of tasks (kept in my Obsidian vault) and identified the ADRs needed to record the fundamental decisions and steer the agents to build things the way I want.
4. **Bootstrap.** I wrote the initial ADRs and the [`AGENTS.md`](AGENTS.md), then ran the first task on top of a Spring Initializr skeleton.
5. **Incremental delivery.** For each task: write ADRs if needed, refine the task, run it through the pipeline, review it and merge its pull request.
6. **Refinement.** I improved the SDLC with what I learned while using it here.

### The pipeline

```
Task (human) → ingest → research → plan → implement → verify → human review → pr
                                    ▲
                              human approval
```


| Phase                | What happens                                                                          | Gate                                                                     |
| -------------------- | ------------------------------------------------------------------------------------- | ------------------------------------------------------------------------ |
| Task definition (me) | A task with its description and acceptance criteria                                   |                                                                          |
| `pear-ingest`        | Extracts acceptance criteria, scope, dependencies and gaps                            | Blocks on open questions                                                 |
| `pear-research`      | Maps the task to the codebase, ADRs and constraints                                   | Blocks on new questions                                                  |
| `pear-plan`          | Writes a test-first plan in small steps, in Simplified Technical English (ASD-STE100) | **My approval**                                                          |
| `pear-implement`     | Executes the plan, one commit per phase                                               | Format, lint and tests                                                   |
| `pear-verify`        | An independent agent checks the result and returns GO or NO_GO                        | NO_GO on unmet acceptance criteria, deviations from the plan or failed checks        |
| Human review (me)    | I review the branch                                                                   | **My go-ahead**                                                          |
| `pear-pr`            | Opens a draft pull request                                                            | **My approval**                                                          |

The principles behind it:

- **Gate progress with facts, not vibes.** "Done" means a command with an expected exit code, or an acceptance criterion with a test that proves it.
- **Context needs precision, not volume.** Each phase reads the artifacts of the previous ones and adds context for the next. Other resources are read only when needed.
- **Any model.** The skills are not tied to a model or a vendor.
- **Humans in control.** The agent never approves its own work. Humans are part of the gates.

### My setup

- Harness:
  - [pi.dev](https://pi.dev/cli): My harness of choice: it's minimal and extensible, so I can customize it to my use case without having all the bloat vendors normally ship (token optimization is a plus). It also integrates with every provider (OpenAI, DeepSeek, Anthropic, OpenRouter, etc.)
  - Claude Code
- LLM Providers/Gateways
  - Anthropic subscription
  - OpenRouter
  - DeepSeek Platform
- Tooling
  - [hunk](https://github.com/modem-dev/hunk)
  - IntelliJ IDEA

### Version 1.0: I am the orchestrator

In version 1.0 I focused on skills, to battle-proof the methodology before automating it. There is no automated orchestration: I triggered each skill and agent myself, phase by phase and task by task, and gave feedback in the chat.

This also let me try different models in different phases. Mostly, I used cheaper models (DeepSeek) for ingest, research and implementation, and stronger ones (Claude Opus) for planning and verification.

### What I learned

- **The gates work.** In T04, verification returned NO_GO because the format check and the build failed on the wrong JDK. That led to pinning JDK 21 for the project. Examples like this occurred throughout development and at different steps of the SDLC (conflicts between ACs and ADRs, deviations from the plan caught by verification, blocking questions for human review during initial stages of the framework, etc.).
- **Changing a task late is expensive.** My process allows the framework to re-run a task if we want to make a change to the spec, plan, acceptance criteria or something else. It works, but it's expensive, so I need a lighter path for small changes.
- **The process needs tuning.** The skills evolved while I used them (up to version 1.1.0), and so did this project's rules.
- **Templating is useful.** LLMs and their use of skills is non-deterministic, templating their inputs and outputs helps a lot to ensure a standardized process.

### Evidence

The artifacts of every task run through the pipeline (ingest, research, plan, implement, verify and PR) are normally local files. For this project I published them in the [`sdlc-workfile-showcase`](https://github.com/pereira-a/sky-project/tree/sdlc-workfile-showcase/.agents/work) branch. I recommend analyzing the artifacts in there to understand how the process ran, they are a faithful representation of the process, and you can also check my interactions with the agents recorded in the changelogs.

Additionally, each task also has its own [pull request](https://github.com/pereira-a/sky-project/pulls?q=is%3Apr) that you can also view.

Each task is identified by a Txx id. And you can find the artifacts of each task in the `sdlc-workfile-showcase` branch, under `.agents/work/Txx/`. Each task has a spec.md (a verbatim copy of the task file in my obsidian vault), and the artifacts of each phase of the pipeline. For each task you can also view the pull request that was created for it.

| Task | Work |
| --- | --- |
| [T01](https://github.com/pereira-a/sky-project/pull/1) | Bootstrap the project and its quality gates |
| [T04](https://github.com/pereira-a/sky-project/pull/2) | Database schema and Flyway migrations |
| [T05](https://github.com/pereira-a/sky-project/pull/3) | JPA entities and repositories |
| [T06](https://github.com/pereira-a/sky-project/pull/4) | Error handling with Problem Details |
| [T07](https://github.com/pereira-a/sky-project/pull/5) | HTTP Basic authentication and roles |
| [T08](https://github.com/pereira-a/sky-project/pull/6) | Create user |
| [T09](https://github.com/pereira-a/sky-project/pull/7) | Retrieve user |
| [T10](https://github.com/pereira-a/sky-project/pull/8) | Delete user |
| [T11](https://github.com/pereira-a/sky-project/pull/9) | Add an external project |
| [T12](https://github.com/pereira-a/sky-project/pull/10) | List external projects |
| [T14](https://github.com/pereira-a/sky-project/pull/11) | Dockerfile |

I didn't use squash merges, so the commit history is also a faithful representation of the process.
