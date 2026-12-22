---
task_id: T01
phase: plan
version: 4
based_on_ingest_version: 3
based_on_research_version: 3
status: complete
review: approved
phases: 8
steps: 47
decisions_for_review: 7
created_at: 2026-12-20T00:43:22Z
model: claude-opus-5-5
---

# Plan: T01 - Bootstrap project

## Summary

This change turns the partial Initializr skeleton into the project base. It adds the Spotless, Error Prone, Lombok and ArchUnit gates to the Gradle build. It adds the package skeleton, two architecture tests and one smoke test. Probes prove that each gate fails on a violation.

Version 3 follows the spec update in ingest version 3. Commit `58f03c1` contains P-1 to P-6. Version 3 adds P-7 and P-8. These phases remove the `@NullMarked` residue (research R-6, RQ-2).

## Approach

Extend the current `build.gradle.kts`. Do not generate a new project. The wrapper is already on Gradle 9.9.4, which is the current 9.x release. Thus `gradle/wrapper/` stays as it is (C-11).

Pin all plugin and tool versions to the latest release on 2026-12-19 (C-14):

- Spring Boot plugin `4.2.1`
- `io.spring.dependency-management` `1.1.7`
- Spotless plugin `8.12.0`
- `net.ltgt.errorprone` `5.2.0`
- `error_prone_core` `2.54.0` (Java 21 bytecode)
- `archunit-junit6` `1.5.1`

Boot 4.2.1 manages Lombok (`1.18.48`), JSpecify (`1.0.1`) and JUnit (`6.1.3`). The Spotless plugin version fixes the default versions of palantir-java-format and ktlint. Thus `palantirJavaFormat()` and `ktlint()` stay without a version argument, as the task specifies.

Write the tests before the skeleton. The tests first fail, because no package has `@NullMarked` and virtual threads are off. The skeleton then makes them pass.

The smoke test sends a real HTTP request with `RestTestClient` to a server on a random port. MockMvc runs the request on the test thread, so it cannot show a virtual thread. `spring-boot-starter-webmvc-test` already contains `spring-boot-resttestclient`, so no extra dependency is necessary.

The plan removes `spring-boot-starter-validation-test`. The task lists only `spring-boot-starter-test`, `spring-boot-starter-webmvc-test` and `archunit-junit6` as test dependencies. The plan adds `org.jspecify:jspecify` without a version. The task pins JSpecify in its version table, and the code uses `@NullMarked` directly.

The plan renames `application.yaml` to `application.yml`, because the task names `application.yml`.

The current `.gitignore` ignores `gradle/wrapper/gradle-wrapper.jar`. The `*.jar` line comes after the `!gradle/wrapper/gradle-wrapper.jar` line, so `*.jar` wins. Research did not find this. Without the fix, a clean clone has no wrapper jar and AC-1 fails.

### Version 3 approach

The spec no longer requires `@NullMarked` packages. Research RQ-2 records the user decision to remove the residue in this iteration. The residue has three parts:

- 20 `package-info.java` files with `@NullMarked`
- the rule `nullMarkedPackages` and the helper `resideInNullMarkedPackage()` in `ArchitectureTest`
- the dependency `org.jspecify:jspecify` in `build.gradle.kts`

P-7 removes the three parts. P-8 runs the acceptance checks and the AC-8 probes again on the changed code. A new commit records the change. `AGENTS.md` forbids history rewrites, so the plan does not amend `58f03c1`.

The rule `onlyJSpecifyNullable` stays (C-15). The rule refers to the other `Nullable` types by name only. `spring-core` 7.1.1 declares `org.jspecify:jspecify` 1.0.1 in its `apiElements` variant. Thus `org.jspecify.annotations.Nullable` stays on the compile classpath without the direct dependency.

P-7 deletes the 20 `package-info.java` files. Empty `.gitkeep` files keep the package folders in Git (DR-6, version 4 feedback). Git keeps a parent folder when a child folder has a file. Thus a `.gitkeep` goes only into the 14 leaf folders that have no other file (R-17). The compiler ignores files without the `.java` extension in `src/main/java` and `src/test/java`.

The `@NullMarked` text in the older parts of this plan (Approach, P-2 expected result, R-4, R-9, R-10, R-14 PR-8) is history. P-7 and P-8 are the only open work.

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12, C-13, C-14, C-15.

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| Generate a new project from start.spring.io | The current skeleton already has the correct base package, Boot version and wrapper. A new project adds no value. |
| MockMvc for the virtual-thread test | MockMvc runs the request on the JUnit thread. The result is always `false`, so the test cannot prove AC-7. |
| `TestRestTemplate` for the virtual-thread test | Boot 4 moves it to `spring-boot-resttestclient` and Spring Framework 7 adds `RestTestClient` as the new API. The plan uses the new API. |
| Second `@AnalyzeClasses` as a nested class in `ArchitectureTest` | Gradle and the ArchUnit engine do not reliably discover nested classes. A missed rule passes in silence. See DR-2. |
| Two top-level classes in `ArchitectureTest.java` | The Error Prone check `MultipleTopLevelClasses` gives a warning, and `-Werror` fails the build. |
| Pin palantir-java-format and ktlint versions in `spotless` | The task specifies `palantirJavaFormat()` and `ktlint()` with no argument. The Spotless plugin version already fixes both versions. |
| Add `gradle/gradle-daemon-jvm.properties` to force a Java 21 daemon | The task does not ask for it. See DR-3 and "Not planned". |
| Version 3: keep the 20 `package-info.java` files with a package declaration only | The user chose a delete with `.gitkeep` files in the version 4 feedback. See DR-6. |
| Version 3: amend `58f03c1` | `AGENTS.md` forbids history rewrites by agents. See DR-7. |

