## Description

Deliver the simplest container image for the application that still follows current best practices. Gradle builds the jar, and a two-stage `Dockerfile` turns it into a layered image, the pattern from the Spring Boot reference documentation. No build tooling, CI integration or orchestration in this task: running the image with PostgreSQL is T15.

**Build flow**

- `./gradlew bootJar` builds the jar, then `docker build .` builds the image.
- The Gradle build produces exactly one jar in `build/libs`. The plain `jar` task is disabled, so the `Dockerfile` copies an unambiguous file.

**`Dockerfile`**

- Builder stage: copies the jar and extracts it with `java -Djarmode=tools -jar application.jar extract --layers --destination extracted`.
- Runtime stage:
  - `eclipse-temurin:21-jre`, pinned to a full version tag and its digest;
  - copies the extracted layers in Spring Boot's order: `dependencies`, `spring-boot-loader`, `snapshot-dependencies`, `application`, so a code change only rebuilds the last layer;
  - runs as a dedicated non-root user with a fixed UID, which owns only the application files;
  - `EXPOSE 8080`;
  - `ENTRYPOINT` in exec form (`["java", "-jar", "application.jar"]`), so the JVM is PID 1 and receives `SIGTERM` directly;
  - `JAVA_TOOL_OPTIONS` defaults to `-XX:MaxRAMPercentage=75.0`. It can be overridden with `-e` at run time;
  - `HEALTHCHECK` calls `/actuator/health` with `wget`, which the Temurin Ubuntu image already includes. No extra packages are installed;
  - OCI labels for title, source repository and licenses.
- No configuration or secrets are baked in. Database settings and the admin credentials come from environment variables at run time.

**`.dockerignore`**

- Works as an allowlist: everything is ignored except the jar in `build/libs`, so the build context stays small and never contains `.env` files, `.git` or build caches.

## Acceptance Criteria

1. `./gradlew bootJar && docker build -t sky-project .` succeeds on a clean clone.
2. `docker run` with the database and admin environment variables starts the application. `docker inspect` shows the health status turning `healthy` once the application is up.
3. `docker run --rm --entrypoint id sky-project` shows a non-root UID.
4. After a change to a class in `src/main/java`, a rebuild reuses the cached `dependencies` and `spring-boot-loader` layers. Only the `application` layer changes.
5. `docker stop` ends the container, and the logs show Spring's graceful shutdown.
6. Starting the container with `-e JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=50.0` changes the maximum heap, checked with `java -XX:+PrintFlagsFinal` or the startup log.
7. `docker history` and `docker inspect` show no secrets, passwords or `.env` content in any layer or environment variable.
8. The runtime image contains no JDK, Gradle or source code.
9. Branch `feature/T14`, Conventional Commits, draft PR with the template filled in.

## Out of scope

- Building the image in CI, vulnerability scanning and publishing to a registry.
- Class data sharing or AOT cache training runs.
- Docker Compose with PostgreSQL (T15).

## Dependencies

- [[T01 - Bootstrap project]]
- [[T07 - Basic auth]]

## Related ADRs

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
- [Spring Boot 4.2: Dockerfiles](https://docs.spring.io/spring-boot/4.2/reference/packaging/container-images/dockerfiles.html)
- [Adoptium: Container images](https://adoptium.net/installation/containers/)
