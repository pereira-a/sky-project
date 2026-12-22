---
task_id: T14
phase: research
version: 1
based_on_ingest_version: 2
status: complete
gate: pass
blocking_questions: 0
contradicted_assumptions: 0
created_at: 2026-12-22T12:56:00Z
model: deepseek-flash
---

# Research: T14 - Dockerfile

## Summary

No container files exist today: the repository has no `Dockerfile` and no `.dockerignore`, and the Gradle build produces two jars in `build/libs` (boot jar and plain jar). The container inputs are already in place: the executable jar is layered (`BOOT-INF/layers.idx`), `/actuator/health` is public and reports `UP` without details, admin configuration comes from environment variables, and Spring Boot 4.2 defaults `server.shutdown` to `graceful`. The most important constraint is that the repository contains no license declaration, while the task requires an OCI licenses label; the value is still open (ingest Q-5, non-blocking).

## Project guidance

| Source | Relevant points |
|--------|-----------------|
| `AGENTS.md:14-18` | Runtime is JDK 21, Spring Boot 4.2, Gradle wrapper; Docker is required for tests (Testcontainers). |
| `AGENTS.md:42-46` | Gate: format (write/check), lint (`compileJava compileTestJava`) and `./gradlew test`; every gate command must exit 0; `generateOpenApiDocs` only when the API spec changes. |
| `AGENTS.md:116-124` | Off-limits paths: applied Flyway migrations, Accepted ADRs, `docs/tasks/`, `gradle/wrapper/`, `build/`, `lombok.config`, `AGENTS.md`. |
| `AGENTS.md:126-133` | Secrets live in environment variables and are never committed; no credentials in logs; new dependencies need a PR note. |
| `AGENTS.md:136-154` | Base branch `main`, branch `feature/<task-id>`, Conventional Commits (72-char subject, imperative), PR title `<type>: <summary> (<task-id>)`, template filled with no placeholders, open as draft. |
| `docs/decisions/ADR-006 - Authentication and authorization.md:14-15` | C-4: only the health endpoint is public. C-5: secrets come from environment variables, never from the repository. |
| `docs/decisions/ADR-006 - Authentication and authorization.md:92` | Admin settings are `sky.security.admin.username` and `sky.security.admin.password-hash`, read from `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH`; the application does not start if either is missing. |
| `docs/decisions/ADR-003 - Database.md:61,80` | PostgreSQL 18 from the official `postgres:18` image, used by Compose and tests. |
| `docs/decisions/ADR-001 - Runtime and web stack.md:44-46` | Spring MVC on Java 21, Spring Boot 4.2; virtual threads enabled. |
| `docs/decisions/ADR-002 - Architecture and quality gates.md:63` | Spotless (palantir-java-format) and Error Prone fail the build. |
| `docs/decisions/ADR-008 - Testing strategy.md:108` | One `@TestConfiguration` declares the `postgres:18` container; tests need Docker. |
| `.agents/work/T14/ingest.md` | Q-1 to Q-4 are resolved: no documentation changes (`AGENTS.md`/README), AC-5 restated, no ADR required. Q-5 (license label value) remains open and non-blocking. |

## Acceptance criteria map