## Decisions for review

DR-1 to DR-5 have a user answer from the review of version 1. DR-6 and DR-7 have a user answer from the review of version 3. The "Resolution" column records each answer.

| ID   | Decision | Proposal | Reason | Resolution |
|------|----------|----------|----------|------------|
| DR-1 | `AGENTS.md` lists `lombok.config` as off-limits. The task requires the agent to create it. | Create `lombok.config` once in S-11 with the exact content in R-7. Do not change it after that. | The file does not exist yet. The off-limits rule protects the guard rails from a change that relaxes them. T01 creates the guard rails. | Accepted. The user gives express consent to create `lombok.config` in T01. |
| DR-2 | The task asks for "a second `@AnalyzeClasses` over test classes" in `ArchitectureTest.java`. | Put the test-code rule in a separate file `TestCodeArchitectureTest.java` in the same package. | One file cannot hold two top-level test classes without an Error Prone warning. Nested classes have a risk of silent non-discovery. | Accepted. |
| DR-3 | The `java` on `PATH` is JDK 27. The task requires JDK 21.0.8 or newer to run the build. | Install Temurin `21.0.13.1+2-tem` with SDKMAN in S-35. Run every Gradle command with `JAVA_HOME=$HOME/.sdkman/candidates/java/21.0.13.1+2-tem`. Make no repository change for it. | Spotless runs palantir-java-format in the Gradle daemon JVM. JDK 27 is not tested with it. SDKMAN has no Java installed yet. `sdk` is a shell function, so each separate shell needs `JAVA_HOME`. | Changed in version 2. The user installed SDKMAN to change the JDK. |
| DR-4 | The branch is `feat/T01-bootstrap-project`. AC-13 requires `feature/T01` (RQ-1). | Rename the local branch with `git branch -m feature/T01` in S-1, before the commit. | The branch has no commits and is not on `origin`. The rename changes no history. | Accepted. The implementation agent renames the branch. |
| DR-5 | The plan has 34 steps, more than 20. | Continue as one task. Do not split it. | A split leaves some gates off. Then the next task starts on an incomplete base. 13 steps are checks and probes, not code. | Accepted. Version 2 has 35 steps. Version 3 has 47 steps, and 12 are open. |
| DR-6 | Research RQ-2 says "remove the `@NullMarked` `package-info.java` files". The spec still lists the packages, and test packages mirror them. | Keep the 20 files. Replace the content of each file with the package declaration only (R-17). | Git does not keep empty folders. A delete removes all packages except `com.pereira_a.sky` from the repo. If you prefer a delete, the plan changes S-40 and S-41. | Changed in version 4. Delete the 20 files. Add empty `.gitkeep` files to keep the folders (S-40, S-41, R-17). |
| DR-7 | `58f03c1` contains the residue. AC-13 asks for a Conventional Commit. | Add a second commit `chore(build): remove NullMarked package markers` (S-47). The squash merge makes one commit on `main`. | `AGENTS.md` forbids history rewrites by agents. The branch is not on `origin`, but an amend is still a rewrite. | Accepted. |

## Test plan

| ID  | Test | Location | Type | Proves |
|-----|------|----------|------|--------|
| T-1 | `ArchitectureTest` with all rules in R-10 | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` (NEW) | architecture | AC-7, AC-8 |
| T-2 | `TestCodeArchitectureTest.testCodeDoesNotUseJUnitAssertions` | `src/test/java/com/pereira_a/sky/TestCodeArchitectureTest.java` (NEW) | architecture | AC-8 |
| T-3 | `SkyApplicationIntegrationTest.contextStarts` | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` (NEW) | integration | AC-7 |
| T-4 | `SkyApplicationIntegrationTest.handlesRequestOnVirtualThread` | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` (NEW) | integration | AC-7, C-3 |
| T-5 | Probes PR-1 to PR-9 in R-14. The implement phase removes each probe after the run. | see R-14 | probe (manual) | AC-4, AC-5, AC-6, AC-8, AC-10 |
| T-6 | Command checks CK-1 to CK-5 in R-13 | shell | command check | AC-1, AC-2, AC-3, AC-9, AC-11, AC-12 |
| T-7 | `ArchitectureTest` without `nullMarkedPackages`: 11 rules, all pass | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | architecture | AC-7, AC-8 |
| T-8 | Probes PR-7 and PR-9 in R-14, run again on the version 3 code | see R-14 | probe (manual) | AC-8, AC-10 |
| T-9 | Command checks CK-2, CK-3 and CK-5 in R-13, run again on the version 3 code | shell | command check | AC-2, AC-3, AC-9, AC-12 |

Version 3 removes PR-8 from T-5. The spec no longer has the "package without `package-info.java`" probe.

## Phases and steps

P-1 to P-6 are done in commit `58f03c1`. Do not run them again. Start at P-7.

CAUTION: After S-35, run every `./gradlew` command with `JAVA_HOME=$HOME/.sdkman/candidates/java/21.0.13.1+2-tem` (DR-3).

### P-1: Branch and build configuration

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-35 | Run `source ~/.sdkman/bin/sdkman-init.sh && sdk install java 21.0.13.1+2-tem`. Do this step before S-1. | `~/.sdkman/candidates/java/21.0.13.1+2-tem` (NEW, outside the repo) | AC-1, C-7, DR-3 (version 2 feedback: "I installed sdk-man so we can change the JDK as we want") |
| S-1 | Run `git branch -m feature/T01`. | git branch | AC-13, C-12, DR-4 |
| S-2 | Move the line `!gradle/wrapper/gradle-wrapper.jar` to the line directly after `*.jar`. | `.gitignore` | AC-1, AC-2 |
| S-3 | Change `rootProject.name = "sky"` to `rootProject.name = "sky-project"`. | `settings.gradle.kts` | C-10 |
| S-4 | Create `.gitattributes` with the content in R-1. | `.gitattributes` (NEW) | AC-12 |
| S-5 | Create `.editorconfig` with the content in R-2. | `.editorconfig` (NEW) | AC-4 |
| S-6 | Replace the `plugins` block with the block in R-3. | `build.gradle.kts` | AC-1, AC-3, C-14 |
| S-7 | Replace the `dependencies` block with the block in R-4. | `build.gradle.kts` | AC-3, AC-7, C-3 |
| S-8 | Add the `spotless` block in R-5 after the `dependencies` block. | `build.gradle.kts` | AC-4, C-6 |
| S-9 | Add the line `import net.ltgt.gradle.errorprone.errorprone` as the first line. | `build.gradle.kts` | AC-5 |
| S-10 | Add the `JavaCompile` block in R-6 after the `spotless` block. | `build.gradle.kts` | AC-5, C-6, C-7 |
| S-11 | Create `lombok.config` with the content in R-7. | `lombok.config` (NEW) | AC-6, C-8, DR-1 |
| S-12 | Run `./gradlew spotlessApply` to format the current Java and Kotlin script files. | `build.gradle.kts`, `settings.gradle.kts`, `src/**/*.java` | AC-4 |

**Verify:** Run `./gradlew --version && ./gradlew compileJava compileTestJava spotlessCheck`.
**Expected result:** The output shows `Gradle 9.9.4` and a `21.0.13` JVM. The command exits 0.

### P-2: Tests first (red)

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-13 | Create `ArchitectureTest` with the annotation and rules in R-10. | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` (NEW) | T-1, C-2, C-4, C-5 |
| S-14 | Create `TestCodeArchitectureTest` with the annotation and rule in R-11. | `src/test/java/com/pereira_a/sky/TestCodeArchitectureTest.java` (NEW) | T-2, C-9, DR-2 |
| S-15 | Create `SkyApplicationIntegrationTest` with the content in R-12. | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` (NEW) | T-3, T-4 |
| S-16 | Delete `SkyApplicationTests.java`. `SkyApplicationIntegrationTest` replaces it. | `src/test/java/com/pereira_a/sky/SkyApplicationTests.java` | T-3 |
| S-17 | Run `./gradlew spotlessApply`. | `src/test/java/com/pereira_a/sky/*.java` | AC-4 |

**Verify:** Run `./gradlew test`.
**Expected result:** The command fails. Only two tests fail: the ArchUnit rule `nullMarkedPackages` and `handlesRequestOnVirtualThread`. All other tests pass.

### P-3: Application skeleton (green)

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-18 | Rename `application.yaml` to `application.yml`. | `src/main/resources/application.yaml`, `src/main/resources/application.yml` (NEW) | C-10 |
| S-19 | Replace all content of `application.yml` with the content in R-8. | `src/main/resources/application.yml` | AC-9, T-4, C-3, C-10 |
| S-20 | Create a `package-info.java` with R-9 content in each main package in R-9. | `src/main/java/com/pereira_a/sky/**/package-info.java` (NEW, 10 files) | T-1, AC-8 |
| S-21 | Create a `package-info.java` with R-9 content in each test package in R-9. | `src/test/java/com/pereira_a/sky/**/package-info.java` (NEW, 10 files) | T-1 |
| S-22 | Run `./gradlew spotlessApply`. | `src/**/*.java` | AC-4 |

**Verify:** Run `./gradlew build`.
**Expected result:** The command exits 0. The test report shows `ArchitectureTest`, `TestCodeArchitectureTest` and `SkyApplicationIntegrationTest`, and all pass.

### P-4: Acceptance checks

Each step uses the check procedure:

1. Run the command of the check in R-13.
2. Compare the output with the expected result in R-13.
3. Record the command, the exit code and the key output lines in `.agents/work/T01/implement.md`.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-23 | Do the check procedure for CK-1. | `.agents/work/T01/implement.md` | AC-1, T-6 |
| S-24 | Do the check procedure for CK-2. | `.agents/work/T01/implement.md` | AC-3, T-6 |
| S-25 | Do the check procedure for CK-3. | `.agents/work/T01/implement.md` | AC-9, T-6 |
| S-26 | Do the check procedure for CK-4. | `.agents/work/T01/implement.md` | AC-11, T-6 |
| S-27 | Do the check procedure for CK-5. | `.agents/work/T01/implement.md` | AC-2, AC-12, T-6 |

**Verify:** Run `./gradlew build`.
**Expected result:** The command exits 0. `implement.md` has one record for each of CK-1 to CK-5, and each record matches R-13.

### P-5: Gate probes

Each step uses the probe procedure:

1. Create the probe files in R-14.
2. Run the command of the probe in R-14.
3. Compare the result with the expected result in R-14. If they differ, stop and report.
4. Record the probe files, the command and the fail output lines in `.agents/work/T01/implement.md`.
5. Delete the probe files.

CAUTION: The PR description uses these records as AC-10 evidence. Record the real output. Do not summarize it.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-28 | Do the probe procedure for PR-1. | probe files in R-14, `.agents/work/T01/implement.md` | AC-4, AC-10, T-5 |
| S-29 | Do the probe procedure for PR-2 and PR-3. | probe files in R-14, `.agents/work/T01/implement.md` | AC-5, AC-10, T-5 |
| S-30 | Do the probe procedure for PR-4, PR-5 and PR-6. | probe files in R-14, `.agents/work/T01/implement.md` | AC-6, AC-10, T-5 |
| S-31 | Do the probe procedure for PR-7, PR-8 and PR-9. | probe files in R-14, `.agents/work/T01/implement.md` | AC-8, AC-10, T-5 |

**Verify:** Run `./gradlew build && git status --porcelain --untracked-files=all | grep -ci probe`.
**Expected result:** The build exits 0. The `grep` count is `0`.

### P-6: Commit

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-32 | Run `git add -A`. | all changed files | AC-13 |
| S-33 | Run `git status --short`. If a file outside R-15 is staged, stop and report. | R-15 | AC-10, AC-13 |
| S-34 | Run `git commit -m "chore(build): bootstrap project skeleton and quality gates"`. | git history | AC-13, C-12 |

**Verify:** Run `git log -1 --format=%s && git status --porcelain && git branch --show-current`.
**Expected result:** The output is `chore(build): bootstrap project skeleton and quality gates`, then no status lines, then `feature/T01`.

### P-7: Remove the `@NullMarked` residue

The P-1 CAUTION about `JAVA_HOME` also applies to P-7 and P-8.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-36 | Delete the `@ArchTest` field `nullMarkedPackages` and its annotation from `ArchitectureTest`. | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | AC-7, T-7, research RQ-2 |
| S-37 | Delete the method `resideInNullMarkedPackage()` from `ArchitectureTest`. | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | AC-7, T-7, research RQ-2 |
| S-38 | Delete the imports in R-16 from `ArchitectureTest`. Keep all other imports. | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | AC-5, T-7 |
| S-39 | Delete the line `implementation("org.jspecify:jspecify")` from the `dependencies` block. | `build.gradle.kts` | AC-3, research RQ-2 |
| S-40 | Delete the 20 `package-info.java` files in R-9. | `src/main/java/com/pereira_a/sky/**/package-info.java`, `src/test/java/com/pereira_a/sky/**/package-info.java` (20 files) | research RQ-2, DR-6 (version 4 feedback: "You should remove the package-info.java not only change them") |
| S-41 | Create an empty `.gitkeep` file in each of the 14 folders in R-17. | `src/main/java/com/pereira_a/sky/**/.gitkeep`, `src/test/java/com/pereira_a/sky/**/.gitkeep` (NEW, 14 files) | DR-6 (version 4 feedback: "To keep dirs use .gitkeep empty files") |
| S-42 | Run `./gradlew spotlessApply`. | `build.gradle.kts`, `src/**/*.java` | AC-4 |

**Verify:** Run `./gradlew build && grep -rn -e NullMarked -e 'org.jspecify:jspecify' src build.gradle.kts | wc -l && find src -name package-info.java | wc -l && find src -name .gitkeep -empty | wc -l`.
**Expected result:** The build exits 0. The test report shows 14 tests and 0 failures. The three counts are `0`, `0` and `14`.

### P-8: Checks, probes and commit

The check procedure and the probe procedure from P-4 and P-5 apply. Add the records to new sections "Acceptance checks (P-8)" and "Gate probes (P-8)" in `implement.md`. Do not change the P-4 and P-5 records.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-43 | Do the check procedure for CK-2, CK-3 and CK-5. | `.agents/work/T01/implement.md` | AC-2, AC-3, AC-9, AC-12, T-9 |
| S-44 | Do the probe procedure for PR-7. | probe files in R-14, `.agents/work/T01/implement.md` | AC-8, AC-10, T-8 |
| S-45 | Do the probe procedure for PR-9. | probe files in R-14, `.agents/work/T01/implement.md` | AC-8, AC-10, T-8 |
| S-46 | Run `git add -A && git status --short`. If a file outside R-18 is staged, stop and report. | R-18 | AC-10, AC-13 |
| S-47 | Run `git commit -m "chore(build): remove NullMarked package markers"`. | git history | AC-13, C-12, DR-7 |

**Verify:** Run `git log -2 --format=%s && git status --porcelain --untracked-files=all && git branch --show-current`.
**Expected result:** The output is `chore(build): remove NullMarked package markers`, then `chore(build): bootstrap project skeleton and quality gates`, then no status lines, then `feature/T01`.

The `pear-pr` phase pushes the branch and opens the draft PR (AC-13). That phase also lists the new dependencies in R-4 under "Notes for reviewers". It uses the version 3 note in R-4. For AC-10, it uses the P-8 records for PR-7 and PR-9, and the P-5 records for PR-1 to PR-6.

## Reference values

### R-1: `.gitattributes`

```
* text=auto
gradlew eol=lf
*.bat eol=crlf
```

### R-2: `.editorconfig`

```
root = true

