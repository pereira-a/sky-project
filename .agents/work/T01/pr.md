---
task_id: T01
phase: pr
version: 1
based_on_verify_version: 2
status: complete
pr_url: https://github.com/pereira-a/sky-project/pull/1
pr_number: 1
state: draft
base: main
head: feature/T01
created_at: 2026-12-20T01:06:18Z
model: claude-opus-5-5
---

# PR: T01 - Bootstrap project

## Conventions used

| Part | Source |
|------|--------|
| Title format | AGENTS.md (`<type>: <summary> (<task-id>)`) |
| Description sections | repo PR template (`.github/pull_request_template.md`), as AGENTS.md requires |
| Labels | AGENTS.md (none) |
| Reviewers | AGENTS.md (none) |
| Base branch | AGENTS.md (`main`) |
| Draft or ready | AGENTS.md (draft) |
| Task link | AGENTS.md (none, task ID in the title) |

Verification: `verify.md` version 2 has `verdict: SKIPPED`, `skipped_by: user`. The user reviewed commit `705634d` manually.

## Title

`chore: bootstrap project skeleton and quality gates (T01)`

## Description (as submitted)

## Summary

This PR creates the Spring Boot 4.2 project skeleton on Java 21, with no business code. It turns on the quality gates from ADR-002, and probes show that each gate fails on a violation.

**Task file:** T01 - Bootstrap project

## Key changes

- **build:** Gradle 9.9.4 wrapper, Java 21 toolchain, Spring Boot `4.2.1`. All plugin and tool versions are pinned. The wrapper jar is now tracked (`.gitignore` order fixed).
- **build:** Spotless (palantir-java-format, ktlint for `*.gradle.kts`). `spotlessCheck` is part of `check`.
- **build:** Error Prone `2.54.0` on main and test compilation, with `-Werror` and `-XDaddTypeAnnotationsToSymbol=true`.
- **config:** `lombok.config` allows only `@RequiredArgsConstructor`, `@Slf4j`, `@Getter`, `@Setter` and `@NoArgsConstructor`. Every other Lombok feature is a compile error.
- **config:** `.gitattributes`, `.editorconfig`. `application.yml` sets `spring.application.name: sky-project` and enables virtual threads.
- **structure:** Feature packages `user` and `externalproject` (each with `api`/`service`/`persistence`) and `common`, in main and test. Empty folders are kept with `.gitkeep`.
- **tests:** `ArchitectureTest` has 11 ArchUnit rules: feature layering, no `service`/`persistence` → `api`, no cross-feature `persistence`, no cycles, `common` independent of features, no `javax..`, JSpecify `@Nullable` only, no field injection, no standard streams, no `java.util.logging`.
- **tests:** `TestCodeArchitectureTest` forbids `org.junit.jupiter.api.Assertions` in test code.
- **tests:** `SkyApplicationIntegrationTest` starts the context. It sends a real HTTP request (`RestTestClient`, random port) to prove the request runs on a virtual thread.

## How to verify

Use JDK 21.0.8 or newer (Error Prone needs it).

```bash
./gradlew --version                      # Gradle 9.9.4, JVM 21.x
./gradlew build                          # exit 0
./gradlew spotlessCheck                  # exit 0
./gradlew compileJava compileTestJava    # exit 0, no Error Prone findings
./gradlew test                           # 14 tests, 0 failures
./gradlew dependencies --configuration runtimeClasspath   # spring-boot 4.2.1; no webflux, reactor-core, DB driver or security
./gradlew bootRun                        # "Tomcat started on port 8080", no ERROR lines
```

### Gate probes (AC-10)

Each probe was added, run and then deleted. The branch contains no probe files.

| Probe | Command | Result |
|-------|---------|--------|
| Badly formatted `common/FormatProbe.java` | `spotlessCheck` → `spotlessApply` → `spotlessCheck` | exit 1 "The following files had format violations: …/FormatProbe.java"; apply exit 0; check exit 0 |
| `String.trim()` result ignored in main code | `compileJava` | exit 1 `[ReturnValueIgnored] Return value of 'trim' must be used` |
| Same finding in test code | `compileTestJava` | exit 1 `[ReturnValueIgnored] Return value of 'trim' must be used` |
| Class with `@Data` | `compileJava` | exit 1 "Use of @Data is flagged according to lombok configuration." |
| Class with `@Builder` | `compileJava` | exit 1 "Use of @Builder is flagged according to lombok configuration." |
| Class with `@RequiredArgsConstructor` + `@Slf4j` | `compileJava` | exit 0 |
| `user.service` class importing from `user.api` | `test` | exit 1 `ArchitectureTest > featureLayers FAILED`, `serviceAndPersistenceDoNotDependOnApi FAILED` |
| Test using `Assertions.assertEquals` | `test` | exit 1 `TestCodeArchitectureTest > testCodeDoesNotUseJUnitAssertions FAILED` |

The two ArchUnit probes ran again on the final commit, with the same result.

## Related ADRs and tasks

- **ADRs:** ADR-001 (runtime and web stack), ADR-002 (architecture and quality gates)
- **Tasks:** unblocks T02 (CI) and every later task

## Notes for reviewers

**New dependencies**

- Plugins: `org.springframework.boot` 4.2.1, `io.spring.dependency-management` 1.1.7, `com.diffplug.spotless` 8.12.0, `net.ltgt.errorprone` 5.2.0
- `implementation`: `spring-boot-starter-webmvc`, `spring-boot-starter-validation`
- `compileOnly` / `annotationProcessor` (main and test): `org.projectlombok:lombok` (Boot-managed)
- `testImplementation`: `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`, `com.tngtech.archunit:archunit-junit6:1.5.1`
- `testRuntimeOnly`: `junit-platform-launcher`
- `errorprone`: `com.google.errorprone:error_prone_core:2.54.0`

**Decisions and trade-offs**

- The test-code rule is in its own `TestCodeArchitectureTest.java`. Two top-level classes in one file trigger an Error Prone warning, and nested classes risk silent non-discovery.
- Seven ArchUnit rules use `allowEmptyShould(true)` because no feature classes exist yet. This includes `noFieldInjection`, which was not planned at first. Each one has a comment. Remove them in the first task that adds feature classes. The comments say "(T01)", but that task is not named yet.
- `onlyJSpecifyNullable` stays without a direct `org.jspecify` dependency. `spring-core` 7.1.1 exposes JSpecify on the compile classpath.
- The second commit removes the `@NullMarked` `package-info.java` files after a task change. Squash merge makes this one commit on `main`.
- `spring-boot-starter-validation-test` from the Initializr was removed. The task does not list it.
- `application.yaml` is renamed to `application.yml`, as the task names it.

**Out of scope:** database, Flyway, Testcontainers, Spring Security, Actuator, CI (T02), Docker.

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened |
