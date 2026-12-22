## Description

Create the Spring Boot project skeleton so that every command in AGENTS.md that does not need a database works on a clean checkout, and every quality gate from ADR-002 is active and proven to fail on a violation. No business code. The result is the base every later task builds on.

## Scope

### In scope

**Gradle and build**

- Gradle wrapper on the latest 9.x, committed under `gradle/wrapper/`.
- `settings.gradle.kts` with `rootProject.name = "sky-project"`.
- `build.gradle.kts`, plugins:
  - `java`
  - `org.springframework.boot` 4.2.x
  - `io.spring.dependency-management` (version the Initializr generates)
  - `com.diffplug.spotless`
  - `net.ltgt.errorprone`
- Java toolchain 21 (`java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }`).
- All plugin and tool versions pinned. No `latest.release` or `+` versions (a new Error Prone check could break the build without any code change).
- `.gitattributes` with `* text=auto`, `gradlew eol=lf`, `*.bat eol=crlf`.
- `.editorconfig` matching the formatter (4-space indent, 120 columns, LF, final newline) so IDEs agree with Spotless.

**Dependencies (only what ADR-001 and ADR-002 decide)**

- `spring-boot-starter-webmvc`
- `spring-boot-starter-validation` (Bean Validation is an AGENTS.md convention)
- Lombok: `compileOnly` + `annotationProcessor`, and the same for tests
- Test: `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`, `com.tngtech.archunit:archunit-junit6`
- Error Prone: `errorprone("com.google.errorprone:error_prone_core:<pinned>")`

**Formatting (Spotless)**

- `java { palantirJavaFormat(); removeUnusedImports(); trimTrailingWhitespace(); endWithNewline() }`
- `kotlinGradle { ktlint() }` for `*.gradle.kts`
- `spotlessCheck` is part of `check`, so `./gradlew build` fails on unformatted code.

**Static analysis (Error Prone)**

- On every `JavaCompile` task (main and test):
  - `options.compilerArgs.add("-XDaddTypeAnnotationsToSymbol=true")` (required for Error Prone on JDK 21.0.8+)
  - `options.compilerArgs.add("-Werror")`, so Error Prone warnings fail the build (AGENTS.md)
  - `options.errorprone.disableWarningsInGeneratedCode = true`
- Build JDK must be 21.0.8 or newer.

**Lombok guard rails**

- `lombok.config` at the repo root:
  - `config.stopBubbling = true`
  - `lombok.addLombokGeneratedAnnotation = true`
  - `flagUsage = error` for every feature except `@RequiredArgsConstructor`, `@Slf4j` (`lombok.log.slf4j`), `@Getter`, `@Setter`, `@NoArgsConstructor`.
- At minimum flag: `data`, `value`, `builder`, `superBuilder`, `allArgsConstructor`, `toString`, `equalsAndHashCode`, `with`, `val`, `var`, `cleanup`, `sneakyThrows`, `synchronized`, `delegate`, `utilityClass`, `fieldDefaults`, `experimental`, every `lombok.log.*` except `slf4j`.

**Application skeleton**

- Base package: `com.pereira_a.sky`. Java identifiers cannot contain `-`, so the hyphen in `pereira-a` becomes `_`, following the JLS naming convention for domains.
- `com/pereira_a/sky/SkyApplication.java` with `@SpringBootApplication`.
- `application.yml`:
  - `spring.application.name: sky-project`
  - `spring.threads.virtual.enabled: true` (ADR-001)
- Packages:
  - `com.pereira_a.sky`
  - `com.pereira_a.sky.user`, `com.pereira_a.sky.user.api`, `com.pereira_a.sky.user.service`, `com.pereira_a.sky.user.persistence`
  - `com.pereira_a.sky.externalproject` with the same three sub-packages
  - `com.pereira_a.sky.common`
- Test packages mirror the main ones.

**Architecture tests**

`src/test/java/com/pereira_a/sky/ArchitectureTest.java`, using `@AnalyzeClasses(packages = "com.pereira_a.sky", importOptions = DoNotIncludeTests.class)`, with these rules:

