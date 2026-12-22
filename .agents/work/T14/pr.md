---
task_id: T14
phase: pr
version: 1
based_on_verify_version: 1
status: complete
pr_url: https://github.com/pereira-a/sky-project/pull/11
pr_number: 11
state: draft
base: main
head: feature/T14
created_at: 2026-12-22T15:39:12Z
model: deepseek-flash
---

# PR: T14 - Dockerfile

## Conventions used

| Part | Source |
|------|--------|
| Title format | AGENTS.md (`<type>: <summary> (<task-id>)`) |
| Description sections | repo PR template (`.github/pull_request_template.md`) |
| Labels | AGENTS.md (none) |
| Reviewers | AGENTS.md (none) |
| Base branch | AGENTS.md (`main`) |
| Draft or ready | AGENTS.md (draft) |
| Task link | AGENTS.md (none; task ID in the title) |

## Title

`feat: add the container image (T14)`

## Description (as submitted)

## Summary

The application now builds as a Docker image. A two-stage `Dockerfile` extracts the Spring Boot layers and copies them into a `eclipse-temurin:21-jre` runtime image. The image runs as a non-root user and reads its configuration from environment variables at run time.

**Task file:** T14 - Dockerfile

## Key changes

- **Build:** `build.gradle.kts` sets the boot jar name to `application.jar`, so the `Dockerfile` copies one unambiguous file.
- **Build context:** `.dockerignore` is an allowlist that admits only the jars in `build/libs`.
- **Image:** the new `Dockerfile` has two stages and uses `eclipse-temurin:21.0.13.1_2-jre` pinned by digest.
  - It extracts the boot jar into Spring Boot layers and copies them in order. A code change rebuilds only the `application` layer.
  - It runs as user `sky` (UID 10001), exposes port `8080`, and defaults `JAVA_TOOL_OPTIONS` to `-XX:MaxRAMPercentage=75.0`.
  - It checks `/actuator/health` with `wget`, adds OCI labels, and starts the JVM with an exec-form `ENTRYPOINT` to receive `SIGTERM`.

## How to verify

1. Run `mise exec -- ./gradlew clean bootJar`. Expected: `build/libs` contains only `application.jar`.
2. Run `docker build -t sky-project .`. Expected: exit code 0.
3. Run `docker run --rm --entrypoint id sky-project`. Expected: `uid=10001(sky)`.
4. Run `docker run --rm --memory=1g -e JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=50.0 --entrypoint java sky-project -XX:+PrintFlagsFinal -version | grep -w MaxHeapSize`. Expected: `536870912`.
5. If PostgreSQL 18 runs, start the image with the database and admin variables. Then run `docker inspect -f '{{.State.Health.Status}}' <container>`. Expected: `healthy`.
6. Run `docker stop <container>`. Expected: exit code 143 and graceful shutdown lines in `docker logs`.
7. Run `mise exec -- ./gradlew test`. Expected: 249 tests pass.

## Related ADRs and tasks

- **ADRs:** none new. The image follows ADR-003 (PostgreSQL 18) and ADR-006 (secrets from environment variables).
- **Tasks:** depends on T01 and T07. Unblocks T15.

## Notes for reviewers

- The plain `jar` task stays enabled, as accepted in the plan (DR-3). `./gradlew build` still writes a second jar, but the image copies `application.jar` only.
- `.dockerignore` admits every jar in `build/libs`. Old or plain jars enter the build context, but not the image.
- The `org.opencontainers.image.licenses` label is `LicenseRef-Proprietary`, because the repository declares no license.
- The image inherits the `description`, `version` and `created` OCI labels of the Ubuntu base image. The task requires only title, source and licenses.
- The base image is pinned by tag and digest. Automatic digest updates are not planned.
- No new dependencies.

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened |
