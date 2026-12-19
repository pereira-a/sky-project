## Context and Problem Statement

The service manages users and the external projects that belong to each user, behind basic auth. Several people work on the same codebase. ADR-001 fixed the runtime: Spring MVC on Java 21 with Spring Boot 4.2. The project builds with Gradle (Kotlin DSL).

The brief evaluates OOP, SOLID, architectural principles such as MVC, exception handling for robustness, and code that is maintainable and extensible. Those properties only hold over time if the structure is clear and violations are caught automatically, not left to memory or review.

This ADR makes two linked decisions:

- **A.** How is the code organised into packages, and how is that structure enforced?
- **B.** Which automatic checks keep formatting and code correctness consistent?

## Decision Drivers

Constraints:

- **C-1** Java 21, Spring Boot 4.2, Spring MVC (ADR-001).
- **C-2** Gradle build. Every check must run as part of the normal Gradle build, so it gives the same result on a laptop and in CI.

Functional requirements:

- **FR-1** Create, retrieve, update (optional) and delete users.
- **FR-2** Add and retrieve external projects that belong to a user.
- **FR-3** Basic auth across the API.

Non-functional requirements:

- **NFR-1 Maintainability and extensibility:** SOLID and MVC-style layering, so a change to one feature stays inside that feature.
- **NFR-2 Robustness:** defects such as null dereferences are caught before runtime (from the brief's "robustness and fault tolerance").
- **NFR-3 Testability:** layers can be tested in isolation (from the brief).
- **NFR-4 Consistency across contributors:** the same rules apply to every change, whoever writes it, and a violation fails the build instead of depending on review.
- **NFR-5 Fast feedback:** violations surface at compile or test time, with a clear message that names the rule.
- **NFR-6 Low maintenance cost:** the checks have few false positives and need little configuration.

## Considered Options

Decision A, package structure and enforcement:

1. **A1** Package by feature, layers inside each feature, enforced by ArchUnit tests
2. **A2** Package by feature, enforced by Spring Modulith module verification
3. **A3** Package by layer (`controller`, `service`, `repository` at the top), enforced by ArchUnit layered rules
4. **A4** Package by feature, rules documented only

Decision B, code quality gates:

1. **B1** Spotless (palantir-java-format) for formatting, Error Prone and NullAway with JSpecify annotations for correctness, all failing the build
2. **B2** Checkstyle for style, SpotBugs for correctness
3. **B3** Shared IDE formatter settings and code review only

## Decision Outcome

Chosen options: "A1" and "B1".

A1 because feature packages map one to one onto the functional requirements (FR-1, FR-2), keep each change local (NFR-1), and ArchUnit can express both the feature boundaries and the layering inside each feature as plain tests (NFR-4, NFR-5). Spring Modulith checks module boundaries well but does not check layering inside a module, and its default rules treat sub-packages as internal, which conflicts with features calling each other's services.

B1 because it catches the largest class of defects at compile time (NFR-2, NFR-5), the formatter removes style discussions instead of reporting them (NFR-4), and JSpecify is the null-safety standard Spring Framework 7 and Spring Boot 4 already use, so our code and the framework speak the same nullness contract (C-1).

Concretely:

- Base package with one package per feature, `user` and `externalproject`, plus `common` for cross-cutting code (error handling, security, configuration).
- Inside a feature: `api` (controllers, DTOs), `service`, `persistence` (data access). Dependencies go one way, `api` to `service` to `persistence`.
- `service` and `persistence` never import from `api`. A feature never uses another feature's `persistence` package; it calls that feature's `service`.
- One `ArchitectureTest` class holds these rules plus a no-cycles rule between features. It runs with the normal test task.
- Spotless with palantir-java-format, `removeUnusedImports()` and a trailing-newline rule. `spotlessCheck` runs in the build; `spotlessApply` fixes formatting locally.
- Error Prone and NullAway run inside `compileJava` and `compileTestJava`. Warnings are errors. Every suppression needs a comment that explains it.
- Every package has a `package-info.java` with `@NullMarked`. Nullable types use `org.jspecify.annotations.Nullable` only. NullAway runs with `OnlyNullMarked=true`.

### Consequences

- Good, because each feature package holds its controller, service and data access code together, so FR-1 and FR-2 changes stay in one place and a new feature is a new package (NFR-1).
- Good, because layering and feature boundaries are executable rules. A violation fails the test run with a message naming the rule and the offending class (NFR-4, NFR-5).
- Good, because one-way layering keeps services free of web types, so they can be unit tested without the web layer (NFR-3).
- Good, because NullAway turns most null dereferences into compile errors, and Spring's own APIs carry JSpecify annotations, so misuse of a nullable framework return value is caught too (NFR-2).
- Good, because the formatter rewrites code instead of reporting violations, so formatting never needs discussion in review (NFR-4, NFR-6).
- Neutral, because `common` holds cross-cutting code that every feature may use. ArchUnit keeps it from depending on features, but its size needs watching.
- Bad, because the gates add compile time. Error Prone and NullAway run as compiler plugins on every compilation (NFR-5).
- Bad, because on JDK 21 Error Prone needs the javac flag `-XDaddTypeAnnotationsToSymbol=true` (JDK 21.0.8 or newer) for type annotations to be seen across compilation boundaries, and NullAway's full JSpecify mode (generics) needs JDK 22 or later. On Java 21 we use NullAway's standard mode (NFR-2, NFR-6).
- Bad, because framework-driven initialisation can confuse NullAway, so some suppressions (for example `NullAway.Init`) will be needed. Each one is a small cost in review (NFR-6).

### Confirmation

- `./gradlew spotlessCheck` passes on `main`.
- `./gradlew compileJava compileTestJava` fails on any Error Prone or NullAway finding.
- `./gradlew test` runs `ArchitectureTest`. A deliberate violation (for example a controller importing a repository) is tried once when the rules are added, to prove the test fails.
- A rule in `ArchitectureTest` checks that every package has a `package-info.java` annotated with `@NullMarked`.
- Code review checks that no suppression is missing its explaining comment.

## Pros and Cons of the Options

### Decision A

| Driver | A1 Feature + ArchUnit | A2 Feature + Modulith | A3 Layer + ArchUnit | A4 Feature, docs only |
| --- | --- | --- | --- | --- |
| C-1, C-2 Runtime and build | Meets | Meets | Meets | Meets |
| FR-1 to FR-3 Feature mapping | Good | Good | Weaker | Good |
| NFR-1 Maintainability | Good | Good | Weaker | Good until it drifts |
| NFR-3 Testability | Good | Good | Good | Not enforced |
| NFR-4 Consistency | Good | Partial (no layering) | Good | Fails |
| NFR-5 Fast feedback | Good | Good | Good | Fails |
| NFR-6 Maintenance cost | Good | Needs named interfaces | Good | Good |

#### A1 Package by feature, layers inside, ArchUnit

- Good, because packages follow the domain (users, external projects), which matches FR-1 and FR-2 directly (NFR-1).
- Good, because ArchUnit expresses both layering and feature boundaries in plain Java tests that run with the rest of the suite (NFR-4, NFR-5).
- Good, because ArchUnit analyses bytecode and needs no runtime or framework support (C-1).
- Bad, because the rules are hand-written, so they only cover what someone thought to write down (NFR-4).
- Bad, because layers inside a feature must be `public` to be used across sub-packages, so the compiler alone cannot hide internals. ArchUnit has to do it (NFR-1).

#### A2 Package by feature, Spring Modulith

- Good, because module boundaries, cycle detection and module documentation come with almost no rule code (NFR-6).
- Good, because it is a Spring project built for Spring Boot applications (C-1).
- Bad, because it verifies dependencies between modules, not the layering inside one module. The `api` to `service` to `persistence` rule would still need ArchUnit (NFR-1, NFR-4).
- Bad, because by default only types in a module's root package are its API, and sub-packages are internal. With `api`, `service` and `persistence` sub-packages, one feature calling another feature's service is a violation unless named interfaces are declared (NFR-6).
- Bad, because it adds a dependency and concepts (application modules, named interfaces) that a two-feature service does not need (NFR-6).

#### A3 Package by layer, ArchUnit

- Good, because it is the most familiar Spring layout and layered rules are simple to write (NFR-4).
- Bad, because one feature is spread across three top-level packages, so a change to FR-1 touches all of them (NFR-1).
- Bad, because nothing in the structure separates users from external projects, so cross-feature coupling is invisible (NFR-1).

#### A4 Package by feature, documented rules only

- Good, because it costs nothing to set up (NFR-6).
- Bad, because violations are found only in review, if at all, so the structure drifts over time (NFR-4, NFR-5).

### Decision B

| Driver | B1 Spotless + Error Prone + NullAway | B2 Checkstyle + SpotBugs | B3 IDE settings + review |
| --- | --- | --- | --- |
| C-1, C-2 Runtime and build | Meets (with JDK 21 flag) | Meets | Fails C-2 |
| NFR-2 Robustness | Good | Good | Weak |
| NFR-4 Consistency | Good | Good | Weak |
| NFR-5 Fast feedback | Compile time | After compile | Review time |
| NFR-6 Maintenance cost | Good, some suppressions | Rule sets to maintain | Good |

#### B1 Spotless, Error Prone, NullAway

- Good, because Spotless rewrites code to one format, so there are no style violations to argue about (NFR-4, NFR-6).
- Good, because palantir-java-format is a 120-column, lambda-friendly formatter, which suits Spring code with builders and streams (NFR-1).
- Good, because Error Prone reports bug patterns at compile time, before tests run (NFR-2, NFR-5).
- Good, because NullAway with JSpecify uses the same annotations Spring Framework 7 and Spring Boot 4 publish, so nullness is checked across our code and the framework's APIs (NFR-2, C-1).
- Bad, because Error Prone on JDK 21 needs an extra javac flag, and NullAway's JSpecify mode is not available until JDK 22 (C-1).
- Bad, because compilation is slower with the two compiler plugins (NFR-5).

#### B2 Checkstyle and SpotBugs

- Good, because both are mature, widely known and configurable (NFR-4).
- Good, because SpotBugs finds some bug patterns Error Prone does not, since it analyses bytecode (NFR-2).
- Bad, because Checkstyle reports formatting problems instead of fixing them, so developers fix them by hand (NFR-6).
- Bad, because SpotBugs runs after compilation, so feedback comes later than with compiler plugins (NFR-5).
- Bad, because rule sets need tuning to avoid noise, which is ongoing work (NFR-6).

#### B3 IDE settings and code review

- Good, because there is nothing to add to the build (NFR-6).
- Bad, because IDE settings differ between editors and are not checked, and nothing runs in the build, which fails C-2 (NFR-4).
- Bad, because null and bug-pattern defects are found only by readers or at runtime (NFR-2, NFR-5).

## More Information

- Sources (checked 2026-12-19):
  - [Sky - Java Developer Exercise (PDF)](../Sky%20-%20Java%20Developer%20Exercise.pdf)
  - [ArchUnit](https://archunit.org/)
  - [Spring Modulith: verifying application module structure](https://docs.spring.io/spring-modulith/reference/verification.html)
  - [Spring Modulith: fundamentals](https://docs.spring.io/spring-modulith/reference/2.2-SNAPSHOT/fundamentals.html)
  - [Spotless Gradle plugin](https://plugins.gradle.org/plugin/com.diffplug.spotless)
  - [palantir-java-format Gradle plugin](https://plugins.gradle.org/plugin/com.palantir.java-format/2.77.0)
  - [Error Prone installation](https://errorprone.info/docs/installation)
  - [Error Prone issue #5426, JDK 21 type annotation flag](https://github.com/google/error-prone/issues/5426)
  - [Spring Framework 7.1 null-safety](https://docs.spring.io/spring-framework/reference/7.1/core/null-safety.html)
  - [Null-safe applications with Spring Boot 4](https://spring.io/blog/2025/11/12/null-safe-applications-with-spring-boot-4/)
  - [MADR](https://adr.github.io/madr/)
