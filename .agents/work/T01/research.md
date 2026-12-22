---
task_id: T01
phase: research
version: 3
based_on_ingest_version: 3
status: complete
gate: pass
blocking_questions: 0
contradicted_assumptions: 0
created_at: 2026-12-20T00:45:00Z
model: deepseek-v4-pro
---

# Research: T01 - Bootstrap project

## Summary

The bootstrap is implemented and committed (`58f03c1` on `feature/T01`, working tree clean) and was verified GO against the pre-update spec. The current spec (v3) removed the `@NullMarked` package-info requirement, but the committed code still carries 20 `@NullMarked` `package-info.java` files, the `nullMarkedPackages` ArchUnit rule and the `org.jspecify:jspecify` dependency. The binding constraints are ADR-001 (Spring MVC, Java 21, Boot 4.2, virtual threads) and ADR-002 (package-by-feature + ArchUnit, Spotless + Error Prone), codified in `AGENTS.md`. Removing the `@NullMarked` residue and the `org.jspecify:jspecify` dependency is confirmed as in-scope for this iteration (RQ-2 resolved).

## Project guidance

| Source | Relevant points |
|--------|-----------------|
| `AGENTS.md` | Runtime Java 21 + Boot 4.2 via wrapper (`AGENTS.md:17`); command table and gate (`AGENTS.md:24-37`); testing strategy incl. `ArchitectureTest` at `src/test/java/<base package>/ArchitectureTest.java` (`AGENTS.md:45`); AssertJ-only, no JUnit `assertEquals` (`AGENTS.md:50`); Java-only, Kotlin only in build scripts (`AGENTS.md:58-59`); `jakarta.*` not `javax.*` (`AGENTS.md:60`); constructor injection only (`AGENTS.md:61`); Lombok whitelist of 5 annotations, `lombok.config` forbids the rest (`AGENTS.md:62-63`); Error Prone warnings fail build, suppression needs comment (`AGENTS.md:79`); 3-layer architecture (`AGENTS.md:80`); package-by-feature layering and `ArchitectureTest` enforcement (`AGENTS.md:86-90`); only Accepted ADRs are binding (`AGENTS.md:84`); off-limits paths incl. `gradle/wrapper/`, `lombok.config`, `AGENTS.md` (`AGENTS.md:100,102,103`); branch `feature/<task-id>`, Conventional Commits (`AGENTS.md:117-119`); new deps noted in PR (`AGENTS.md:112`); PR template + draft (`AGENTS.md:124,129`) |
| `docs/decisions/ADR-001 - Runtime and web stack.md` | Decision Outcome (`ADR-001:38`): Spring MVC on Java 21, Boot 4.2; `spring-boot-starter-webmvc` not webflux (`ADR-001:45`); `spring.threads.virtual.enabled=true` as a side setting (`ADR-001:46`). Virtual-thread pinning caveat: `ReentrantLock` not `synchronized` around blocking calls (Consequences) |
| `docs/decisions/ADR-002 - Architecture and quality gates.md` | Decision Outcome (`ADR-002:49`): A1 package-by-feature + ArchUnit and B1 Spotless (palantir-java-format) + Error Prone. Spotless/Error Prone specifics (`ADR-002:63-64`); Error Prone on JDK 21 needs `-XDaddTypeAnnotationsToSymbol=true` (JDK 21.0.8+) (`ADR-002:74`). No `@NullMarked`/NullAway requirement remains in this ADR |
| `.github/pull_request_template.md` | PR template with a "Notes for reviewers" section (target of AC-13) |

## Acceptance criteria map