| AC   | Components and files | Behavior today | Notes |
|------|----------------------|----------------|-------|
| AC-1 | `build.gradle.kts:4-11,13-14`; `build/libs/` | No `Dockerfile` and no `.dockerignore` exist. `./gradlew bootJar` produces `build/libs/sky-project-0.0.1-SNAPSHOT.jar`; the plain `jar` task is still enabled, so `build/libs/sky-project-0.0.1-SNAPSHOT-plain.jar` is also produced. `build/` is gitignored (`.gitignore:3`), so a clean clone has no jar until `bootJar` runs. | New feature; no container code to extend. |
| AC-2 | `src/main/resources/application.yml:24-27,35-42`; `common/security/SecurityConfiguration.java:27-28`; `common/security/AdminProperties.java:15-21` | Admin username and password hash are bound from `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH`; startup validation rejects blanks and hashes without a `{id}` prefix. Only the `health` actuator endpoint is exposed, with `show-details: never`. `/actuator/health` is permitted without credentials and returns `200` with `{"status":"UP"}` when the context is up (`AuthenticationIntegrationTest.java:74-86`). Actuator's JDBC health contributor is on the classpath (`spring-boot-jdbc-4.2.1.jar`, `DataSourceHealthContributorAutoConfiguration`), so health depends on database reachability. | No datasource block exists; Spring Boot standard `SPRING_DATASOURCE_*` environment variables bind by default. |
| AC-3 | none yet | No image exists; no container user is defined anywhere. | New feature. |
| AC-4 | Executable jar (`build/libs/sky-project-0.0.1-SNAPSHOT.jar`), `BOOT-INF/layers.idx` | The boot jar declares `layers.idx` with layers `dependencies` (`BOOT-INF/lib/`), `spring-boot-loader` (`org/`), `snapshot-dependencies` (empty), `application` (`BOOT-INF/classes/`, `BOOT-INF/classpath.idx`, `BOOT-INF/layers.idx`, `META-INF/`). Running `java -Djarmode=tools -jar build/libs/sky-project-0.0.1-SNAPSHOT.jar extract --layers --destination <dir>` against the current jar produced `dependencies/lib/*.jar`, an empty `spring-boot-loader/`, an empty `snapshot-dependencies/` and `application/sky-project-0.0.1-SNAPSHOT.jar` (66 KB thin executable jar; manifest `Main-Class: com.pereira_a.sky.SkyApplication` and `Class-Path: lib/...`). | The extracted application jar keeps the versioned name, and the extracted layout has no top-level `application.jar` (see R-1). |
| AC-5 | `application.yml:1-42`; `spring-boot-web-server-4.2.1.jar!/META-INF/spring-configuration-metadata.json` | `server.shutdown` is not set in `application.yml`. Spring Boot 4.2.1 metadata declares the default of `server.shutdown` as `graceful` (`org.springframework.boot.web.server.Shutdown`). | No configuration change appears needed for graceful shutdown; logs come from Spring Boot's default. |
| AC-6 | none yet | `JAVA_TOOL_OPTIONS` is not set anywhere in the repository (`src/`, `mise.toml`, `build.gradle.kts` have no match). `java` runs on Temurin 21.0.13.1 in local development (`.sdkmanrc:4`). | New feature. |
| AC-7 | `application.yml:24-27`; `mise.toml:4-7`; `.gitignore:22-25` | No secrets are in tracked files. Local admin values live in `mise.toml` under `[env]` and are not packaged into the jar (only `BOOT-INF/classes/application.yml` with empty placeholders is in the jar). `.env` and `.env.*` are gitignored. | Local `mise.toml` contains a bcrypt hash for password `sky` and must not enter image metadata. |
| AC-8 | `build.gradle.kts:26-49`; `build/libs/sky-project-0.0.1-SNAPSHOT.jar` | The boot jar contains `BOOT-INF/classes` and 94 runtime dependency jars in `BOOT-INF/lib`; `developmentOnly` (`spring-boot-docker-compose`, `build.gradle.kts:36`) is not packaged. Gradle wrapper, build scripts and source are not in the jar. | Runtime base image is not chosen yet. |
| AC-9 | `.github/pull_request_template.md:1-28`; `AGENTS.md:136-154` | No branch `feature/T14` exists (local and remote list `feature/T01` to `feature/T12`); `main` is the base branch. `.github/` contains only the PR template, no workflows. | Delivery check only. |

## Relevant code

