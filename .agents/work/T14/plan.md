---
task_id: T14
phase: plan
version: 3
based_on_ingest_version: 2
based_on_research_version: 1
status: complete
review: approved
phases: 5
steps: 14
decisions_for_review: 3
created_at: 2026-12-22T13:06:32Z
model: claude-opus-5-6
---

# Plan: T14 - Dockerfile

## Summary

The change adds a `Dockerfile` and a `.dockerignore` at the repository root. It also sets the fixed name `application.jar` for the boot jar in `build.gradle.kts`. No Java code and no application configuration change.

## Approach

The `Dockerfile` follows the two-stage pattern of the Spring Boot documentation (E-1). The `bootJar` task writes `build/libs/application.jar`. The builder stage copies only this file and extracts its layers. The extracted jar keeps the name of the input jar, so this name makes the `ENTRYPOINT` work (R-1).

The runtime stage creates the user `sky` with UID and GID 10001. The four `COPY` instructions are last, so a code change rebuilds only the `application` layer. The cache check of `COPY` ignores the modification time of files (E-5).

Spring Boot enables graceful shutdown by default (E-6), so `application.yml` does not change (R-4). The exec-form `ENTRYPOINT` replaces the entrypoint script of the base image (R-7). The JVM is then PID 1.

No automated test covers an image. The tests in this plan are shell commands, and they run against a real container.

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11.

## External sources

| ID  | Source | Version | Confirms |
|-----|--------|---------|----------|
| E-1 | <https://docs.spring.io/spring-boot/reference/packaging/container-images/dockerfiles.html> | current reference | The two-stage `Dockerfile`, the `extract --layers --destination extracted` command, the layer order and the `ENTRYPOINT`. |
| E-2 | <https://docs.spring.io/spring-boot/gradle-plugin/packaging.html> | current reference | The `jar` task uses the classifier `plain`, so `bootJar` and `jar` write different files. |
| E-3 | Docker Hub registry, read with `docker buildx imagetools inspect eclipse-temurin:21.0.13.1_2-jre` | 2026-12-22 | The index digest is `sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b`. `21-jre` has the same digest. Its Linux images use Ubuntu 26.04 (`resolute`). |
| E-4 | <https://github.com/adoptium/containers/blob/096c19a394b8260a6e096b2a5766adbb13ed4ce1/21/jre/ubuntu/resolute/Dockerfile> | 21.0.13.1+2 | The Ubuntu 26.04 JRE image installs `wget`. Research examined only the Ubuntu 24.04 (`noble`) file (R-8). |
| E-5 | <https://docs.docker.com/build/cache/invalidation/> | current | The cache checksum of `COPY` does not include `mtime`. |
| E-6 | <https://docs.spring.io/spring-boot/4.2/reference/web/graceful-shutdown.html>, and `GracefulShutdown.class` in `spring-boot-tomcat-4.2.1.jar` (Gradle cache) | 4.2 | Graceful shutdown is on by default. The log texts are `Commencing graceful shutdown. Waiting for active requests to complete` and `Graceful shutdown complete`. |
| E-7 | <https://github.com/moby/buildkit/blob/master/frontend/dockerfile/docs/reference.md> | current | The `HEALTHCHECK` options and exit codes, `COPY --chown` and numeric `USER`. A wildcard `COPY` of more than one file needs a directory as destination. |
| E-8 | <https://docs.docker.com/build/concepts/context/> | current | A `!` line in `.dockerignore` makes an exception. The last line that matches a file decides. |
| E-9 | <https://github.com/opencontainers/image-spec/blob/main/annotations.md> | current | The label keys `org.opencontainers.image.title`, `.source` and `.licenses`. The value of `.licenses` is an SPDX license expression. |
| E-10 | <https://github.com/spdx/spdx-spec/blob/v2.3/chapters/SPDX-license-expressions.md> | 2.3 | `LicenseRef-<idstring>` is a valid expression for a license that is not on the SPDX list. |
| E-11 | <http://archive.ubuntu.com/ubuntu/dists/resolute/main/binary-amd64/Packages.gz> | Ubuntu 26.04 | The package `passwd` has the priority `required`. It supplies `groupadd` and `useradd`. |
| E-12 | <https://docs.gradle.org/9.9.4/dsl/org.gradle.api.tasks.bundling.Jar.html> and <https://docs.gradle.org/9.9.4/userguide/kotlin_dsl.html> | Gradle 9.9.4 | `archiveFileName` is a `Property<String>` that replaces the default archive name. The Kotlin DSL has type-safe accessors for the tasks of plugins. |

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| A Gradle build inside the builder stage | The task states that `./gradlew bootJar` builds the jar before `docker build`. |
| `./gradlew bootBuildImage` (Buildpacks) | The task requires a `Dockerfile` (C-11). |
| A numeric `USER` with no `useradd` | The task requires a dedicated user. A named account also gives a clear `id` output. |
| `server.shutdown: graceful` in `application.yml` | This is already the default (E-6). |

