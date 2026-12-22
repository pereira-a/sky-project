---
task_id: T01
phase: implement
version: 3
based_on_plan_version: 4
status: complete
gate: pass
branch: feature/T01
base_commit: c7d320c
steps_total: 47
steps_done: 47
deviations: 1
created_at: 2026-12-19T23:17:52Z
model: deepseek-v4-pro
---

# Implement: T01 - Bootstrap project

## Summary

Implemented all 47 steps across 8 phases on `feature/T01` (base `c7d320c`). Spotless,
Error Prone, Lombok and ArchUnit gates are active and each was proven to fail on a
violation (PR-1..PR-9, all probes removed). P-7/P-8 (plan version 4) removed the
`@NullMarked` residue: deleted the 20 `package-info.java` files, the `nullMarkedPackages`
rule and helper and the `org.jspecify:jspecify` dependency, and added 14 empty `.gitkeep`
files. Gate green: `spotlessApply`, `compileJava compileTestJava` and `test` all exit 0
(14 tests, 0 failures). One deviation (DV-1, resolved with approval): added
`allowEmptyShould(true)` to `ArchitectureTest.noFieldInjection`.

## Step log

| Step | Status | Files changed | Notes |
|------|--------|---------------|-------|
| S-35 | done | `~/.sdkman/candidates/java/21.0.13.1+2-tem` (outside repo) | Installed Temurin 21.0.13.1+2 via SDKMAN |
| S-1 | done | git branch | Renamed `feat/T01-bootstrap-project` -> `feature/T01` |
| S-2 | done | `.gitignore` | Moved `!gradle/wrapper/gradle-wrapper.jar` after `*.jar` |
| S-3 | done | `settings.gradle.kts` | `rootProject.name = "sky-project"` |
| S-4 | done | `.gitattributes` (NEW) | R-1 content |
| S-5 | done | `.editorconfig` (NEW) | R-2 content |
| S-6 | done | `build.gradle.kts` | plugins block = R-3 |
| S-7 | done | `build.gradle.kts` | dependencies block = R-4 |
| S-8 | done | `build.gradle.kts` | spotless block = R-5 |
| S-9 | done | `build.gradle.kts` | errorprone import first line |
| S-10 | done | `build.gradle.kts` | JavaCompile block = R-6 |
| S-11 | done | `lombok.config` (NEW) | R-7 content |
| S-12 | done | `build.gradle.kts`, `settings.gradle.kts`, `src/**/*.java` | spotlessApply BUILD SUCCESSFUL |
| S-13 | done | `ArchitectureTest.java` (NEW) | R-10 rules |
| S-14 | done | `TestCodeArchitectureTest.java` (NEW) | R-11 rule |
| S-15 | done | `SkyApplicationIntegrationTest.java` (NEW) | R-12 content |
| S-16 | done | `SkyApplicationTests.java` (deleted) | Replaced by integration test |
| S-17 | done | `src/test/java/com/pereira_a/sky/*.java` | spotlessApply BUILD SUCCESSFUL |
| S-18 | done | `application.yaml` -> `application.yml` (NEW) | Renamed |
| S-19 | done | `application.yml` | R-8 content (name sky-project, virtual threads on) |
| S-20 | done | 10 `package-info.java` in main (NEW) | R-9 content |
| S-21 | done | 10 `package-info.java` in test (NEW) | R-9 content |
| S-22 | done | `src/**/*.java` | spotlessApply |
| S-23 | done | `.agents/work/T01/implement.md` | CK-1 pass |
| S-24 | done | `.agents/work/T01/implement.md` | CK-2 pass |
| S-25 | done | `.agents/work/T01/implement.md` | CK-3 pass |
| S-26 | done | `.agents/work/T01/implement.md` | CK-4 pass |
| S-27 | done | `.agents/work/T01/implement.md` | CK-5 pass |
| S-28 | done | probe files, `.agents/work/T01/implement.md` | PR-1 pass (spotless fails then fixes) |
| S-29 | done | probe files, `.agents/work/T01/implement.md` | PR-2 + PR-3 pass (Error Prone fails) |
| S-30 | done | probe files, `.agents/work/T01/implement.md` | PR-4 + PR-5 + PR-6 pass (Lombok gates) |
| S-31 | done | probe files, `.agents/work/T01/implement.md` | PR-7 + PR-8 + PR-9 pass (ArchUnit gates) |
| S-32 | done | all changed files | `git add -A` |
| S-33 | done | R-15 | staged files match R-15 (35 files) |
| S-34 | done | git history | `chore(build): bootstrap project skeleton and quality gates` |
| S-36 | done | `ArchitectureTest.java` | Deleted `nullMarkedPackages` field + annotation |
| S-37 | done | `ArchitectureTest.java` | Deleted `resideInNullMarkedPackage()` helper |
| S-38 | done | `ArchitectureTest.java` | Deleted R-16 imports (`classes`, `JavaClass`, `ArchCondition`, `ConditionEvents`, `SimpleConditionEvent`, `NullMarked`) |
| S-39 | done | `build.gradle.kts` | Deleted `implementation("org.jspecify:jspecify")` |
| S-40 | done | 20 `package-info.java` files | Deleted |
| S-41 | done | 14 `.gitkeep` files | Created empty files in R-17 folders |
| S-42 | done | `build.gradle.kts`, `src/**/*.java` | spotlessApply BUILD SUCCESSFUL |
| S-43 | done | `.agents/work/T01/implement.md` | CK-2, CK-3, CK-5 pass (P-8) |
| S-44 | done | probe files, `.agents/work/T01/implement.md` | PR-7 pass (`featureLayers` + `serviceAndPersistenceDoNotDependOnApi`) |
| S-45 | done | probe file, `.agents/work/T01/implement.md` | PR-9 pass (`testCodeDoesNotUseJUnitAssertions`) |
| S-46 | done | R-18 | staged files match R-18 (36 files) |
| S-47 | done | git history | `chore(build): remove NullMarked package markers` |

## Tests: red to green

| Test | Failed first (red) | Passes (green) |
|------|--------------------|----------------|
| T-1 `ArchitectureTest` (nullMarkedPackages) | `SkyApplication is in package com.pereira_a.sky, which is not annotated with @NullMarked` | P-3 verify |
| T-2 `TestCodeArchitectureTest` | passes (no red) | — |
| T-3 `SkyApplicationIntegrationTest.contextStarts` | passes (no red) | — |
| T-4 `SkyApplicationIntegrationTest.handlesRequestOnVirtualThread` | `Expecting value to be true but was false` | P-3 verify |

## Phase verification

| Phase | Command | Result | Attempts | Commit |
|-------|---------|--------|----------|--------|
| P-1 | `./gradlew --version && ./gradlew compileJava compileTestJava spotlessCheck` | pass (Gradle 9.9.4, JVM 21.0.13.1, exit 0) | 1 | P-6 |
| P-2 | `./gradlew test` | pass (red as expected: 2 tests fail — nullMarkedPackages, handlesRequestOnVirtualThread) | 2 | — |
| P-3 | `./gradlew build` | pass (exit 0, 15 tests, 0 failures) | 1 | — |
| P-4 | `./gradlew build` | pass (exit 0) | 1 | — |
| P-5 | `./gradlew build && git status --porcelain --untracked-files=all \| grep -ci probe` | pass (build exit 0, probe count 0) | 1 | — |
| P-6 | `git log -1 --format=%s && git status --porcelain && git branch --show-current` | pass (commit msg, no status lines, `feature/T01`) | 1 | `58f03c1` |
| P-7 | `./gradlew build && grep -rn -e NullMarked -e 'org.jspecify:jspecify' src build.gradle.kts \| wc -l && find src -name package-info.java \| wc -l && find src -name .gitkeep -empty \| wc -l` | pass (build exit 0, 14 tests 0 failures; counts 0/0/14) | 1 | — |
| P-8 | `git log -2 --format=%s && git status --porcelain --untracked-files=all && git branch --show-current` | pass (commit msg, no status lines, `feature/T01`) | 1 | `705634d` |