| Path | Role | Why it matters |
|------|------|----------------|
| `build.gradle.kts:4-11` | Plugin block (Spring Boot 4.2.1, dependency management, Spotless, Error Prone, springdoc) | No `jar`/`bootJar` configuration exists today. |
| `build.gradle.kts:13-14` | `group = "com.pereira-a"`, `version = "0.0.1-SNAPSHOT"` | Determines the jar base name `sky-project-0.0.1-SNAPSHOT`. |
| `build.gradle.kts:16-20` | Java toolchain 21 | Matches the 21 JRE requirement. |
| `build.gradle.kts:29` | `spring-boot-starter-actuator` | Health endpoint for AC-2. |
| `build.gradle.kts:36` | `developmentOnly("org.springframework.boot:spring-boot-docker-compose")` | Not packaged in the boot jar; no effect inside the image. |
| `build.gradle.kts:52-62` | Spotless (Java + `kotlinGradle`) | Gate runs formatting on Java and Gradle Kotlin scripts. |
| `build.gradle.kts:64-72` | Error Prone with `-Werror`; JUnit Platform | Compile and test configuration. |
| `build.gradle.kts:74-85` | OpenAPI generator against `localhost:8080` with local admin Basic auth | Not touched unless controller/DTO/docs change. |
| `src/main/resources/application.yml:1-27` | Flyway/JPA/Jackson configuration and `sky.security.admin` placeholders | No datasource block; admin env placeholders with empty defaults. |
| `src/main/resources/application.yml:35-42` | Actuator exposure and health details | `include: health`, `show-details: never`. |
| `src/main/java/com/pereira_a/sky/common/security/SecurityConfiguration.java:27-28` | `requestMatchers("/actuator/health/**").permitAll()` | Health check is unauthenticated. |
| `src/main/java/com/pereira_a/sky/common/security/AdminProperties.java:15-21` | Validated admin properties record | Startup fails on blank values or hash without `{id}` prefix. |
| `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java:11-18` | `postgres:18` Testcontainer `@ServiceConnection` | Test database image and version. |
| `src/test/java/com/pereira_a/sky/common/security/AuthenticationIntegrationTest.java:74-86` | Health test asserting `200`, `status=UP`, no components/details | Current health behavior. |
| `compose.yaml:1-9` | `postgres:18` service with `POSTGRES_DB/USER/PASSWORD=sky`, `ports: - '5432'` | Local DB environment; port is published on an ephemeral host port. |
| `mise.toml:1-7` | Java 21 tool and local admin env vars | Local values for `SKY_ADMIN_USERNAME` / `SKY_ADMIN_PASSWORD_HASH`. |
| `.gitignore:1-3,12-15,22-29` | Ignores `build/`, `*.jar`, `.env*`, local application config | Clean clone contains no jar; secrets excluded from git. |
| `.github/pull_request_template.md:1-28` | PR template | Must be filled for AC-9. |
| `docs/decisions/ADR-006 - Authentication and authorization.md:14-15,79-104` | Public health endpoint, environment secrets, admin config | Constraints for AC-2 and AC-7. |
| `docs/decisions/ADR-003 - Database.md:61,80` | PostgreSQL 18 official image | Matches `compose.yaml:3` and `TestcontainersConfiguration.java:16`. |

## Patterns to follow

| Pattern | Example | Applies to |
|---------|---------|------------|
| Configuration from environment variables through Spring placeholders | `src/main/resources/application.yml:26-27` | AC-2, AC-6, AC-7 |
| Public health endpoint verification | `src/test/java/com/pereira_a/sky/common/security/AuthenticationIntegrationTest.java:74-86` | AC-2 |
| PostgreSQL 18 image pinning (`postgres:18`) | `compose.yaml:3`, `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java:16` | AC-2 |
| No existing Dockerfile or `.dockerignore` in the repository | absent (verified with `ls Dockerfile .dockerignore`) | AC-1 to AC-8 (new files; task spec `.agents/work/T14/spec.md:34-50` is the only source of the required container layout) |
| Temurin JRE Ubuntu base image includes `wget` | `adoptium/containers` `21/jre/ubuntu/noble/Dockerfile` fetched via `gh api` (FROM `ubuntu:24.04`, apt installs `wget`, `JAVA_VERSION=jdk-21.0.13.1+2`) | AC-2 HEALTHCHECK (`wget`) |
| PR template usage | `.github/pull_request_template.md:1-28`, `AGENTS.md:145-150` | AC-9 |

## Tests

- **Framework:** JUnit (Boot starter test), Mockito, AssertJ, ArchUnit, Testcontainers (`postgres:18`).
- **Location:** `src/test/java/com/pereira_a/sky/`; no test covers `Dockerfile`, `.dockerignore`, or image behavior.
- **Run:** format `./gradlew spotlessApply` / `./gradlew spotlessCheck`; lint `./gradlew compileJava compileTestJava`; tests `mise exec -- ./gradlew test` (requires Docker); OpenAPI regeneration only if the API spec changes (`mise exec -- ./gradlew generateOpenApiDocs`).
- **Not covered today:** all container acceptance checks (AC-1 to AC-8) are manual shell/Docker commands; there is no CI workflow in `.github/` (only `pull_request_template.md`). Java only changes could add tests, but the task scope has no Java code changes; no test ensures the build produces one jar or that the image has a non-root user.

