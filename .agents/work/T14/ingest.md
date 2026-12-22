---
task_id: T14
phase: ingest
version: 2
source: "file:<redacted>/Projects/Sky Project/Tasks/T14 - Dockerfile.md"
status: complete
gate: pass
open_questions: 1
blocking_questions: 0
assumptions: 3
created_at: 2026-12-22T12:42:07Z
updated_at: 2026-12-22T12:48:07Z
model: deepseek-flash
---

# Ingest: T14 - Dockerfile

## Summary

T14 delivers the container image for the application: the Gradle build produces exactly one jar, and a two-stage `Dockerfile` extracts the jar into Spring Boot layers and copies them, in order, into a `eclipse-temurin:21-jre` runtime image pinned by version tag and digest. The runtime image runs as a fixed non-root user, exposes port 8080, starts the jar with `java -jar` in exec form so `SIGTERM` reaches the JVM, defaults `JAVA_TOOL_OPTIONS` to `-XX:MaxRAMPercentage=75.0`, has a `wget`-based health check on `/actuator/health`, carries OCI labels, and holds no configuration or secrets; a `.dockerignore` allowlist keeps the build context to the jar. Running the image against PostgreSQL and Compose are T15; documentation of the commands is not part of this task.

## Acceptance criteria

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew bootJar && docker build -t sky-project .` succeeds on a clean clone. | yes | Build check against a clean clone. |
| AC-2 | `docker run` with the database and admin environment variables starts the application. `docker inspect` shows the health status turning `healthy` once the application is up. | yes | Needs a reachable PostgreSQL; env var names see A-1. |
| AC-3 | `docker run --rm --entrypoint id sky-project` shows a non-root UID. | yes | Observable UID. |
| AC-4 | After a change to a class in `src/main/java`, a rebuild reuses the cached `dependencies` and `spring-boot-loader` layers. Only the `application` layer changes. | yes | Observable in the build output (cached layers). |
| AC-5 | `docker stop` ends the container, and the logs show Spring's graceful shutdown. | yes | Updated in the task: the "well within its timeout" wording was removed (Q-3 resolved). |
| AC-6 | Starting the container with `-e JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=50.0` changes the maximum heap, checked with `java -XX:+PrintFlagsFinal` or the startup log. | yes | Observable in flags or log. |
| AC-7 | `docker history` and `docker inspect` show no secrets, passwords or `.env` content in any layer or environment variable. | yes | Observable in image metadata. |
| AC-8 | The runtime image contains no JDK, Gradle or source code. | yes | Observable inside the image. |
| AC-9 | Branch `feature/T14`, Conventional Commits, draft PR with the template filled in. | yes | Delivery/review check. |

## Scope

**In scope:**
- Build flow: `./gradlew bootJar` builds the jar, then `docker build .` builds the image.
- The Gradle build produces exactly one jar in `build/libs`; the plain `jar` task is disabled so the `Dockerfile` copies an unambiguous file.
- `Dockerfile`, two stages:
  - Builder stage copies the jar and extracts it with `java -Djarmode=tools -jar application.jar extract --layers --destination extracted`.
  - Runtime stage based on `eclipse-temurin:21-jre`, pinned to a full version tag and its digest.
  - Runtime stage copies the extracted layers in Spring Boot's order: `dependencies`, `spring-boot-loader`, `snapshot-dependencies`, `application`, so a code change only rebuilds the last layer.
  - Runs as a dedicated non-root user with a fixed UID that owns only the application files.
  - `EXPOSE 8080`.
  - `ENTRYPOINT` in exec form (`["java", "-jar", "application.jar"]`) so the JVM is PID 1 and receives `SIGTERM` directly.
  - `JAVA_TOOL_OPTIONS` defaults to `-XX:MaxRAMPercentage=75.0`, overridable with `-e` at run time.
  - `HEALTHCHECK` calls `/actuator/health` with `wget` from the Temurin Ubuntu image; no extra packages installed.
  - OCI labels for title, source repository and licenses.
  - No configuration or secrets baked in; database settings and admin credentials come from environment variables at run time.
- `.dockerignore` as an allowlist: everything ignored except the jar in `build/libs`, so the build context stays small and never contains `.env` files, `.git` or build caches.
- Branch `feature/T14` with Conventional Commits and a draft PR that fills in the PR template.

**Out of scope:**
- Documentation of the build commands and the run example in `AGENTS.md` and the README; removed from the task per the task owner's feedback in version 2 (README is T20).
- Building the image in CI, vulnerability scanning and publishing to a registry.
- Class data sharing or AOT cache training runs.
- Docker Compose with PostgreSQL (T15).

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| `T14 - Dockerfile.md` (task file, copied verbatim to `spec.md`) | The full task: description, Dockerfile and `.dockerignore` requirements, acceptance criteria, out of scope and dependencies. |
| ADR-003 - Database (`docs/decisions/`) | PostgreSQL 18 from the official `postgres` image, the store used for local runs and tests. |
| ADR-006 - Authentication and authorization (`docs/decisions/`) | Secrets come from environment variables (C-5); admin settings read from `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH`; the application does not start if either is missing. |
| `mise.toml` | Local values of `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH`, the admin variable names the run example must mirror. |
| `AGENTS.md` | Gate, commit and PR rules; the off-limits list (no longer a scope issue after the documentation requirement was removed, Q-2 resolved). |
| `T20 - README and delivery.md` | Owns the README and delivery; the documentation requirement was removed from T14 (Q-1 resolved). |
| Spring Boot 4.2 Dockerfiles documentation, Adoptium container images (links in the task) | Named by the task as the pattern and the base image source. |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | T01 Bootstrap project | task | complete | no |
| D-2 | T07 Basic auth | task | complete | no |

Note: the task frontmatter still lists `ADR-009 - Containerization and runtime config` under `blockedBy`, and the "Related ADRs" section is now empty. Per the task owner's answer to Q-4, no ADR is needed for this task; the frontmatter reference is a tracker leftover, not a dependency of this task. The ingest does not edit the task source.

## Open questions

| ID  | Question | Blocking | Who can answer |
|-----|----------|----------|----------------|
| Q-1 | RESOLVED (v2): the README documentation requirement was removed from the task; README is T20. | no | Project owner |
| Q-2 | RESOLVED (v2): the `AGENTS.md` documentation requirement was removed from the task; `AGENTS.md` is not changed. | no | Project owner |
| Q-3 | RESOLVED (v2): AC-5 now reads "`docker stop` ends the container, and the logs show Spring's graceful shutdown." | no | Project owner |
| Q-4 | RESOLVED (v2): per the task owner, no ADR is needed for this task; the ADR-009 dependency was removed from the task body. | no | Project owner |
| Q-5 | The `Dockerfile` must carry an OCI label for licenses. No license is declared in the repository. Which license value should the label state? | no | Project owner |

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-1 | Database connectivity and admin credentials reach the container through the existing configuration: `SKY_ADMIN_USERNAME`, `SKY_ADMIN_PASSWORD_HASH` and Spring Boot's standard data source environment variables (no new application configuration is needed). | ADR-006 and `mise.toml` name the admin variables; `application.yml` has no data source block, so Spring Boot defaults apply. | medium |
| A-2 | The exact full version tag and digest of `eclipse-temurin:21-jre` and the fixed non-root UID value are implementation choices made at implementation time; any non-root UID satisfies AC-3. | The task requires a pinned tag, digest and fixed UID but does not name values. | low |
| A-3 | After the plain `jar` task is disabled, `build/libs` holds a single unambiguous jar whose name the `Dockerfile` copies. | The task states the plain `jar` task is disabled for exactly this reason. | low |

## Hints for research

- `build.gradle.kts`: the plain `jar` task, the `bootJar` artifact name and version, the existing `spring-boot-starter-actuator` dependency, and the AGENTS.md rule that a new dependency needs a PR note.
- `src/main/resources/application.yml`: actuator endpoint exposure (`health` included, `show-details: never`), no data source block, `sky.security.admin.*` placeholders.
- `common.security.SecurityConfiguration`: the matcher that permits `/actuator/health/**` without credentials (verify the exact matcher during research).
- `compose.yaml` and `mise.toml`: the variable names used for PostgreSQL and the admin account, to run the container against a local database when checking AC-2.
- `docs/decisions/`: ADR-003 (PostgreSQL 18) and ADR-006 (env vars and secrets).
- `AGENTS.md` and `.github/pull_request_template.md`: branch, commit and PR rules for AC-9.
- Spring Boot 4.2 Dockerfiles reference page and Adoptium container images page (both linked in the task).

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest |
| 2 | Applied task owner feedback: (1) the documentation requirement for `AGENTS.md` and the README was removed from the spec, so it is dropped from scope, assumptions and open questions Q-1/Q-2; (2) AC-5 was restated in the spec, so the criterion is updated and marked testable and Q-3 is closed; (3) the ADR-009 dependency was removed from the task body and the owner said no ADR is needed (Q-4 closed, D-3 removed); assumption A-4 (documentation examples) was dropped because documentation is out of scope; hints updated. Q-5 (license label value) stays open and non-blocking. The task frontmatter still lists ADR-009 under `blockedBy`; recorded as a note, not a dependency. Gate changed from `block` to `pass`. |