[*]
charset = utf-8
end_of_line = lf
insert_final_newline = true
trim_trailing_whitespace = true
indent_style = space
indent_size = 4
max_line_length = 120

[*.{yml,yaml}]
indent_size = 2
```

### R-3: `plugins` block

```kotlin
plugins {
    java
    id("org.springframework.boot") version "4.2.1"
    id("io.spring.dependency-management") version "1.1.7"
    id("com.diffplug.spotless") version "8.12.0"
    id("net.ltgt.errorprone") version "5.2.0"
}
```

Keep `group`, `version`, the `java { toolchain { ... } }` block, `repositories` and `tasks.withType<Test>` as they are.

### R-4: `dependencies` block

```kotlin
dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.jspecify:jspecify")
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    testCompileOnly("org.projectlombok:lombok")
    testAnnotationProcessor("org.projectlombok:lombok")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("com.tngtech.archunit:archunit-junit6:1.5.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    errorprone("com.google.errorprone:error_prone_core:2.54.0")
}
```

New dependencies for the PR notes: Lombok, JSpecify, `spring-boot-starter-test`, `archunit-junit6`, `error_prone_core`. New plugins: Spotless, `net.ltgt.errorprone`.

Version 3: S-39 removes `org.jspecify:jspecify`. The PR notes list Lombok, `spring-boot-starter-validation`, `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`, `archunit-junit6` and `error_prone_core`. Do not list JSpecify.

### R-5: `spotless` block

```kotlin
spotless {
    java {
        palantirJavaFormat()
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
    kotlinGradle {
        ktlint()
    }
}
```

Do not set `enforceCheck = false`. The default `true` adds `spotlessCheck` to `check`.

### R-6: `JavaCompile` block

```kotlin
tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-XDaddTypeAnnotationsToSymbol=true")
    options.compilerArgs.add("-Werror")
    options.errorprone.disableWarningsInGeneratedCode = true
}
```

### R-7: `lombok.config`

```
config.stopBubbling = true
lombok.addLombokGeneratedAnnotation = true