## Constraints

| ID  | Constraint | Source | Applies to |
|-----|------------|--------|------------|
| C-1 | Gate before completion: formatting, lint, and all tests must exit 0; the test command is required and needs Docker. | `AGENTS.md:42-46`, `AGENTS.md:18` | Whole task |
| C-2 | Secrets come from environment variables and are never committed; no credentials, hashes or `.env` content in tracked files, image layers or image environment. | `AGENTS.md:126-129`, `ADR-006:15,194`, `.gitignore:22-25` | AC-7 |
| C-3 | Admin settings must be supplied at run time as `SKY_ADMIN_USERNAME` and `SKY_ADMIN_PASSWORD_HASH`; the hash is in `{id}` format; the application fails to start if either is missing. | `src/main/resources/application.yml:24-27`, `AdminProperties.java:15-21`, `ADR-006:92` | AC-2, AC-7 |
| C-4 | Only the health endpoint is public; `/actuator/health/**` is permitted without credentials and returns no details. | `ADR-006:14`, `SecurityConfiguration.java:27-28`, `application.yml:35-42` | AC-2 |
| C-5 | Java runtime is 21; Spring Boot is 4.2.1; the jar version is `0.0.1-SNAPSHOT`. | `build.gradle.kts:6,13-14,16-20`, `ADR-001:44-46` | AC-1, AC-8 |
| C-6 | The build delivery rules: branch `feature/T14`, Conventional Commits (scope examples include `docker`), PR title `<type>: <summary> (<task-id>)`, draft PR, template filled with no placeholders. | `AGENTS.md:136-153`, `.github/pull_request_template.md` | AC-9 |
| C-7 | New dependencies require a note in the PR description. | `AGENTS.md:133` | PR description |
| C-8 | Off-limits paths must not be modified: applied Flyway migrations, Accepted ADRs, `docs/tasks/`, `gradle/wrapper/`, `build/`, `lombok.config`, `AGENTS.md`. | `AGENTS.md:116-124` | Whole task |
| C-9 | Documentation/`AGENTS.md` changes are not part of this task; no ADR is required (owner decisions in ingest). | `.agents/work/T14/ingest.md` Q-1, Q-2, Q-4; `.agents/work/T14/spec.md:64-68` | Scope |
| C-10 | The API spec must not change: `docs/api/openapi.yaml` is generated and checked by `OpenApiSpecIntegrationTest`. | `AGENTS.md:109-113`, `src/test/java/com/pereira_a/sky/common/openapi/OpenApiSpecIntegrationTest.java:35-47` | Gate |
| C-11 | Task requires the container files and behavior from the spec: builder extraction command, layer copy order, `EXPOSE 8080`, exec-form `ENTRYPOINT`, `JAVA_TOOL_OPTIONS` default, `wget` health check, OCI labels, `.dockerignore` allowlist, no baked configuration. | `.agents/work/T14/spec.md:31-50` | AC-1 to AC-8 |

## Assumptions check

| Ingest ID | Status | Evidence |
|-----------|--------|----------|
| A-1 | confirmed | `application.yml:24-27` binds `SKY_ADMIN_USERNAME`/`SKY_ADMIN_PASSWORD_HASH`; `application.yml:1-27` has no datasource block, so Spring Boot standard `SPRING_DATASOURCE_*` environment variables bind by default; `compose.yaml:1-9` defines `postgres:18` with database/user/password `sky`; `mise.toml:4-7` defines only the admin variables. Note: Compose publishes `5432` on an ephemeral host port (`compose.yaml:8-9`), and no `SPRING_DATASOURCE_*` value exists in the repository. |
| A-2 | confirmed | No `Dockerfile` exists; the task spec names no tag, digest or UID. Adoptium `21/jre/ubuntu/noble` currently builds `JAVA_VERSION=jdk-21.0.13.1+2`, matching `.sdkmanrc:4` (`java=21.0.13.1+2-tem`) and local `java -version` (Temurin 21.0.13.1). |
| A-3 | confirmed | `build/libs/` currently contains `sky-project-0.0.1-SNAPSHOT.jar` and `sky-project-0.0.1-SNAPSHOT-plain.jar`; `build.gradle.kts` has no `jar` task configuration. |