## Decisions for review

| ID   | Decision | Proposal | Reason |
|------|----------|----------|----------|
| DR-1 | The value of the `org.opencontainers.image.licenses` label (Q-5, RQ-1). | Use `LicenseRef-Proprietary`. If you want an open license, give its SPDX identifier, for example `MIT`. | The repository is private and declares no license. An open license in the label makes a false statement. |
| DR-2 | The full version tag for `eclipse-temurin:21-jre`. | Use `21.0.13.1_2-jre` with the digest from E-3. The alternative is `21.0.13.1_2-jre-noble` on Ubuntu 24.04. | The task names `21-jre`, and this tag is its full version form. It uses Ubuntu 26.04, not the 24.04 image from research. Both images contain `wget`. |
| DR-3 | The task says that the plain `jar` task is disabled. This plan does not disable it. | Resolved (v3): S-15 replaces S-2. The task text does not change. | The user decided this. The fixed name gives the `Dockerfile` an unambiguous file, which is the intention of the task. `assemble` and `build` still write a plain jar (E-2). |

## Test plan

| ID  | Test | Location | Type | Proves |
|-----|------|----------|------|--------|
| T-1 | The `bootJar` task makes only `application.jar` | shell, "Test details" | build check | AC-1 |
| T-2 | The image builds from a clean clone | shell, "Test details" | build check | AC-1 |
| T-3 | The container becomes `healthy` with PostgreSQL 18 | shell, "Test details" | container check | AC-2 |
| T-4 | The user is not root and owns only the application files | shell, "Test details" | container check | AC-3 |
| T-5 | A class change replaces only the last layer | shell, "Test details" | build check | AC-4 |
| T-6 | `docker stop` causes a graceful shutdown | shell, "Test details" | container check | AC-5 |
| T-7 | `JAVA_TOOL_OPTIONS` changes the maximum heap | shell, "Test details" | container check | AC-6 |
| T-8 | The image metadata and files contain no secrets | shell, "Test details" | image check | AC-7 |
| T-9 | The image contains no JDK, Gradle or source code | shell, "Test details" | image check | AC-8 |
| T-10 | The existing test suite passes | `src/test/java/com/pereira_a/sky/` | all | C-1, C-10 |

### Test details

Run all commands from the repository root in `bash`. Record each command and its output in `implement.md`. Do not record the value of `SKY_ADMIN_PASSWORD_HASH`.

**T-1:**

```bash
mise exec -- ./gradlew clean bootJar
ls build/libs
```

Expected: the only file is `application.jar`.

**T-2:** This test needs the commits of P-2 and P-3.

```bash
CLONE=$(mktemp -d)
git clone --branch feature/T14 . "$CLONE"
mise exec -- bash -c "cd '$CLONE' && ./gradlew bootJar && docker build -t sky-project ."
rm -rf "$CLONE"
```

Expected: the `mise exec` command exits 0.

**T-3:** The private network prevents port conflicts (R-2). `-e NAME` with no value passes the variable from `mise.toml`.