lombok.data.flagUsage = error
lombok.value.flagUsage = error
lombok.builder.flagUsage = error
lombok.superBuilder.flagUsage = error
lombok.allArgsConstructor.flagUsage = error
lombok.toString.flagUsage = error
lombok.equalsAndHashCode.flagUsage = error
lombok.with.flagUsage = error
lombok.withBy.flagUsage = error
lombok.val.flagUsage = error
lombok.var.flagUsage = error
lombok.cleanup.flagUsage = error
lombok.sneakyThrows.flagUsage = error
lombok.synchronized.flagUsage = error
lombok.locked.flagUsage = error
lombok.nonNull.flagUsage = error
lombok.getter.lazy.flagUsage = error
lombok.jacksonized.flagUsage = error
lombok.fieldNameConstants.flagUsage = error
lombok.delegate.flagUsage = error
lombok.utilityClass.flagUsage = error
lombok.fieldDefaults.flagUsage = error
lombok.accessors.flagUsage = error
lombok.extensionMethod.flagUsage = error
lombok.helper.flagUsage = error
lombok.onX.flagUsage = error
lombok.standardException.flagUsage = error
lombok.experimental.flagUsage = error

lombok.log.apacheCommons.flagUsage = error
lombok.log.custom.flagUsage = error
lombok.log.flogger.flagUsage = error
lombok.log.javaUtilLogging.flagUsage = error
lombok.log.jbosslog.flagUsage = error
lombok.log.log4j.flagUsage = error
lombok.log.log4j2.flagUsage = error
lombok.log.xslf4j.flagUsage = error
```

Do not add `lombok.anyConstructor.flagUsage` or `lombok.log.flagUsage`. These keys also block `@RequiredArgsConstructor`, `@NoArgsConstructor` and `@Slf4j`. All keys come from `lombok/ConfigurationKeys.java` on the Lombok `master` branch.

### R-8: `application.yml`

```yaml
spring:
  application:
    name: sky-project
  threads:
    virtual:
      enabled: true
```

Do not set `server.port`. The default port is 8080.

### R-9: packages with `package-info.java`

Content of each file, with `<package>` replaced by the package name:

```java
@NullMarked
package <package>;