## Acceptance checks (P-4)

| ID | Command | Exit code | Key output |
|----|---------|-----------|------------|
| CK-1 | `./gradlew --version` | 0 | `Gradle 9.9.4`; `Launcher JVM: 21.0.13.1`; `build.gradle.kts:16` = `languageVersion = JavaLanguageVersion.of(21)` |
| CK-2 | `./gradlew dependencies --configuration runtimeClasspath` | 0 | contains `spring-boot:4.2.1`; no `spring-webflux`/`reactor-core`/`postgresql`/`h2`/`spring-security` |
| CK-3 | `./gradlew bootRun` (stopped after startup) | 0 | `Tomcat started on port 8080 (http) with context path '/'`; no `ERROR` lines |
| CK-4 | `find . -name '*.kt*' -not -path './.git/*' -not -path './build/*' -not -path './.gradle/*'` | 0 | only `./build.gradle.kts` and `./settings.gradle.kts` |
| CK-5 | `./gradlew build -x test`, `spotlessApply`, `spotlessCheck`, `compileJava compileTestJava`, `test`, `test --tests *ArchitectureTest`, `test --tests *IntegrationTest`, `build` | 0 (all 8) | each command exits 0 |

## Acceptance checks (P-8)

| ID | Command | Exit code | Key output |
|----|---------|-----------|------------|
| CK-2 | `./gradlew dependencies --configuration runtimeClasspath` | 0 | contains `spring-boot:4.2.1`; no `spring-webflux`/`reactor-core`/`postgresql`/`h2`/`spring-security` |
| CK-3 | `./gradlew bootRun` (stopped after startup) | 0 | `Tomcat started on port 8080 (http) with context path '/'`; 0 `ERROR` lines |
| CK-5 | `./gradlew build -x test`, `spotlessApply`, `spotlessCheck`, `compileJava compileTestJava`, `test`, `test --tests *ArchitectureTest`, `test --tests *IntegrationTest`, `build` | 0 (all 8) | each command exits 0 |

## Gate probes (P-5)

| ID | Probe files (NEW, deleted after) | Command | Result |
|----|----------------------------------|---------|--------|
| PR-1 | `common/FormatProbe.java` | `spotlessCheck` -> `spotlessApply` -> `spotlessCheck` | check exit 1: "The following files had format violations: src/main/java/com/pereira_a/sky/common/FormatProbe.java"; apply exit 0; check exit 0 |
| PR-2 | `common/ErrorProneProbe.java` | `compileJava` | exit 1: `[ReturnValueIgnored] Return value of 'trim' must be used` (ErrorProneProbe.java:6) |
| PR-3 | `ErrorProneTestProbe.java` (test) | `compileTestJava` | exit 1: `[ReturnValueIgnored] Return value of 'trim' must be used` (ErrorProneTestProbe.java:6) |
| PR-4 | `common/LombokDataProbe.java` | `compileJava` | exit 1: `Use of @Data is flagged according to lombok configuration.` |
| PR-5 | `common/LombokBuilderProbe.java` | `compileJava` | exit 1: `Use of @Builder is flagged according to lombok configuration.` |
| PR-6 | `common/LombokAllowedProbe.java` | `compileJava` | exit 0 (allowed: `@RequiredArgsConstructor` + `@Slf4j`) |
| PR-7 | `user/api/UserApiProbe.java`, `user/service/UserServiceProbe.java` | `test` | exit 1: `ArchitectureTest > featureLayers FAILED`, `ArchitectureTest > serviceAndPersistenceDoNotDependOnApi FAILED` |
| PR-8 | `probe/NoPackageInfoProbe.java` | `test` | exit 1: `ArchitectureTest > nullMarkedPackages FAILED` ("com.pereira_a.sky.probe.NoPackageInfoProbe is in package com.pereira_a.sky.probe, which is not annotated with @NullMarked") |
| PR-9 | `AssertEqualsProbeTest.java` (test) | `test` | exit 1: `TestCodeArchitectureTest > testCodeDoesNotUseJUnitAssertions FAILED` ("Method <com.pereira_a.sky.AssertEqualsProbeTest.testEquals()> calls method <org.junit.jupiter.api.Assertions.assertEquals(int, int)>") |

All probe files deleted after the run; `git status --porcelain --untracked-files=all | grep -ci probe` = 0.

## Gate probes (P-8)

| ID | Probe files (NEW, deleted after) | Command | Result |
|----|----------------------------------|---------|--------|
| PR-7 | `user/api/UserApiProbe.java`, `user/service/UserServiceProbe.java` | `test` | exit 1: `ArchitectureTest > featureLayers FAILED`, `ArchitectureTest > serviceAndPersistenceDoNotDependOnApi FAILED` |
| PR-9 | `AssertEqualsProbeTest.java` (test) | `test` | exit 1: `TestCodeArchitectureTest > testCodeDoesNotUseJUnitAssertions FAILED` (15 tests, 1 failed) |

All probe files deleted after the run; `find src -name '*Probe*.java' | wc -l` = 0.

## Gate

| Check | Command | Exit code | Result |
|-------|---------|-----------|--------|
| Format | `./gradlew spotlessApply` | 0 | up-to-date, no changes |
| Lint | `./gradlew compileJava compileTestJava` | 0 | no Error Prone findings |
| Tests | `./gradlew test` | 0 | 14 tests, 0 failures |

## Changed files vs plan

All 35 files are in R-15 (verified via `git diff --name-only c7d320c`).

| File | In plan |
|------|---------|
| `.gitignore`, `.gitattributes`, `.editorconfig`, `lombok.config` | yes (R-15) |
| `build.gradle.kts`, `settings.gradle.kts` | yes (R-15) |
| `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties` | yes (R-15) |
| `src/main/java/com/pereira_a/sky/SkyApplication.java` | yes (R-15) |
| `src/main/resources/application.yml` | yes (R-15) |
| 20 x `package-info.java` (10 main + 10 test) | yes (R-15) |
| `ArchitectureTest.java`, `TestCodeArchitectureTest.java`, `SkyApplicationIntegrationTest.java` | yes (R-15) |

P-8 commit `705634d` (R-18): `build.gradle.kts`, `ArchitectureTest.java`, 20 `package-info.java` deleted, 14 `.gitkeep` created. Net `git diff --name-only c7d320c` = 29 files, all in R-15 ∪ R-18.

## Deviations

| ID   | Step | What happened | Needed |
|------|------|---------------|--------|
| DV-1 | P-2 verify | `./gradlew test` failed with 3 tests instead of the 2 the plan expects. Extra failure: `ArchitectureTest.noFieldInjection` — `GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION` is `noFields().should(...)`; the skeleton has zero fields, so ArchUnit reports "failed to check any classes" (empty should). R-10 lists this rule with `allowEmptyShould(true)` = "no". | RESOLVED: user approved `allowEmptyShould(true)` on `noFieldInjection`. Applied; P-2 now fails with exactly the 2 expected tests. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial implementation |
| 2 | Feedback: "Approved: allowEmptyShould(true) on noFieldInjection". Added `allowEmptyShould(true)` to `ArchitectureTest.noFieldInjection` (DV-1). |
| 3 | Resume on plan version 4 (approved). Implemented P-7 (S-36..S-42) and P-8 (S-43..S-47): removed the `@NullMarked` residue per research RQ-2 — deleted the `nullMarkedPackages` rule + `resideInNullMarkedPackage()` helper + R-16 imports, removed `org.jspecify:jspecify`, deleted 20 `package-info.java` files, added 14 empty `.gitkeep` files, re-ran CK-2/CK-3/CK-5 and PR-7/PR-9, committed `chore(build): remove NullMarked package markers` (`705634d`). |