| AC   | Components and files | Behavior today | Notes |
|------|----------------------|----------------|-------|
| AC-1 | `gradle/wrapper/gradle-wrapper.properties:3`, `build.gradle.kts:14-17` | Wrapper pins Gradle 9.9.4; toolchain requests Java 21 (`JavaLanguageVersion.of(21)` at `build.gradle.kts:16`) | met. Default `java` on PATH is JDK 27 (mise); the gate ran with `JAVA_HOME=$HOME/.sdkman/candidates/java/21.0.13.1+2-tem` |
| AC-2 | `build.gradle.kts:1-59` | Full build with all plugins (boot 4.2.1, dependency-management 1.1.7, spotless 8.12.0, errorprone 5.2.0); `./gradlew build` exits 0 (verify re-ran in repo and clean clone) | met |
| AC-3 | `build.gradle.kts:5,24-36` | Boot plugin 4.2.1; deps `spring-boot-starter-webmvc`, `-validation`, `org.jspecify:jspecify`, Lombok, `-starter-test`, `-webmvc-test`, `archunit-junit6:1.5.1`, `junit-platform-launcher`, `error_prone_core:2.54.0`. No webflux, reactor, DB driver or security (verify grep = 0 matches) | met. `org.jspecify:jspecify` is present (see RQ-2) |
| AC-4 | `build.gradle.kts:39-49` | Spotless `java { palantirJavaFormat(); removeUnusedImports(); trimTrailingWhitespace(); endWithNewline() }` + `kotlinGradle { ktlint() }`; `spotlessCheck` part of `check` | met (probe PR-1 reproduced: check fails on bad format, `spotlessApply` fixes) |
| AC-5 | `build.gradle.kts:8,36,51-54` | Error Prone on every `JavaCompile` with `-XDaddTypeAnnotationsToSymbol=true` (`:52`) and `-Werror` (`:53`); `disableWarningsInGeneratedCode = true` (`:54`) | met (probes PR-2/PR-3 reproduced `[ReturnValueIgnored]` on main and test) |
| AC-6 | `lombok.config:1-40`, `build.gradle.kts:28-31` | `lombok.config` flags `data`, `builder`, `allArgsConstructor`, `toString`, etc. as `error`; Lombok wired `compileOnly`+`annotationProcessor` for main and test | met (probes PR-4/5/6 reproduced) |
| AC-7 | `src/test/java/com/pereira_a/sky/ArchitectureTest.java:20-125`, `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java:15-51` | `ArchitectureTest` holds 12 rules; `SkyApplicationIntegrationTest` asserts context starts (`:29`) and a request runs on a virtual thread (`:34`, test-only controller `:48-51`); 15 tests pass | met. `nullMarkedPackages` is one of the 12 rules and is now out of scope (see AC-8/R-6) |
| AC-8 | `src/test/java/com/pereira_a/sky/ArchitectureTest.java`, `src/test/java/com/pereira_a/sky/TestCodeArchitectureTest.java:10-15` | Two probes reproduced: a `user.service`→`user.api` import fails `featureLayers` (`ArchitectureTest.java:24-40`) and `serviceAndPersistenceDoNotDependOnApi` (`:43-50`); `Assertions.assertEquals` fails `TestCodeArchitectureTest` (`:14-15`) | met for the two probes in the current spec. The pre-v3 "package without `package-info.java`" probe (`nullMarkedPackages`, `ArchitectureTest.java:90,114-125`) is no longer in the spec but the rule still exists in code |
| AC-9 | `src/main/java/com/pereira_a/sky/SkyApplication.java:6-11`, `src/main/resources/application.yml:1-6` | `@SpringBootApplication` main; config sets `spring.application.name: sky-project` (`:3`) and `spring.threads.virtual.enabled: true` (`:4-6`); `./gradlew bootRun` starts Tomcat on 8080 with no `ERROR` lines | met |
| AC-10 | git state | No probe file is committed (`git ls-files`); probe records with real output live in `implement.md` "Gate probes" | met pre-PR. The PR description listing each probe and its output is `pear-pr` work, not done yet (no PR opened) |
| AC-11 | repo scan | Only `build.gradle.kts` and `settings.gradle.kts` are Kotlin build scripts; no `.kt` files anywhere | met |
| AC-12 | `AGENTS.md:24-33` | Every non-DB command (`build -x test`, `spotlessApply`, `spotlessCheck`, `compileJava compileTestJava`, `test`, `test --tests *ArchitectureTest`, `test --tests *IntegrationTest`, `build`, `bootRun`) exits 0 in a clean clone | met |
| AC-13 | git state, `.github/pull_request_template.md` | Branch `feature/T01`; one commit `58f03c1` (`chore(build): bootstrap project skeleton and quality gates`, Conventional Commit); no draft PR yet, template not yet filled | met pre-PR. Draft PR + "Notes for reviewers" (deps list) is `pear-pr` work |

## Relevant code

| Path | Role | Why it matters |
|------|------|----------------|
| `build.gradle.kts` | Gradle build: plugins, toolchain, dependencies, Spotless + Error Prone config | Entry point for AC-1/2/3/4/5/6; `:5-8` pinned plugin versions, `:27` jspecify, `:39-49` Spotless, `:51-54` Error Prone |
| `settings.gradle.kts` | Gradle settings | `rootProject.name = "sky-project"` (`:1`) |
| `gradle/wrapper/gradle-wrapper.properties` | Wrapper version | Pins Gradle 9.9.4 (`:3`) |
| `lombok.config` | Lombok guard rails | Flags every non-whitelisted feature as `error` (`:1-40`) |
| `src/main/java/com/pereira_a/sky/SkyApplication.java` | Spring Boot entry point | `@SpringBootApplication` (`:6`) |
| `src/main/resources/application.yml` | App config | `sky-project` name (`:3`), virtual threads on (`:4-6`) |
| `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | ArchUnit rules | 12 rules (`:24-125`), incl. out-of-scope `nullMarkedPackages` (`:90,114-125`) |
| `src/test/java/com/pereira_a/sky/TestCodeArchitectureTest.java` | ArchUnit over test classes | Forbids `org.junit.jupiter.api.Assertions` (`:10-15`) |
| `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` | Smoke + virtual-thread test | `@SpringBootTest` context + `Thread.currentThread().isVirtual()` (`:15-51`) |
| 20 x `package-info.java` (10 main + 10 test) | `@NullMarked` package markers | Residue: spec v3 no longer carries `@NullMarked` package-info files (see R-6) |
| `.editorconfig`, `.gitattributes`, `.gitignore`, `.github/pull_request_template.md` | Repo conventions | AC-13, formatting agreement |

## Patterns to follow

| Pattern | Example | Applies to |
|---------|---------|------------|
| Gradle Kotlin DSL + Spring Boot plugin with Java toolchain | `build.gradle.kts:3-17` | baseline for every later task |
| Spotless config (palantir-java-format + ktlint) | `build.gradle.kts:39-49` | future formatting |
| Error Prone on every `JavaCompile` with `-Werror` | `build.gradle.kts:51-54` | future lint |
| Lombok guard rails via `lombok.config` | `lombok.config:1-40` | future Lombok use |
| ArchUnit layering + boundary rules with `allowEmptyShould(true)` + removal comment | `src/test/java/com/pereira_a/sky/ArchitectureTest.java:24-125` | first feature task |
| `@SpringBootTest` smoke test with virtual-thread assertion | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java:15-51` | later integration tests |

## Tests

- **Framework:** JUnit 6 (Boot-managed), AssertJ; ArchUnit via `archunit-junit6:1.5.1`.
- **Location:** `src/test/java/com/pereira_a/sky/` (base package `com.pereira_a.sky`).
- **Run:**
  - All: `./gradlew test`
  - Architecture: `./gradlew test --tests "*ArchitectureTest"`
  - Integration: `./gradlew test --tests "*IntegrationTest"`
- **Current test files:** `ArchitectureTest` (12 rules), `TestCodeArchitectureTest` (1 rule), `SkyApplicationIntegrationTest` (2 tests) — 15 tests, 0 failures (verify re-run).
- **Not covered today:** no unit/slice tests, expected for a bootstrap task with no business code. The `nullMarkedPackages` rule (`ArchitectureTest.java:90`) is out-of-scope residue (spec v3).

## Constraints

| ID  | Constraint | Source | Applies to |
|-----|------------|--------|------------|
| C-1 | Java 21 only; never write Kotlin source files (only the two build scripts) | `AGENTS.md:58-59` | AC-1, AC-11 |
| C-2 | Spring Boot 4 APIs: `jakarta.*` and Jackson 3, never `javax.*` | `AGENTS.md:60` | AC-8 (`noJavaxDependencies`) |
| C-3 | Spring MVC + `spring-boot-starter-webmvc`, no webflux; `spring.threads.virtual.enabled=true` | `docs/decisions/ADR-001 ...` (`:45-46`), Decision Outcome | AC-3, AC-9 |
| C-4 | Package by feature (`user`, `externalproject`, `common`), layers `api`→`service`→`persistence` one way | `AGENTS.md:86-87`, `docs/decisions/ADR-002 ...` (Decision Outcome A1, `:49`) | AC-8 |
| C-5 | `service`/`persistence` never import `api`; no cross-feature `persistence`; `ArchitectureTest` enforces | `AGENTS.md:88-90` | AC-8 |
| C-6 | Spotless (palantir-java-format) + Error Prone as build gates; Error Prone warnings are errors | `docs/decisions/ADR-002 ...` (`:63-64`), `AGENTS.md:28-29,79` | AC-4, AC-5 |
| C-7 | Error Prone on JDK 21 needs `-XDaddTypeAnnotationsToSymbol=true` (JDK 21.0.8+) | `docs/decisions/ADR-002 ...` (`:74`), `.agents/work/T01/spec.md` (Static analysis) | AC-5 |
| C-8 | Lombok whitelist: only `@RequiredArgsConstructor`, `@Slf4j`, `@Getter`, `@Setter`, `@NoArgsConstructor`; `lombok.config` forbids the rest | `AGENTS.md:62-63` | AC-6 |
| C-9 | AssertJ for all assertions; no JUnit `assertEquals` | `AGENTS.md:50` | AC-8 |
| C-10 | `rootProject.name = "sky-project"`, `spring.application.name: sky-project` | `.agents/work/T01/spec.md` (Scope → Gradle and build; Application skeleton) | AC-1, AC-9 |
| C-11 | `gradle/wrapper/` is managed only by `./gradlew wrapper`; `lombok.config` and `AGENTS.md` are off-limits | `AGENTS.md:100,102,103` | AC-1, AC-6 |
| C-12 | Branch `feature/<task-id>`, Conventional Commits, 72-char subject | `AGENTS.md:117-119` | AC-13 |
| C-13 | Draft PR, template filled, new dependencies under "Notes for reviewers" | `AGENTS.md:112,124,129` | AC-10, AC-13 |
| C-14 | All plugin/tool versions pinned; no `latest.release` or `+` | `.agents/work/T01/spec.md` (Scope → Gradle and build) | AC-1 |
| C-15 | Only `org.jspecify.annotations.Nullable` allowed for nullness annotations; no `org.springframework.lang.Nullable` / `javax.annotation.Nullable` / `jakarta.annotation.Nullable` | `.agents/work/T01/spec.md` (Architecture tests, `:100`); implemented as `onlyJSpecifyNullable` in `ArchitectureTest.java:97-101` | AC-8 |

