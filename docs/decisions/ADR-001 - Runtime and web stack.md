## Context and Problem Statement

The exercise asks for a Spring backend generated from start.spring.io, on Java 17 minimum and 21 maximum, using either Spring Web or Spring Reactive Web. The service is a RESTful JSON API over users and their external projects, protected by basic auth. Every operation is a short request and response: no streaming, no long-lived connections, no fan-out to other services.

Which Java version, Spring Boot line and web stack should the service use?

## Decision Drivers

Constraint from the brief:

- **C-1** Java 17 to 21, Spring Web or Spring Reactive Web.

Functional requirements:

- **FR-1** Create, retrieve and delete a user; update a user (optional).
- **FR-2** Add external projects to a user and retrieve them.
- **FR-3** Basic auth on the API.
- **FR-4** RESTful API with proper HTTP methods, error handling and JSON responses.

Non-functional requirements:

- **NFR-1 Maintainability:** code follows SOLID and MVC-style separation, which the brief names explicitly.
- **NFR-2 Testability:** unit tests prove the controller and service logic.
- **NFR-3 Error handling:** custom exceptions and consistent error responses, using ordinary Java exception handling.
- **NFR-4 Data store neutrality:** the data store is not decided yet, so the web stack must not narrow that choice.
- **NFR-5 Observability:** logs and metrics give a real-time view of the running service.
- **NFR-6 Supportability:** the framework and JDK receive security patches for the life of the project.
- **NFR-7 Performance:** the expected load is low and request-bound. There is no stated requirement for high concurrency or non-blocking I/O.

## Considered Options

1. Spring MVC on Java 21, Spring Boot 4.2
2. Spring WebFlux on Java 21, Spring Boot 4.2
3. Spring MVC on Java 21, Spring Boot 3.5

Java 17 was not kept as a separate option. Both satisfy C-1, and 21 is the newer LTS with language features that help NFR-1 (records with record patterns, pattern matching for `switch`, sequenced collections).

## Decision Outcome

Chosen option: "Spring MVC on Java 21, Spring Boot 4.2", because it meets every functional requirement with the simplest programming model, scores best on maintainability, testability, error handling and observability (NFR-1, 2, 3, 5), keeps the data store decision open (NFR-4), and is the only option on a supported Boot line (NFR-6). WebFlux's main strength, scaling under many concurrent slow connections, answers a requirement this project does not have (NFR-7).

Concretely:

- `java.toolchain` / `maven.compiler.release` set to 21.
- `spring-boot-starter-webmvc` (Boot 4 modular starter), no `spring-boot-starter-webflux` on the classpath.
- `spring.threads.virtual.enabled=true`. This is a side setting, not a reason for the choice: on a blocking stack it costs one property, and it can be turned off without touching any code.

### Consequences

- Good, because controllers, services and exception handlers stay ordinary imperative Java, so layering and SOLID are easy to see and keep (NFR-1).
- Good, because controller and service logic can be tested with plain JUnit and MockMvc, without reactive test tooling (NFR-2).
- Good, because errors propagate as normal exceptions to a central `@RestControllerAdvice` (NFR-3, FR-4).
- Good, because any data store with a blocking or reactive Java driver can be used later (NFR-4).
- Good, because thread-per-request keeps logging context (MDC) and metrics tags working with no context-propagation setup (NFR-5).
- Good, because Boot 4.2 is the current line, with OSS support into late 2027 (NFR-6).
- Neutral, because virtual threads do not change throughput much at the expected load (NFR-7).
- Bad, because on Java 21 a virtual thread that blocks inside a `synchronized` block stays stuck to its carrier thread (fixed only in JDK 24, JEP 491, outside C-1). Our own code uses `ReentrantLock` instead of `synchronized` around blocking calls. If this causes trouble, turn the property off.
- Bad, because Boot 4 is a major release with breaking changes (Jackson 3 package names, modular auto-configuration, Hibernate 7, RestTemplate deprecated in 4.2). There are fewer examples than for Boot 3, and every third-party library added later must be checked for Boot 4 support.

### Confirmation

- The resolved Spring Boot version is 4.2.x and the compiler release is 21 (`./gradlew dependencies` or `mvn dependency:tree`, plus the toolchain config).
- A build check fails if `org.springframework.web.reactive` is used in main code.
## Pros and Cons of the Options

| Driver | MVC, Boot 4.2 | WebFlux, Boot 4.2 | MVC, Boot 3.5 |
| --- | --- | --- | --- |
| C-1 Brief constraint | Meets | Meets | Meets |
| FR-1 to FR-4 Functional scope | Meets | Meets | Meets |
| NFR-1 Maintainability | Good | Weaker | Good |
| NFR-2 Testability | Good | Weaker | Good |
| NFR-3 Error handling | Good | Weaker | Good |
| NFR-4 Data store neutrality | Good | Weaker | Good |
| NFR-5 Observability | Good | Needs extra setup | Good |
| NFR-6 Supportability | Good | Good | Fails |
| NFR-7 Performance | Enough | More than needed | Enough |

### Spring MVC on Java 21, Spring Boot 4.2

- Good, because it covers FR-1 to FR-4 with the standard servlet stack and Spring Security's servlet filter chain.
- Good, because imperative code, plain exception handling and MockMvc tests support NFR-1, NFR-2 and NFR-3 directly.
- Good, because it works with any data store driver (NFR-4).
- Good, because MDC-based logging and Micrometer metrics work without extra context propagation (NFR-5).
- Good, because Boot 4.2 is the current supported line (NFR-6).
- Bad, because Boot 4 is newer, with fewer examples and some libraries still catching up.

### Spring WebFlux on Java 21, Spring Boot 4.2

- Good, because it meets C-1 and covers FR-1 to FR-4.
- Good, because it is non-blocking end to end and scales well under many concurrent slow connections, which matters only above the load NFR-7 describes.
- Bad, because reactive pipelines spread logic across operator chains, which makes layering and readability harder to keep for a CRUD service (NFR-1).
- Bad, because tests need reactive tooling (`StepVerifier`, `WebTestClient`) for logic that has no asynchronous behaviour (NFR-2).
- Bad, because errors travel as signals (`onErrorResume`, `onErrorMap`) instead of exceptions, so `try`/`catch` and custom exception flows the brief asks for do not apply inside the pipeline (NFR-3).
- Bad, because it only pays off with a reactive driver for the data store. With a blocking driver, calls must be moved to a separate scheduler, which removes the benefit and narrows NFR-4 in practice.
- Bad, because MDC and tracing context need Reactor context propagation to survive thread hops (NFR-5).

### Spring MVC on Java 21, Spring Boot 3.5

- Good, because it has the same programming model as option 1, so it scores the same on NFR-1 to NFR-5.
- Good, because it has the most examples and the widest library support.
- Bad, because Boot 3.5 OSS support ended on 30 June 2026. Starting a project on it in December 2026 fails NFR-6.
- Bad, because it would need a Boot 4 migration as soon as the project lived past the exercise.

## More Information

- This ADR does not try to cover the brief's concurrency topic. That belongs in the domain logic, where real races can happen.
- Sources:
  - [Sky - Java Developer Exercise (PDF)](../Sky%20-%20Java%20Developer%20Exercise.pdf)
  - [Spring Boot 4.2 system requirements](https://docs.spring.io/spring-boot/4.2/system-requirements.html)
  - [Spring Boot 4.0 migration guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)
  - [Spring Boot 3.5.16, final OSS release](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/)
  - [JEP 491: Synchronize Virtual Threads without Pinning](https://openjdk.org/jeps/491)
  - [MADR](https://adr.github.io/madr/)