```bash
docker network create t14
docker run -d --name t14-db --network t14 -e POSTGRES_DB=sky -e POSTGRES_USER=sky -e POSTGRES_PASSWORD=sky postgres:18
timeout 60 bash -c 'until docker exec t14-db pg_isready -h 127.0.0.1 -U sky -d sky; do sleep 1; done'
mise exec -- docker run -d --name t14-app --network t14 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://t14-db:5432/sky \
  -e SPRING_DATASOURCE_USERNAME=sky -e SPRING_DATASOURCE_PASSWORD=sky \
  -e SKY_ADMIN_USERNAME -e SKY_ADMIN_PASSWORD_HASH sky-project
timeout 90 bash -c 'until [ "$(docker inspect -f "{{.State.Health.Status}}" t14-app)" = healthy ]; do sleep 1; done'
docker inspect -f '{{.State.Health.Status}}' t14-app
```

Expected: the last command prints `healthy`.

**T-4:**

```bash
docker run --rm --entrypoint id sky-project
docker run --rm --user 0 --entrypoint find sky-project / -xdev -user 10001 -not -path '/application/*'
docker run --rm --entrypoint find sky-project /application -mindepth 1 -not -user 10001
```

Expected: `id` prints `uid=10001(sky) gid=10001(sky)`. The two `find` commands print nothing.

**T-5:** The new blank line changes the line numbers in the class file, so the class changes.

```bash
mise exec -- ./gradlew bootJar && docker build -t sky-project .
docker inspect -f '{{json .RootFS.Layers}}' sky-project | jq -r '.[]' > /tmp/t14-before
sed -i 's/^public class SkyApplication {$/&\n/' src/main/java/com/pereira_a/sky/SkyApplication.java
mise exec -- ./gradlew bootJar && docker build --progress=plain -t sky-project:t14-cache . 2>&1 | tee /tmp/t14-build
docker inspect -f '{{json .RootFS.Layers}}' sky-project:t14-cache | jq -r '.[]' > /tmp/t14-after
diff /tmp/t14-before /tmp/t14-after
git restore src/main/java/com/pereira_a/sky/SkyApplication.java
docker rmi sky-project:t14-cache
```

Expected: `diff` shows one changed line, and it is the last line. `/tmp/t14-build` shows `CACHED` for the `dependencies`, `spring-boot-loader` and `snapshot-dependencies` copies, but not for `application`. `git status --short` prints nothing after the restore.

**T-6:** This test uses the container `t14-app` from T-3.

```bash
docker stop t14-app
docker inspect -f '{{.State.Status}} {{.State.ExitCode}}' t14-app
docker logs t14-app 2>&1 | grep -i 'graceful shutdown'
docker rm t14-app && docker rm -f -v t14-db && docker network rm t14
```

Expected: the state is `exited 143`. The log shows the two texts from E-6. Exit code 137 is a failure, because it means `SIGKILL`.

**T-7:**

```bash
docker run --rm --memory=1g --entrypoint java sky-project -XX:+PrintFlagsFinal -version | grep -w MaxHeapSize
docker run --rm --memory=1g -e JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=50.0 --entrypoint java sky-project -XX:+PrintFlagsFinal -version | grep -w MaxHeapSize
```

Expected: the first value is `805306368` (75%). The second value is `536870912` (50%).

**T-8:** Inspect the image, not a container. A container holds the variables from the command line.

```bash
{ docker history --no-trunc --format '{{.CreatedBy}}' sky-project; docker inspect -f '{{json .Config}}' sky-project; } \
  | grep -iE 'password|secret|SKY_ADMIN|SPRING_DATASOURCE|bcrypt|(^|[ /])\.env'
docker run --rm --user 0 --entrypoint find sky-project / -xdev \( -name '.env*' -o -name mise.toml -o -name .git \)
docker inspect -f '{{json .Config.Env}}' sky-project
```

Expected: the first two commands print nothing. The last command shows only the base image variables and `JAVA_TOOL_OPTIONS`.