- Layering inside each feature: `api` → `service` → `persistence`, with `withOptionalLayers(true)` while the packages are empty.
- `service` and `persistence` never depend on `api`.
- No feature depends on another feature's `persistence`.
- No cycles between top-level slices (`user`, `externalproject`, `common`).
- `common` does not depend on any feature.
- No `javax..` dependencies (Boot 4 uses `jakarta..`).
- No `org.springframework.lang.Nullable`, `javax.annotation.Nullable` or `jakarta.annotation.Nullable`. Only `org.jspecify.annotations.Nullable` is allowed.
- `GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION` (constructor injection only).
- `GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS` (no `System.out`).
- `GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING`.
- A second `@AnalyzeClasses` over test classes: no use of `org.junit.jupiter.api.Assertions` (AssertJ only).

Empty packages: rules that would otherwise match zero classes use `.allowEmptyShould(true)`, each with a comment saying it is removed once the first feature classes exist. ArchUnit fails empty rules by default. Do not set `archRule.failOnEmptyShould=false` globally, because that would hide real mistakes later.

**Smoke test**

`SkyApplicationIntegrationTest` with `@SpringBootTest` asserts the context starts. It also asserts that a request is handled on a virtual thread, through a test-only controller that returns `Thread.currentThread().isVirtual()`.

### Out of scope

- Database, persistence and migrations (Spring Data, PostgreSQL driver, Flyway, Testcontainers, `bootTestRun` with a test application). These depend on decisions not yet made. Add them in the first task that needs a database.
- Spring Security. Adding the starter now locks every endpoint behind a generated password before the auth design exists.
- Actuator, logging format and metrics.
- CI workflow and JaCoCo (T02).
- Dockerfile and Compose.

## Pinned versions (checked 2026-12-19, re-check at bootstrap)

| Tool | Version | Note |
| --- | --- | --- |
| Gradle | 9.9.x | Boot 4.2's plugin needs Gradle 8.14+ or 9.x |
| Spring Boot plugin | 4.2.x latest patch | |
| JUnit | managed by Boot (6.x) | Boot 4 is the first line on JUnit 6 |
| ArchUnit | `archunit-junit6` 1.5.x | `archunit-junit5` is for JUnit 5 |
| Spotless plugin | 8.x latest | |
| Error Prone Gradle plugin | `net.ltgt.errorprone` 5.2.0 | |
| Error Prone | 2.43 or newer, latest | 2.43+ requires JDK 21 to run |
| JSpecify | 1.0.0 (or Boot-managed) | |
| Lombok | Boot-managed | |

## Acceptance Criteria

Run on a clean clone, with JDK 21.0.8+ and no Docker:

1. `./gradlew --version` uses the wrapper (Gradle 9.x) and the build uses a Java 21 toolchain.
2. `./gradlew build` exits 0.
3. `./gradlew dependencies --configuration runtimeClasspath` shows Spring Boot 4.2.x. It contains no `spring-webflux`, `reactor-core`, database driver or Spring Security.
4. `./gradlew spotlessCheck` exits 0. After adding badly formatted code, it fails. `./gradlew spotlessApply` then fixes it.
5. `./gradlew compileJava` fails when main code contains an Error Prone finding (for example an ignored return value of `String.trim()`). `./gradlew compileTestJava` fails on the same finding in test code.
6. `./gradlew compileJava` fails when a class uses `@Data` or `@Builder`. It passes with `@RequiredArgsConstructor` and `@Slf4j`.
7. `./gradlew test` runs `ArchitectureTest` and `SkyApplicationIntegrationTest`, and both pass.
8. Each of these probes makes `./gradlew test` fail:
   - a class in `user.service` importing from `user.api`
   - a test using `Assertions.assertEquals`
9. `./gradlew bootRun` starts the application on port 8080 with no errors.
10. Probes from criteria 4 to 8 are removed before the PR. The PR description lists each probe and its failing output as evidence.
11. No `.kt` files exist outside the two Gradle build scripts.
12. Every command in the AGENTS.md table works, except "Integration tests" against a database.
13. Branch `feature/T01`, Conventional Commit, draft PR with the template filled in, and the new dependencies listed under "Notes for reviewers".

## Dependencies

- None

## Related ADRs

- [[ADR-001 - Runtime and web stack]]
- [[ADR-002 - Architecture and quality gates]]

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