## Risks

| ID  | Risk | Evidence | Impact |
|-----|------|----------|--------|
| R-1 | Spring Boot 4.2 `tools`-mode extraction produces a different layout than the classic Boot 3 layered tar: the application layer contains a thin executable jar named `sky-project-0.0.1-SNAPSHOT.jar` (not `application.jar`), its manifest uses `Class-Path: lib/...`, and `spring-boot-loader` and `snapshot-dependencies` layers are empty. Copying layers without renaming the jar or without the `lib` layout breaks `java -jar application.jar` (spec entrypoint). | Extraction of the current jar to `/tmp/extracted`: `application/sky-project-0.0.1-SNAPSHOT.jar`, `dependencies/lib/` (94 files), empty `spring-boot-loader/` and `snapshot-dependencies/`; `unzip -p` manifest shows `Main-Class: com.pereira_a.sky.SkyApplication` and `Class-Path: lib/...`; `BOOT-INF/layers.idx` in the jar lists `org/` for `spring-boot-loader`. | medium |
| R-2 | Verifying AC-2 needs a reachable PostgreSQL 18 and valid admin values. Compose publishes Postgres on an ephemeral host port and the repo defines no `SPRING_DATASOURCE_*` variables; the app fails to start without admin env vars, and the health endpoint includes the JDBC health indicator, so it stays non-UP without the database. | `compose.yaml:8-9`, `mise.toml:4-7`, `AdminProperties.java:15-21`, `spring-boot-jdbc-4.2.1.jar!/.../DataSourceHealthContributorAutoConfiguration.class` (inside the boot jar) | medium (verification only) |
| R-3 | The OCI labels require a license value, but the repository declares no license (`LICENSE*`/`COPYING*` absent). | `ls LICENSE* COPYING*` → no such file; `.agents/work/T14/spec.md:45`; ingest Q-5 open | medium |
| R-4 | Graceful shutdown (AC-5) relies on the Spring Boot 4.2 default `server.shutdown=graceful`; `application.yml` does not set it, so a future change of the default or config would silently change behavior. | `application.yml:1-42` (no `server.shutdown`); `spring-boot-web-server-4.2.1.jar!/META-INF/spring-configuration-metadata.json` (`defaultValue: graceful`) | low |
| R-5 | `build/libs` holds two jars until the plain `jar` task is disabled, so a `.dockerignore` allowlist or `COPY` pattern matching `*.jar` would be ambiguous today. | `build/libs/sky-project-0.0.1-SNAPSHOT.jar`, `build/libs/sky-project-0.0.1-SNAPSHOT-plain.jar`; `build.gradle.kts:4-11` has no `jar` configuration | low |
| R-6 | Clean-clone flow depends on `bootJar` producing the jar before `docker build`, because `build/` is gitignored and the generated jar is not tracked. | `.gitignore:3`, `git ls-files build` returns nothing | low |
| R-7 | The base image entrypoint `/__cacert_entrypoint.sh` is present in the Adoptium Ubuntu image; the task requires an exec-form `ENTRYPOINT ["java", "-jar", "application.jar"]`, which replaces it. CA certificates are still in the image (`ca-certificates` installed). | `adoptium/containers` `21/jre/ubuntu/noble/Dockerfile` (FROM `ubuntu:24.04`, apt installs `ca-certificates`, COPY `entrypoint.sh`, `ENTRYPOINT ["/__cacert_entrypoint.sh"]`) | low |
| R-8 | `wget`-based health check depends on `wget` remaining in the Temurin Ubuntu JRE image. | adoptium Dockerfile: apt install includes `wget` (`21/jre/ubuntu/noble/Dockerfile` fetched via `gh api`) | low |
| R-9 | The task source frontmatter still lists `ADR-009` under `blockedBy` although the owner said no ADR is needed; a reviewer may flag the mismatch. | `.agents/work/T14/spec.md:15-22`; ingest Q-4 | low |

## Open questions

| ID   | Question | Blocking | Who can answer |
|------|----------|----------|----------------|
| RQ-1 | Which license should the OCI `org.opencontainers.image.licenses` label state? The repository has no license declaration (carried over from ingest Q-5). | no | Project owner |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial research |