**T-9:**

```bash
docker run --rm --user 0 --entrypoint find sky-project / -xdev \( -name javac -o -name gradle -o -name gradlew -o -name '*.gradle.kts' -o -name '*.java' \)
```

Expected: the command prints nothing.

**T-10:** Run `mise exec -- ./gradlew test` with Docker running. Expected: the command exits 0.

## Phases and steps

### P-1: Start the feature branch

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Create the branch `feature/T14` from `main`. | none | AC-9, C-6 |

**Verify:** Run `git branch --show-current`.
**Expected result:** The output is `feature/T14`.

### P-2: Set the name of the boot jar

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-15 | Set `archiveFileName` of the `bootJar` task directly before the `openApi` block, as in "Step details". | `build.gradle.kts` | AC-1, T-1 (v2 feedback: "Force tasks.bootJar { archiveFileName = "application.jar" }") |

**Step details (S-15):** The generated accessor `tasks.bootJar` needs no import (E-12).

```kotlin
// The Dockerfile copies this file name.
tasks.bootJar {
    archiveFileName = "application.jar"
}
```

CAUTION: Use `clean` in this phase. The `bootJar` task does not delete jars with other names.

**Verify:** Run T-1.
**Expected result:** `build/libs` holds only `application.jar`.
**Commit message:** `build(docker): name the boot jar application.jar`

### P-3: Add the container files

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-3 | Create `.dockerignore`, as in "Step details". | `.dockerignore` (NEW) | AC-1, AC-7, AC-8, C-2, C-11 |
| S-4 | Create `Dockerfile`, as in "Step details". | `Dockerfile` (NEW) | AC-1 to AC-8, C-2, C-4, C-5, C-11, DR-1, DR-2 |

**Step details (S-3):**

```text
# Allowlist: the build context contains only the jars in build/libs.
*
!build/libs/*.jar
```

**Step details (S-4):** The builder stage copies only `application.jar` (v2 feedback: "in the COPY instruction, copy only application.jar").

```dockerfile
# Build the jar first: ./gradlew bootJar && docker build -t sky-project .

# Builder stage: extract the boot jar into Spring Boot layers.
FROM eclipse-temurin:21.0.13.1_2-jre@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b AS builder
WORKDIR /builder
COPY build/libs/application.jar application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# Runtime stage. Keep the image reference the same as in the builder stage.
FROM eclipse-temurin:21.0.13.1_2-jre@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b

LABEL org.opencontainers.image.title="sky-project" \
      org.opencontainers.image.source="https://github.com/pereira-a/sky-project" \
      org.opencontainers.image.licenses="LicenseRef-Proprietary"

RUN groupadd --gid 10001 sky \
    && useradd --uid 10001 --gid sky --no-create-home --home-dir /application --shell /usr/sbin/nologin sky

WORKDIR /application

# Default only. Override it at run time with -e JAVA_TOOL_OPTIONS=...
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD wget -q --tries=1 -O /dev/null http://localhost:8080/actuator/health || exit 1

# One image layer per Spring Boot layer. A code change rebuilds only the last one.
COPY --from=builder --chown=10001:10001 /builder/extracted/dependencies/ ./
COPY --from=builder --chown=10001:10001 /builder/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=10001:10001 /builder/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=10001:10001 /builder/extracted/application/ ./

USER 10001:10001

# Exec form: the JVM is PID 1 and receives SIGTERM directly.
ENTRYPOINT ["java", "-jar", "application.jar"]
```

**Verify:** Run `docker build -t sky-project .`.
**Expected result:** The command exits 0.
**Commit message:** `feat(docker): add the container image`

### P-4: Check the image