## Assumptions check

| Ingest ID | Status | Evidence |
|-----------|--------|----------|
| A-1 | confirmed | `AGENTS.md:84` (only Accepted ADRs are binding); `AGENTS.md:17` and `AGENTS.md:86-90` restate the ADR-001/002 decisions as binding; both ADRs live in `docs/decisions/` with a Decision Outcome section (`ADR-001:38`, `ADR-002:49`) |

## Risks

| ID  | Risk | Evidence | Impact |
|-----|------|----------|--------|
| R-1 | Default JDK on PATH is 27 (mise), not 21; the toolchain requests 21, so Gradle must auto-detect a JDK 21 | `java -version` = 27.0.1.1; verify ran the gate with `JAVA_HOME=$HOME/.sdkman/candidates/java/21.0.13.1+2-tem`; a JDK 27 launcher build also passed | low |
| R-2 | (resolved) Name deviation from the spec: `rootProject.name` and `spring.application.name` are now `sky-project`; only `group = "com.pereira-a"` remains, kept intentionally | `settings.gradle.kts:1`, `application.yml:3`, `build.gradle.kts:11`; verify "Plan adherence → Do not change items" | resolved |
| R-3 | (resolved) Branch was `feat/T01-bootstrap-project`; now `feature/T01` as AC-13 requires | `git branch --show-current` = `feature/T01` | resolved |
| R-4 | Commit exists and the tree is clean, but no PR is opened yet, so the PR-description evidence (AC-10) and draft PR (AC-13) parts are still open | `git log` = `58f03c1`; `gh pr list` = empty | low |
| R-5 | Virtual-thread pinning caveat from ADR-001 (avoid `synchronized` around blocking calls) is easy to overlook later, though T01 has no business code | `docs/decisions/ADR-001 ...` (Consequences) | low |
| R-6 | The committed bootstrap predates the v3 spec update and still carries `@NullMarked` residue the current spec removed: 20 `package-info.java` files, the `nullMarkedPackages` rule + `resideInNullMarkedPackage()` helper, and the `org.jspecify:jspecify` dependency | 20 `package-info.java` under `src/` (all `@NullMarked`); `ArchitectureTest.java:18,90,114-125`; `build.gradle.kts:27`; `.agents/work/T01/spec.md` (no `@NullMarked`/package-info requirement) | medium |

## Open questions

| ID   | Question | Blocking | Who can answer |
|------|----------|----------|----------------|
| RQ-1 | (resolved) Who renames the branch `feat/T01-bootstrap-project` → `feature/T01`? | no | — branch is already `feature/T01` |
| RQ-2 | (resolved) The committed bootstrap (`58f03c1`) still contains the `@NullMarked` `package-info.java` files, the `nullMarkedPackages` ArchUnit rule and the `org.jspecify:jspecify` dependency, all of which spec v3 removed (except the still-required `onlyJSpecifyNullable` rule). Resolution: remove all three — the `@NullMarked` `package-info.java` files, the `nullMarkedPackages` rule + helper, and the `org.jspecify:jspecify` dependency — in the current iteration. | no | Developer (user) |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial research |
| 2 | Re-run after spec update (ingest v3 removed `package-info.java`/`@NullMarked` and the `nullMarkedPackages` ArchUnit rule). Reflects the now-implemented and committed bootstrap (`58f03c1` on `feature/T01`). Marked RQ-1, R-2, R-3 resolved; updated the AC map to the implemented state; added C-15, R-6 and the blocking RQ-2 for the `@NullMarked` residue. The `@NullMarked` removal itself is left as a question, not applied, because research is read-only. |
| 3 | Resolved RQ-2 (user decision): remove the `@NullMarked` `package-info.java` files, the `nullMarkedPackages` rule + helper, and the `org.jspecify:jspecify` dependency in the current iteration. Gate changed from block to pass. |