import org.jspecify.annotations.NullMarked;
```

Packages, in `src/main/java` and in `src/test/java`:

- `com.pereira_a.sky`
- `com.pereira_a.sky.user`
- `com.pereira_a.sky.user.api`
- `com.pereira_a.sky.user.service`
- `com.pereira_a.sky.user.persistence`
- `com.pereira_a.sky.externalproject`
- `com.pereira_a.sky.externalproject.api`
- `com.pereira_a.sky.externalproject.service`
- `com.pereira_a.sky.externalproject.persistence`
- `com.pereira_a.sky.common`

This list has 10 packages. S-20 and S-21 create 10 files each.

Version 4: S-40 deletes these 20 files. S-41 adds `.gitkeep` files from R-17.

### R-10: `ArchitectureTest`

Class annotation: `@AnalyzeClasses(packages = "com.pereira_a.sky", importOptions = ImportOption.DoNotIncludeTests.class)`.
Imports come from `com.tngtech.archunit.junit` and `com.tngtech.archunit.*`. Each rule is a `@ArchTest static final ArchRule` field.

| Field | Rule | `allowEmptyShould(true)` |
|-------|------|--------------------------|
| `featureLayers` | `layeredArchitecture().consideringOnlyDependenciesInLayers().withOptionalLayers(true)` with layer `Api` = `com.pereira_a.sky.*.api..`, `Service` = `com.pereira_a.sky.*.service..`, `Persistence` = `com.pereira_a.sky.*.persistence..`. Add `whereLayer("Api").mayNotBeAccessedByAnyLayer()`, `whereLayer("Service").mayOnlyBeAccessedByLayers("Api")` and `whereLayer("Persistence").mayOnlyBeAccessedByLayers("Service")`. | yes |
| `serviceAndPersistenceDoNotDependOnApi` | `noClasses().that().resideInAnyPackage("..service..", "..persistence..").should().dependOnClassesThat().resideInAPackage("..api..")` | yes |
| `userDoesNotUseExternalProjectPersistence` | `noClasses().that().resideInAPackage("com.pereira_a.sky.user..").should().dependOnClassesThat().resideInAPackage("com.pereira_a.sky.externalproject.persistence..")` | yes |
| `externalProjectDoesNotUseUserPersistence` | `noClasses().that().resideInAPackage("com.pereira_a.sky.externalproject..").should().dependOnClassesThat().resideInAPackage("com.pereira_a.sky.user.persistence..")` | yes |
| `noCyclesBetweenSlices` | `slices().matching("com.pereira_a.sky.(*)..").should().beFreeOfCycles()` | yes |
| `commonDoesNotDependOnFeatures` | `noClasses().that().resideInAPackage("com.pereira_a.sky.common..").should().dependOnClassesThat().resideInAnyPackage("com.pereira_a.sky.user..", "com.pereira_a.sky.externalproject..")` | yes |
| `nullMarkedPackages` | `classes().should(resideInNullMarkedPackage())`. The condition fails a class if `javaClass.getPackage().isAnnotatedWith(NullMarked.class)` is `false`. The event message names the class and the package. | no |
| `noJavaxDependencies` | `noClasses().should().dependOnClassesThat().resideInAPackage("javax..")` | no |
| `onlyJSpecifyNullable` | `noClasses().should().dependOnClassesThat(HasName.Predicates.name("org.springframework.lang.Nullable").or(name("javax.annotation.Nullable")).or(name("jakarta.annotation.Nullable")))` | no |
| `noFieldInjection` | `GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION` | no |
| `noStandardStreams` | `GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS` | no |
| `noJavaUtilLogging` | `GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING` | no |

Put this comment directly above each `.allowEmptyShould(true)` call: `// Remove allowEmptyShould once the first feature classes exist (T01).`
Define `resideInNullMarkedPackage()` as a `private static ArchCondition<JavaClass>` method in `ArchitectureTest`. Do not add `archunit.properties`.

Version 3: S-36 and S-37 remove `nullMarkedPackages` and `resideInNullMarkedPackage()`. The other 11 rules stay as they are. `noFieldInjection` keeps `allowEmptyShould(true)` from DV-1. Do not set `archRule.failOnEmptyShould`.

### R-11: `TestCodeArchitectureTest`

Class annotation: `@AnalyzeClasses(packages = "com.pereira_a.sky", importOptions = ImportOption.OnlyIncludeTests.class)`.

| Field | Rule |
|-------|------|
| `testCodeDoesNotUseJUnitAssertions` | `noClasses().should().dependOnClassesThat().haveFullyQualifiedName("org.junit.jupiter.api.Assertions")` |

### R-12: `SkyApplicationIntegrationTest`

- Class annotations:
  - `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)`
  - `@AutoConfigureRestTestClient` from `org.springframework.boot.resttestclient.autoconfigure`
  - `@Import(SkyApplicationIntegrationTest.VirtualThreadTestController.class)`
- Constructor: one constructor with the parameters `@Autowired ApplicationContext context` and `@Autowired RestTestClient client`. Store both in `private final` fields.
- `RestTestClient` comes from `org.springframework.test.web.servlet.client`.
- Nested class: `@RestController static class VirtualThreadTestController` with one method:
  `@GetMapping("/test/virtual-thread") boolean isVirtualThread()` that returns `Thread.currentThread().isVirtual()`.
- Test `contextStarts`: `assertThat(context.getBean(SkyApplication.class)).isNotNull()`.
- Test `handlesRequestOnVirtualThread`: `GET /test/virtual-thread` with `client`. Expect status 200. Read the body as `Boolean`. Then `assertThat(body).isTrue()`.
- Use AssertJ `assertThat` only.

Spring Boot excludes nested classes of test classes from component scan. Thus the `@Import` is necessary, and the controller does not leak into other test contexts.

### R-13: command checks

| ID | Command | Expected result |
|----|---------|-----------------|
| CK-1 | `./gradlew --version` | Exit 0. `Gradle 9.9.4`. `build.gradle.kts` contains `JavaLanguageVersion.of(21)`. |
| CK-2 | `./gradlew dependencies --configuration runtimeClasspath` | Exit 0. Contains `spring-boot:4.2.1`. Contains none of `spring-webflux`, `reactor-core`, `postgresql`, `h2`, `spring-security`. |
| CK-3 | `./gradlew bootRun` | The log contains `Tomcat started on port 8080`. The log contains no `ERROR` line. Stop the process after the log line. |
| CK-4 | `find . -name '*.kt*' -not -path './.git/*' -not -path './build/*' -not -path './.gradle/*'` | Only `./build.gradle.kts` and `./settings.gradle.kts`. |
| CK-5 | Each command in the `AGENTS.md` table, except `./gradlew bootRun`: `./gradlew build -x test`, `./gradlew spotlessApply`, `./gradlew spotlessCheck`, `./gradlew compileJava compileTestJava`, `./gradlew test`, `./gradlew test --tests "*ArchitectureTest"`, `./gradlew test --tests "*IntegrationTest"`, `./gradlew build` | Each command exits 0. CK-3 covers `./gradlew bootRun`. |

### R-14: probes

All probe file names contain `Probe`. The P-5 verify command uses this to find files that remain.