This phase changes no committed file. If a test fails, stop and report the output.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-5 | Run T-2. | none | T-2, AC-1 |
| S-6 | Run T-3. | none | T-3, AC-2, C-3, C-4 |
| S-7 | Run T-6. | none | T-6, AC-5 |
| S-8 | Run T-4. | none | T-4, AC-3 |
| S-9 | Run T-7. | none | T-7, AC-6 |
| S-10 | Run T-8. | none | T-8, AC-7, C-2 |
| S-11 | Run T-9. | none | T-9, AC-8 |
| S-12 | Run T-5. | `src/main/java/com/pereira_a/sky/SkyApplication.java` (temporary change) | T-5, AC-4 |

CAUTION: Do not commit the temporary change of T-5.

**Verify:** Run `git status --short && docker ps -a --filter name=t14-`.
**Expected result:** Git shows no changes. Docker shows no `t14-` containers. T-2 to T-9 gave their expected results.

### P-5: Run the gate

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-13 | Run `mise exec -- ./gradlew spotlessApply`. If `build.gradle.kts` changes, commit it with `style(docker): apply formatting`. | `build.gradle.kts` | C-1 |
| S-14 | Run `mise exec -- ./gradlew compileJava compileTestJava`. | none | C-1 |

**Verify:** Run T-10.
**Expected result:** The command exits 0. `OpenApiSpecIntegrationTest` passes, so the API spec has no change.

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-3, S-4, S-5, S-15 | T-1, T-2 |
| AC-2 | S-4, S-6 | T-3 |
| AC-3 | S-4, S-8 | T-4 |
| AC-4 | S-4, S-12 | T-5 |
| AC-5 | S-4, S-7 | T-6 |
| AC-6 | S-4, S-9 | T-7 |
| AC-7 | S-3, S-4, S-10 | T-8 |
| AC-8 | S-3, S-4, S-11 | T-9 |
| AC-9 | S-1, the phase commit messages | none (delivery check, the draft PR comes from `pear-pr`) |

## Do not change

| Item | Reason |
|------|--------|
| `src/main/resources/application.yml` | The environment variables and the shutdown default already do the work (C-3, E-6). |
| `SecurityConfiguration` | C-4: `/actuator/health/**` is already public. |
| `compose.yaml` | T15 owns the Compose setup. |
| `mise.toml` | It holds local development values only (C-2). |
| `docs/api/openapi.yaml` | C-10: the API does not change. |
| `AGENTS.md` and a README | C-9: documentation is out of scope. |
| Migrations on `main`, Accepted ADRs, `docs/tasks/`, `gradle/wrapper/`, `lombok.config` | C-8: off-limits paths. |

## Not planned

| Item | Reason |
|------|--------|
| A `LICENSE` file | The task asks only for the label. DR-1 sets the value. |
| Automatic updates of the base image digest | The task does not ask for them. The pinned image gets no security updates until someone changes the digest. |
| `!build/libs/application.jar` in `.dockerignore` | The feedback does not name this file. With `!build/libs/*.jar`, plain and old jars enter the build context, but the image does not contain them. |
| An automated image test in Gradle or CI | CI for the image is out of scope. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 2 | Feedback: "Force tasks.bootJar { archiveFileName = "application.jar" } and then in the COPY instruction, copy only application.jar". New step S-15 sets the jar name. S-4 copies only `build/libs/application.jar`. The summary, the approach, E-12, T-1, the S-2 comment, the P-2 caution, result and commit message, and the AC-1 traceability follow. "Not planned" loses the fixed jar name and gets the `.dockerignore` line. No step renumbered. DR-1 and DR-2 stay open. |
| 3 | Feedback: "S-2 can be removed, since we achieve the intention of the task spec with S-15. No need to change the task spec". Removed S-2. Its ID is not used again. DR-3 records the accepted difference from the task text. The summary, E-2, T-1, the P-2 title, caution and commit message, the S-15 position, the `.dockerignore` comment, "Not planned" and the AC-1 traceability follow. T-1 now runs `bootJar`, because `assemble` also writes the plain jar. DR-1 and DR-2 stay open. |
| 3 | Approval: the user approved version 3 ("Approved"). This accepts the proposals of DR-1 and DR-2. Set `review: approved`. Nothing else changed. |
