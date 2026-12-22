---
task_id: T01
phase: ingest
version: 3
source: file:<redacted>/Projects/Sky Project/Tasks/T01 - Bootstrap project.md
status: complete
gate: pass
open_questions: 1
blocking_questions: 0
assumptions: 1
created_at: 2026-12-19T22:36:35Z
model: deepseek-v4-pro
---

# Ingest: T01 - Bootstrap project

## Summary

The task bootstraps the Spring Boot project skeleton (Gradle 9, Java 21 toolchain, Spring Boot 4.2, Spring MVC) so that every AGENTS.md command that does not need a database works on a clean checkout, and every quality gate from ADR-002 (Spotless formatting, Error Prone static analysis, Lombok guard rails, ArchUnit architecture rules) is active and proven to fail on a violation. No business code is in scope; the result is the base every later task builds on.

## Acceptance criteria

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew --version` uses the wrapper (Gradle 9.x) and the build uses a Java 21 toolchain. | yes | |
| AC-2 | `./gradlew build` exits 0. | yes | |
| AC-3 | `./gradlew dependencies --configuration runtimeClasspath` shows Spring Boot 4.2.x. It contains no `spring-webflux`, `reactor-core`, database driver or Spring Security. | yes | |
| AC-4 | `./gradlew spotlessCheck` exits 0. After adding badly formatted code, it fails. `./gradlew spotlessApply` then fixes it. | yes | |
| AC-5 | `./gradlew compileJava` fails when main code contains an Error Prone finding (for example an ignored return value of `String.trim()`). `./gradlew compileTestJava` fails on the same finding in test code. | yes | |
| AC-6 | `./gradlew compileJava` fails when a class uses `@Data` or `@Builder`. It passes with `@RequiredArgsConstructor` and `@Slf4j`. | yes | |
| AC-7 | `./gradlew test` runs `ArchitectureTest` and `SkyApplicationIntegrationTest`, and both pass. | yes | |
| AC-8 | Each of these probes makes `./gradlew test` fail:<br> - a class in `user.service` importing from `user.api`<br> - a test using `Assertions.assertEquals` | yes | |
| AC-9 | `./gradlew bootRun` starts the application on port 8080 with no errors. | yes | |
| AC-10 | Probes from criteria 4 to 8 are removed before the PR. The PR description lists each probe and its failing output as evidence. | yes | |
| AC-11 | No `.kt` files exist outside the two Gradle build scripts. | yes | |
| AC-12 | Every command in the AGENTS.md table works, except "Integration tests" against a database. | yes | |
| AC-13 | Branch `feature/T01`, Conventional Commit, draft PR with the template filled in, and the new dependencies listed under "Notes for reviewers". | yes | |

## Scope

**In scope:**

- Gradle wrapper on the latest 9.x, committed under `gradle/wrapper/`; `settings.gradle.kts` with `rootProject.name = "sky-project"`; `build.gradle.kts` with the `java`, `org.springframework.boot` 4.2.x, `io.spring.dependency-management`, `com.diffplug.spotless` and `net.ltgt.errorprone` plugins; Java 21 toolchain; all plugin and tool versions pinned (no `latest.release` or `+`).
- `.gitattributes` (`* text=auto`, `gradlew eol=lf`, `*.bat eol=crlf`) and `.editorconfig` (4-space indent, 120 columns, LF, final newline).
- Dependencies: `spring-boot-starter-webmvc`, `spring-boot-starter-validation`, Lombok (`compileOnly` + `annotationProcessor`, same for tests), `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`, `com.tngtech.archunit:archunit-junit6`, Error Prone core.
- Spotless: `java { palantirJavaFormat(); removeUnusedImports(); trimTrailingWhitespace(); endWithNewline() }`, `kotlinGradle { ktlint() }`, `spotlessCheck` part of `check`.
- Error Prone on every `JavaCompile` (main and test): `-XDaddTypeAnnotationsToSymbol=true`, `-Werror`, `disableWarningsInGeneratedCode = true`. Build JDK must be 21.0.8 or newer.
- Lombok guard rails via `lombok.config` at the repo root (`config.stopBubbling = true`, `lombok.addLombokGeneratedAnnotation = true`, `flagUsage = error` for every feature except `@RequiredArgsConstructor`, `@Slf4j`, `@Getter`, `@Setter`, `@NoArgsConstructor`).
- Application skeleton: base package `com.pereira_a.sky`; `SkyApplication.java` with `@SpringBootApplication`; `application.yml` (`spring.application.name: sky-project`, `spring.threads.virtual.enabled: true`); packages `com.pereira_a.sky`, `com.pereira_a.sky.user` (with `api`/`service`/`persistence`), `com.pereira_a.sky.externalproject` (same three sub-packages), `com.pereira_a.sky.common`; test packages mirror the main ones.
- `ArchitectureTest.java` with the listed ArchUnit rules (feature layering, no `service`/`persistence` → `api`, no cross-feature `persistence`, no cycles, `common` depends on no feature, no `javax..`, only `org.jspecify.annotations.Nullable`, no field injection, no standard streams, no `java.util.logging`; a second analysis over test classes forbidding `org.junit.jupiter.api.Assertions`).
- `SkyApplicationIntegrationTest` smoke test: `@SpringBootTest` asserts context starts and that a request is handled on a virtual thread (test-only controller returning `Thread.currentThread().isVirtual()`).

**Out of scope:**

- Database, persistence and migrations (Spring Data, PostgreSQL driver, Flyway, Testcontainers, `bootTestRun` with a test application). These depend on decisions not yet made. Add them in the first task that needs a database.
- Spring Security. Adding the starter now locks every endpoint behind a generated password before the auth design exists.
- Actuator, logging format and metrics.
- CI workflow and JaCoCo (T02).
- Dockerfile and Compose.

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| `docs/decisions/ADR-001 - Runtime and web stack.md` | Runtime and web stack: Spring MVC, Java 21, Spring Boot 4.2, `spring-boot-starter-webmvc`, virtual threads via `spring.threads.virtual.enabled`. |
| `docs/decisions/ADR-002 - Architecture and quality gates.md` | Package-by-feature with ArchUnit enforcement; Spotless + Error Prone quality gates; the JDK 21 Error Prone `-XDaddTypeAnnotationsToSymbol` flag. |
| `.agents/work/T01/spec.md` | Verbatim copy of the task note (the spec). |
| `.github/pull_request_template.md` | PR template used for AC-13 (draft PR with the template filled in). |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | ADR-001 - Runtime and web stack | ADR (decision) | accepted | no |
| D-2 | ADR-002 - Architecture and quality gates | ADR (decision) | accepted | no |

## Open questions

| ID  | Question | Blocking | Who can answer |
|-----|----------|----------|----------------|
| Q-1 | The Error Prone scope item says to state the "JDK 21.0.8 or newer" requirement "in the README section of this PR and in AGENTS.md", but AGENTS.md is off-limits to agents (only the project owner edits it), and the repo has no `README.md` and the PR template has no "README" section. Who updates AGENTS.md, and where should the JDK requirement be documented? | resolved | Project owner (removed the line from the task, v2) |
| Q-2 | The current branch is `feat/T01-bootstrap-project`, but AGENTS.md ("feature/\<task-id\>") and AC-13 require `feature/T01`. Should the branch be renamed to `feature/T01`? | no | Developer (user) |

Q-1 is resolved in version 2 (the task no longer requires the JDK version to be documented in the README or AGENTS.md). Kept for traceability; not counted in the frontmatter.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-1 | ADR-001 and ADR-002 are Accepted and binding, so they are resolved prerequisites rather than blockers. | The ADR files carry no explicit status field, but AGENTS.md already codifies their decisions as binding, and T01 lists both as FINISHTOSTART prerequisites. | low |

## Hints for research

- Re-check and pin the exact versions from the task's "Pinned versions" table at bootstrap time (Gradle 9.x, Boot 4.2.x latest patch, ArchUnit 1.5.x, Spotless 8.x, Error Prone plugin 5.2.0, Error Prone 2.43+, JSpecify 1.0.0). The table gives ranges; exact patches must be pinned (no `+` or `latest.release`).
- Boot 4 modular starters: `spring-boot-starter-webmvc` and `spring-boot-starter-webmvc-test` (not the Boot 3 `spring-boot-starter-web`); JUnit 6 is managed by Boot 4.
- ArchUnit: use `archunit-junit6` (not `archunit-junit5`); `allowEmptyShould(true)` for rules that match zero classes, each with a comment to remove it later.
- Only `org.jspecify.annotations.Nullable` is allowed for nullness annotations (JSpecify 1.0.0, Boot-managed).
- Error Prone on JDK 21.0.8+ needs `-XDaddTypeAnnotationsToSymbol=true` plus `-Werror`.

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest |
| 2 | Resolved Q-1: removed the requirement to state the JDK 21.0.8+ requirement in the README or AGENTS.md from the task. Gate changed from block to pass. |
| 3 | Re-run after spec update: removed every mention of `package-info.java` and `@NullMarked` (packages no longer carry a `@NullMarked` `package-info.java`, the ArchUnit "every package has a `@NullMarked` package-info" rule is gone, and the AC-8 "package without `package-info.java`" probe is removed). NullAway is not used yet. |
