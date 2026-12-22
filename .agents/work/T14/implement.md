---
task_id: T14
phase: implement
version: 1
based_on_plan_version: 3
status: complete
gate: pass
branch: feature/T14
base_commit: 8af5892069651bb23b9314e4d898c25b6c7ecdcc
steps_total: 14
steps_done: 14
deviations: 0
created_at: 2026-12-22T13:41:45Z
model: deepseek-flash
---

# Implement: T14 - Dockerfile

## Summary

Implemented the approved plan v3: `build.gradle.kts` fixes the boot jar name to
`application.jar`, and the repository root now holds `.dockerignore` and a two-stage
`Dockerfile`. The gate passed (format, lint, 249 tests) and all image checks T-1 to T-9
gave their expected results. No deviation.

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-1 | done | none | `git checkout -b feature/T14` from `main` at `8af5892`. |
| S-15 | done | `build.gradle.kts` | `tasks.bootJar { archiveFileName = "application.jar" }` before `openApi`. |
| S-3 | done | `.dockerignore` (new) | Allowlist as in plan. |
| S-4 | done | `Dockerfile` (new) | Exact content from plan (DR-1, DR-2 values). |
| S-5 | done | none | T-2: clean clone + `bootJar` + `docker build` exited 0. |
| S-6 | done | none | T-3: health status `healthy`. |
| S-7 | done | none | T-6: `exited 143`, both graceful shutdown log lines, cleanup done. |
| S-8 | done | none | T-4: `uid=10001(sky) gid=10001(sky) groups=10001(sky)`, both `find` commands printed nothing. |
| S-9 | done | none | T-7: `805306368` and `536870912`. |
| S-10 | done | none | T-8: grep exit 1 (no output), `find` printed nothing, env = base vars + `JAVA_TOOL_OPTIONS`. |
| S-11 | done | none | T-9: `find` printed nothing. |
| S-12 | done | `src/main/java/com/pereira_a/sky/SkyApplication.java` (temporary, restored) | T-5: `diff` 12c12 (last line only); dependencies, spring-boot-loader and snapshot-dependencies `CACHED`, application not cached; `git status --short` empty after restore. |
| S-13 | done | none | `spotlessApply` exit 0, no file changed. |
| S-14 | done | none | `compileJava compileTestJava` exit 0. |

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-1 `ls build/libs` | Before S-15, `build/libs` held `sky-project-0.0.1-SNAPSHOT.jar` and `-plain.jar` (research A-3). Not re-run pre-change: P-2 defines the check as its verify after S-15. | P-2 verify: `application.jar` only |
| T-2 | No pre-change state: the files do not exist before S-3/S-4. | P-4 (S-5), exit 0 |
| T-3 | No pre-change state. | P-4 (S-6), `healthy` |
| T-4 | No pre-change state. | P-4 (S-8) |
| T-5 | No pre-change state. | P-4 (S-12) |
| T-6 | No pre-change state. | P-4 (S-7) |
| T-7 | No pre-change state. | P-4 (S-9) |
| T-8 | No pre-change state. | P-4 (S-10) |
| T-9 | No pre-change state. | P-4 (S-11) |
| T-10 | No: existing suite, baseline green before any change (`mise exec -- ./gradlew test --rerun-tasks`, exit 0). | P-5 verify (gate), exit 0 |

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `git branch --show-current` | pass (`feature/T14`) | 1 | none (no files changed) |
| P-2 | `mise exec -- ./gradlew clean bootJar && ls build/libs` | pass (`application.jar`) | 1 | `7994910` |
| P-3 | `docker build -t sky-project .` | pass (exit 0) | 1 | `e94b15f` |
| P-4 | `git status --short && docker ps -a --filter name=t14-` | pass (both empty; T-2 to T-9 expected) | 1 | none (no committed file changed) |
| P-5 | `mise exec -- ./gradlew test` | pass (exit 0) | 1 | none (no files changed) |

## Gate

| Check | Command | Exit code | Result |
|-------|---------|-----------|--------|
| Format | `mise exec -- ./gradlew spotlessApply` | 0 | no changes (up-to-date) |
| Lint | `mise exec -- ./gradlew compileJava compileTestJava` | 0 | no Error Prone warnings |
| Tests | `mise exec -- ./gradlew test` | 0 | BUILD SUCCESSFUL, 249 tests, 0 failures |

## Changed files vs plan

| File | In plan |
|------|---------|
| `build.gradle.kts` | yes (S-15) |
| `.dockerignore` | yes (S-3, NEW) |
| `Dockerfile` | yes (S-4, NEW) |

## Deviations

| ID   | Step | What happened | Needed |
|------|------|---------------|--------|
| none | | | |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation |
