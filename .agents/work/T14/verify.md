---
task_id: T14
phase: verify
version: 1
based_on_plan_version: 3
based_on_implement_version: 1
status: complete
verdict: GO
skipped_by:
skip_reason:
blockers: 0
notes: 4
verified_commit: e94b15f
created_at: 2026-12-22T15:26:43Z
model: claude-opus-5-6
---

# Verify: T14 - Dockerfile

## Summary

GO. The gate passes, and every image criterion (AC-1 to AC-8) was reproduced on an image built from a clean clone, with a real PostgreSQL 18 container. There are no blockers. The plain `jar` task stays enabled, which differs from the task text, but the approved plan records the user's decision (DR-3).

## Gate (re-run)

All commands ran through `mise exec --`.

| Check | Command | Exit code | Result | Matches implement.md |
|-------|---------|-----------|--------|----------------------|
| Format | `./gradlew spotlessCheck --rerun-tasks` | 0 | no issues | yes (`implement.md` ran `spotlessApply`) |
| Lint | `./gradlew compileJava compileTestJava --rerun-tasks` | 0 | no Error Prone warnings | yes |
| Tests | `./gradlew test --rerun-tasks` | 0 | 249 passed, 0 failed, 0 skipped | yes |

## Acceptance criteria

No automated test covers the image (accepted in the plan). The evidence is commands run in this phase against `sky-project:t14v`, a tag built from a temporary clean clone and removed afterwards.

| AC   | Verdict | Test | Code | Notes |
|------|---------|------|------|-------|
| AC-1 | met | Clean clone, `./gradlew bootJar && docker build`: exit 0; `build/libs` holds only `application.jar` | `build.gradle.kts:74-77`, `Dockerfile:4-7`, `.dockerignore:2-3` | |
| AC-2 | met | `docker run` with the database and admin variables: health went from `starting` to `healthy`; the log shows `Started SkyApplication` | `Dockerfile:26-27`, `Dockerfile:38` | |
| AC-3 | met | `docker run --rm --entrypoint id`: `uid=10001(sky) gid=10001(sky)` | `Dockerfile:16-17`, `Dockerfile:35` | The two ownership `find` commands of T-4 print nothing: the user owns only the application files. |
| AC-4 | met | Class change and rebuild in the clone: `dependencies`, `spring-boot-loader` and `snapshot-dependencies` are `CACHED`; only layer 12 of 12 differs | `Dockerfile:30-33` | |
| AC-5 | met | `docker stop`: 0.5 s, state `exited 143`; the log shows `Commencing graceful shutdown` and `Graceful shutdown complete` | `Dockerfile:38` | `/proc/1/cmdline` is `java -jar application.jar`, so the JVM is PID 1. |
| AC-6 | met | `-XX:+PrintFlagsFinal` with `--memory=1g`: `MaxHeapSize` is 805306368 by default and 536870912 with the override | `Dockerfile:22` | |
| AC-7 | met | The T-8 search of `docker history` and `docker inspect` finds nothing; no `.env*`, `mise.toml` or `.git` in the image | `.dockerignore:2-3`, `Dockerfile:22` | `Config.Env` holds only the base image variables and `JAVA_TOOL_OPTIONS`. |
| AC-8 | met | `find` for `javac`, Gradle files and `*.java` prints nothing; `java --list-modules` has no `jdk.compiler` | `Dockerfile:10` | |
| AC-9 | met for this phase | none (delivery check): `git branch --show-current`, `git log 8af5892..HEAD` | none | The branch and both commit messages are correct. The draft PR belongs to `pear-pr`. See V-4. |

## Plan adherence

- **Steps:** all 14 done. The files match S-3, S-4 and S-15. The S-5 to S-12 image checks were repeated here with the same results.
- **Unplanned files:** none. The diff has only `.dockerignore`, `Dockerfile` and `build.gradle.kts`.
- **Do not change items:** untouched (`git diff --stat 8af5892..HEAD`).
- **Off-limits paths:** untouched (same command).

## Constraints

| ID  | Verdict | Evidence |
|-----|---------|----------|
| C-1 | honored | Gate re-run, all exit 0 |
| C-2 | honored | No secret in the diff; AC-7 checks |
| C-3 | honored | Admin variables passed only at run time in the AC-2 check; none in `Config.Env` |
| C-4 | honored | `SecurityConfiguration` not in the diff; `Dockerfile:27` calls health without credentials, and the response has no component details |
| C-5 | honored | `Dockerfile:4`, `:10`: Java 21 JRE; the version in `build.gradle.kts` is unchanged |
| C-6 | honored for this phase | Branch `feature/T14`; 2 Conventional Commits, scope `docker`, subjects under 72 characters. PR pending (V-4) |
| C-7 | honored | No new dependency in the `build.gradle.kts` diff |
| C-8 | honored | No off-limits path in the diff |
| C-9 | honored | No documentation, `AGENTS.md` or ADR in the diff |
| C-10 | honored | `docs/api/openapi.yaml` not in the diff; `OpenApiSpecIntegrationTest` passes |
| C-11 | honored, with an accepted exception | `Dockerfile:4-38` has every required element; `docker buildx imagetools inspect` confirms that the pinned digest belongs to the tag. The plain `jar` task is not disabled (V-1) |

## Weakened checks

None found. The diff only adds lines. The one build configuration change sets the boot jar name and does not touch a check.

## Conventions

No violations found. No `TODO`, `FIXME`, suppression, debug output or commented-out code in the added lines.

## Findings

| ID  | Severity | Finding | Evidence | Returns to |
|-----|----------|---------|----------|------------|
| V-1 | note | The task says the plain `jar` task is disabled, but it stays enabled, so `./gradlew build` still writes a second jar. The image is not affected, because `COPY` names `application.jar`. The user accepted this in DR-3. Mention it in the PR. | `build.gradle.kts:74-77`, `Dockerfile:6`, `plan.md` DR-3 | none (accepted) |
| V-2 | note | `.dockerignore` admits every jar in `build/libs`, so old or plain jars can enter the build context, but not the image. The plan records this. `!build/libs/application.jar` would be stricter. | `.dockerignore:3`, `plan.md` "Not planned" | none (accepted) |
| V-3 | note | The image inherits the `description`, `version` (`26.04`) and `created` OCI labels of the Ubuntu base, so its metadata describes Ubuntu, not this application. The task asks only for title, source and licenses, which are correct. | `docker inspect -f '{{json .Config.Labels}}'`; `Dockerfile:12-14` | pear-implement (optional) |
| V-4 | note | The draft PR of AC-9 does not exist yet. | `gh pr list --head feature/T14` prints nothing | pear-pr |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial verification |