| ID | AC | Probe files (NEW, deleted after the run) | Command | Expected result |
|----|----|------------------------------------------|---------|-----------------|
| PR-1 | AC-4 | `src/main/java/com/pereira_a/sky/common/FormatProbe.java` with the content `package com.pereira_a.sky.common; public class FormatProbe{int  x=1 ;}` on one line | `./gradlew spotlessCheck`, then `./gradlew spotlessApply`, then `./gradlew spotlessCheck` | First run fails. `spotlessApply` exits 0. Last run exits 0. |
| PR-2 | AC-5 | `src/main/java/com/pereira_a/sky/common/ErrorProneProbe.java` with a method that calls `"x".trim();` and ignores the result | `./gradlew compileJava` | Fails with `[ReturnValueIgnored]`. |
| PR-3 | AC-5 | `src/test/java/com/pereira_a/sky/ErrorProneTestProbe.java` with a method that calls `"x".trim();` and ignores the result | `./gradlew compileTestJava` | Fails with `[ReturnValueIgnored]`. |
| PR-4 | AC-6 | `src/main/java/com/pereira_a/sky/common/LombokDataProbe.java` annotated `@Data`, with one `private String name;` field | `./gradlew compileJava` | Fails with a Lombok message that `@Data` is flagged. |
| PR-5 | AC-6 | `src/main/java/com/pereira_a/sky/common/LombokBuilderProbe.java` annotated `@Builder`, with one `private final String name;` field | `./gradlew compileJava` | Fails with a Lombok message that `@Builder` is flagged. |
| PR-6 | AC-6 | `src/main/java/com/pereira_a/sky/common/LombokAllowedProbe.java` annotated `@RequiredArgsConstructor` and `@Slf4j`, with `private final String name;` and a method `void logName()` that calls `log.info("Name: {}", name);` | `./gradlew compileJava` | Exit 0. |
| PR-7 | AC-8 | `src/main/java/com/pereira_a/sky/user/api/UserApiProbe.java` (empty public class) and `src/main/java/com/pereira_a/sky/user/service/UserServiceProbe.java` with a method `String describe(UserApiProbe api)` that returns `api.toString()` | `./gradlew test` | Fails. `ArchitectureTest` reports `serviceAndPersistenceDoNotDependOnApi` and `featureLayers`. |
| PR-8 | AC-8 | `src/main/java/com/pereira_a/sky/probe/NoPackageInfoProbe.java` (empty public class, no `package-info.java` in `probe`) | `./gradlew test` | Fails. `ArchitectureTest` reports `nullMarkedPackages`. |
| PR-9 | AC-8 | `src/test/java/com/pereira_a/sky/AssertEqualsProbeTest.java` with one `@Test` that calls `Assertions.assertEquals(1, 1)` | `./gradlew test` | Fails. `TestCodeArchitectureTest` reports `testCodeDoesNotUseJUnitAssertions`. |

For PR-8, also delete the folder `src/main/java/com/pereira_a/sky/probe/`.

Version 3: PR-8 is removed. The spec no longer has this probe, and the rule `nullMarkedPackages` no longer exists. For PR-7 on the version 3 code, the expected result stays the same. The `ArchitectureTest` failures are `featureLayers` and `serviceAndPersistenceDoNotDependOnApi` only.

### R-15: files in the commit

- `.gitignore`, `.gitattributes`, `.editorconfig`, `lombok.config`
- `build.gradle.kts`, `settings.gradle.kts`
- `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`
- `src/main/java/com/pereira_a/sky/SkyApplication.java`
- `src/main/resources/application.yml`
- The 20 `package-info.java` files from S-20 and S-21
- `src/test/java/com/pereira_a/sky/ArchitectureTest.java`
- `src/test/java/com/pereira_a/sky/TestCodeArchitectureTest.java`
- `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java`

### R-16: imports to delete from `ArchitectureTest` (version 3)

After S-36 and S-37, no code uses these imports:

- `import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;`
- `import com.tngtech.archunit.core.domain.JavaClass;`
- `import com.tngtech.archunit.lang.ArchCondition;`
- `import com.tngtech.archunit.lang.ConditionEvents;`
- `import com.tngtech.archunit.lang.SimpleConditionEvent;`
- `import org.jspecify.annotations.NullMarked;`

Keep the static import `HasName.Predicates.name`. The rule `onlyJSpecifyNullable` uses it.

### R-17: folders with `.gitkeep` (version 4)

Each `.gitkeep` file is empty (0 bytes). Put one file in each of these folders, in `src/main/java` and in `src/test/java`:

- `com/pereira_a/sky/user/api`
- `com/pereira_a/sky/user/service`
- `com/pereira_a/sky/user/persistence`
- `com/pereira_a/sky/externalproject/api`
- `com/pereira_a/sky/externalproject/service`
- `com/pereira_a/sky/externalproject/persistence`
- `com/pereira_a/sky/common`

This list has 7 folders, so S-41 creates 14 files. Do not add `.gitkeep` to these folders:

- `com/pereira_a/sky`: it contains Java classes.
- `com/pereira_a/sky/user` and `com/pereira_a/sky/externalproject`: their child folders contain a `.gitkeep`.

### R-18: files in the version 3 commit

- `build.gradle.kts`
- `src/test/java/com/pereira_a/sky/ArchitectureTest.java`
- The 20 `package-info.java` files that S-40 deletes
- The 14 `.gitkeep` files that S-41 creates

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-35, S-2, S-6, S-23 | T-6 (CK-1) |
| AC-2 | S-2, S-6 to S-12, S-27, S-43 | T-6 (CK-5), T-9 |
| AC-3 | S-6, S-7, S-24, S-39, S-43 | T-6 (CK-2), T-9 |
| AC-4 | S-5, S-8, S-12, S-28, S-42 | T-5 (PR-1) |
| AC-5 | S-9, S-10, S-29, S-38 | T-5 (PR-2, PR-3) |
| AC-6 | S-11, S-30 | T-5 (PR-4, PR-5, PR-6) |
| AC-7 | S-7, S-13, S-14, S-15, S-16, S-19, S-20, S-21, S-36, S-37, S-40, S-41 | T-1, T-3, T-4, T-7 |
| AC-8 | S-13, S-14, S-20, S-31, S-44, S-45 | T-1, T-2, T-5 (PR-7, PR-9), T-7, T-8 |
| AC-9 | S-19, S-25, S-43 | T-3, T-6 (CK-3), T-9 |
| AC-10 | S-28 to S-31, S-33, S-44 to S-46 | T-5, T-8 |
| AC-11 | S-26 | T-6 (CK-4) |
| AC-12 | S-4, S-27, S-43 | T-6 (CK-5), T-9 |
| AC-13 | S-1, S-32, S-33, S-34, S-46, S-47 | `pear-pr` phase |

## Do not change

| Item | Reason |
|------|--------|
| `gradle/wrapper/` | C-11: only `./gradlew wrapper` changes it. The wrapper is already on Gradle 9.9.4, the current 9.x release. |
| `AGENTS.md` | Off-limits. Only the project owner changes it. |
| `docs/decisions/` | ADR-001 and ADR-002 are Accepted and immutable. |
| `.github/pull_request_template.md` | The `pear-pr` phase uses it as it is. |
| `group = "com.pereira-a"` and `version` in `build.gradle.kts` | The task does not specify them. |
| `src/main/java/com/pereira_a/sky/SkyApplication.java` content | The class already matches the task. Only `spotlessApply` changes its format. |
| The `.agents/work/` line in `.gitignore` | The pipeline files stay local. |
| Database, Spring Security, Actuator, CI, Docker | Out of scope in `ingest.md`. |
| Commit `58f03c1` | `AGENTS.md` forbids history rewrites. P-8 adds a new commit (DR-7). |
| `ArchitectureTest` rules other than `nullMarkedPackages`, incl. `onlyJSpecifyNullable` | The spec keeps these rules (C-15). |
| `lombok.config`, `TestCodeArchitectureTest.java`, `SkyApplicationIntegrationTest.java`, `application.yml` | The version 3 spec change does not touch them. |

## Not planned

| Item | Reason |
|------|--------|
| `gradle/gradle-daemon-jvm.properties` to force a Java 21 daemon | It makes the JDK choice part of the repo. The task does not ask for it. DR-3 uses SDKMAN and `JAVA_HOME` instead. |
| `.sdkmanrc` with `java=21.0.13.1+2-tem` in the repo root | It lets SDKMAN users switch to the project JDK with `sdk env`. The task and the DR-3 feedback do not ask for a repo file. |
| Explicit palantir-java-format and ktlint versions in `spotless` | The task specifies the calls without a version. The Spotless plugin version fixes them. |
| Change `group` to match `sky-project` | Research R-2 lists it. The task does not specify a group. |
| Change the comment `(T01)` in the `allowEmptyShould` comments to the task of the first feature | The task does not name that task. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 2 | Applied review feedback. Feedback: "DR-1: I give express consent to touch lombok.config in this task / DR-2: Accept propsal / DR-3: I installed sdk-man so we can change the JDK as we want / DR-4: Implementation agent can change the branch to the correct one / DR-5: Its okay to be 34 steps". Added a "Resolution" column to the decisions. DR-3 now uses an SDKMAN Temurin 21 JDK instead of `/usr/lib/jvm/java-21-openjdk`. Added S-35 (JDK install) at the start of P-1. Changed the P-1 CAUTION and the P-1 expected result. Added `.sdkmanrc` to "Not planned". |
| 2 | The user approved version 2 ("Approved"). Set `review: approved`. |
| 3 | Re-plan after input changes: ingest version 3 (spec removed `package-info.java` and `@NullMarked`) and research version 3 (RQ-2: "remove the `@NullMarked` `package-info.java` files, the `nullMarkedPackages` rule + helper, and the `org.jspecify:jspecify` dependency in the current iteration"). Added P-7 (S-36 to S-42) and P-8 (S-43 to S-47). Added T-7, T-8, T-9, R-16, R-17, R-18, DR-6 and DR-7. Removed PR-8 from T-5 and AC-8. Added version 3 notes to Summary, Approach, DR-5, R-4, R-9, R-10 and R-14. Updated the traceability, "Do not change" and "Not planned". Set `review: pending`. |
| 4 | Applied review feedback. Feedback: "You should remove the package-info.java not only change them. To keep dirs use .gitkeep empty files. Yes , create a new commit for this changes". DR-6: S-40 now deletes the 20 `package-info.java` files. S-41 now creates 14 empty `.gitkeep` files. R-17 now lists the `.gitkeep` folders. R-18, the P-7 verify, the version 3 approach, the R-9 note and the alternatives row now follow this change. Removed the "Not planned" row about Javadoc in `package-info.java`, because the files no longer exist. DR-7: recorded the acceptance of the new commit. Set `review: pending`. |
| 4 | The user approved version 4 ("Plan approved"). Set `review: approved`. |
