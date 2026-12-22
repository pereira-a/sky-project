---
task_id: T05
phase: research
version: 1
based_on_ingest_version: 1
status: complete
gate: pass
blocking_questions: 0
contradicted_assumptions: 0
created_at: 2026-12-20T19:20:30Z
model: deepseek-v4-pro
---

# Research: T05 - Persistence layer

## Summary

The persistence layer lands in the empty `user.persistence` and `externalproject.persistence` packages, mapped against the already-merged migrations `V1__create_user_table.sql` and `V2__create_user_external_project_table.sql`. The binding constraints come from ADR-004 (entity/repository rules, `ddl-auto=validate`, `open-in-view=false`, the two new `ArchitectureTest` rules), ADR-005 (`IDENTITY` ids, no composite key) and ADR-008 (`@DataJpaTest` + Testcontainers). The named test dependency `spring-boot-starter-data-jpa-test` is a real Spring Boot 4 modular starter, and `@DataJpaTest` moved to a new package in Boot 4.

## Project guidance

| Source | Relevant points |
|--------|-----------------|
| `AGENTS.md` (Testing strategy) | Repository slice tests are `@DataJpaTest` against PostgreSQL in Testcontainers; fixture builders in `src/test/java/<base package>/fixtures/`; never H2; do not mock repositories in repository tests; AssertJ only |
| `AGENTS.md` (Code conventions) | Java 21 only; Lombok on JPA entities: `@Getter` on class, `@Setter` only on mutable fields, `@NoArgsConstructor(PROTECTED)` (`AGENTS.md:68`); hand-written `equals()`/`hashCode()` on identifier with constant `hashCode()` (`AGENTS.md:69`); hand-written `toString()` without associations (`AGENTS.md:70`); no field/setter injection |
| `docs/decisions/ADR-002 - Architecture and quality gates.md` | Feature packages `user`/`externalproject` + `common`; `api`→`service`→`persistence` one-way; `ArchitectureTest` enforces it |
| `docs/decisions/ADR-003 - Database.md` | PostgreSQL 18; unique index on `lower(email)` (and username); `ON DELETE CASCADE`; `COMMENT ON` style |
| `docs/decisions/ADR-004 - Persistence and migrations.md` | A1 JPA+Hibernate, B1 Flyway, C1 service result records; full entity/repository/migration rule set; `ddl-auto=validate`, `open-in-view=false`; the two new `ArchitectureTest` rules |
| `docs/decisions/ADR-005 - Identifiers.md` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id`; composite key gone; ids never in the API |
| `docs/decisions/ADR-008 - Testing strategy.md` | Repository slice = `@DataJpaTest` + Testcontainers PostgreSQL; one `@TestConfiguration` with `@ServiceConnection` |

## Acceptance criteria map

| AC | Components and files | Behavior today | Notes |
|----|----------------------|----------------|-------|
| AC-1 | `build.gradle.kts:25-41` (deps) | Build has no `spring-boot-starter-data-jpa` and no entities/repositories. Existing tests (migration, context, ArchUnit) pass; the JPA dependency is absent | Adding the JPA starter and tests is the change |
| AC-2 | `src/test/java/com/pereira_a/sky/ArchitectureTest.java:14-103` | 11 ArchUnit rules exist (`featureLayers`, feature boundary rules, no-cycles, `noJavaxDependencies`, `onlyJSpecifyNullable`, no field injection, no std streams, no JUL). The two new rules (`@Entity` in `..persistence..`, no `jakarta.persistence` in `..api..`) do not exist | Existing empty-layer rules carry `allowEmptyShould(true)` and a "Remove ... (T01)" comment |
| AC-3 | `src/main/resources/application.yml:1-9`, `compose.yaml`, `SkyApplication.java` | No JPA dependency, no `ddl-auto`, no Hibernate. Flyway already runs at startup via auto-config; datasource comes from `spring-boot-docker-compose` (dev) / Testcontainers (tests). Schema validation does not run today | `ddl-auto=validate` runs after Flyway once JPA is added |
| AC-4 | `V1__create_user_table.sql:11-12`, `V2__create_user_external_project_table.sql:7-10`, no repositories yet | Constraints/indexes exist and are asserted by `DatabaseMigrationIntegrationTest.java:29-73`. No repositories, no repository tests | New `UserRepositoryIntegrationTest`, `ExternalProjectRepositoryIntegrationTest` |
| AC-5 | no entities yet (`user/persistence/.gitkeep`, `externalproject/persistence/.gitkeep`) | No entities. `equals()`/`hashCode()`/`toString()` behavior is specified in `AGENTS.md:69-70` and ADR-004 rules 7-8 | New `UserEntityTest`, `ExternalProjectEntityTest` |
| AC-6 | `.github/pull_request_template.md`, `AGENTS.md` (Git/Pull requests) | Branch is `main`; PR template exists with a "Notes for reviewers" section for new dependencies | Process criterion, not code |

## Relevant code

| Path | Role | Why it matters |
|------|------|----------------|
| `src/main/resources/db/migration/V1__create_user_table.sql` | `tb_user` schema | Source of truth for `UserEntity` mapping; `version bigint not null default 0` at `:7`, `generated always as identity` at `:2`, unique indexes `uk_tb_user_email`/`uk_tb_user_username` at `:11-12` |
| `src/main/resources/db/migration/V2__create_user_external_project_table.sql` | `tb_user_external_project` schema | Source of truth for `ExternalProjectEntity`; no `version` column; `fk_..._on delete cascade` at `:7-8`, `uk_tb_user_external_project_user_id_external_id` at `:9-10` |
| `build.gradle.kts:25-41` | dependencies | JPA starter and `spring-boot-starter-data-jpa-test` are added here; Boot 4 modular `-test` starter pattern already present via `spring-boot-starter-webmvc-test` at `:38` |
| `src/main/resources/application.yml:1-9` | config | `spring.jpa.hibernate.ddl-auto` and `spring.jpa.open-in-view` are absent; no explicit `spring.datasource` (compose/Testcontainers supply it) |
| `src/test/java/com/pereira_a/sky/ArchitectureTest.java:14-103` | ArchUnit rules | Home of the two new rules; existing rule style to follow |
| `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java:9-16` | shared `postgres:18` container | Imported by repository slices via `@Import(TestcontainersConfiguration.class)` |
| `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java:15-16,29-73` | migration assertions | Already proves the constraint/index/cascade/comment facts AC-4 relies on |
| `src/main/java/com/pereira_a/sky/user/persistence/.gitkeep`, `externalproject/persistence/.gitkeep` | empty feature packages | Target packages for the two entities/repositories |

## Patterns to follow

| Pattern | Example | Applies to |
|---------|---------|------------|
| Testcontainers import into a DB test | `@SpringBootTest @Import(TestcontainersConfiguration.class)` — `DatabaseMigrationIntegrationTest.java:15-16` | the two `@DataJpaTest` repository tests |
| Boot 4 modular `-test` starter | `testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")` — `build.gradle.kts:38` | adding `spring-boot-starter-data-jpa-test` |
| ArchUnit rule written as `noClasses().that()...should().dependOnClassesThat()...` | `ArchitectureTest.java:36-44` | the two new rules |
| Entity field/column mapping and hand-written equals/hashCode/toString | ADR-004 "Entity rules" 1-11 | both entities |

## Tests

- **Framework:** JUnit Jupiter (via `spring-boot-starter-test`), AssertJ, Mockito, Testcontainers (`testcontainers-postgresql`), ArchUnit (`archunit-junit6:1.5.1`); Testcontainers PostgreSQL 18 image from `TestcontainersConfiguration.java:15`.
- **Location:** `src/test/java/com/pereira_a/sky/` — repository tests in `user/persistence/` and `externalproject/persistence/`; entity tests alongside them; fixtures in `src/test/java/com/pereira_a/sky/fixtures/` (does not exist yet).
- **Run:** `./gradlew test` (full); `./gradlew test --tests "*UserRepositoryIntegrationTest"`; `./gradlew test --tests "*ExternalProjectRepositoryIntegrationTest"`; `./gradlew test --tests "*UserEntityTest"`; `./gradlew test --tests "*ExternalProjectEntityTest"`. Requires Docker.
- **Not covered today:** `user.persistence` and `externalproject.persistence` have no classes (only `.gitkeep`); there is no `fixtures` package and no repository/entity tests.

## Constraints

| ID | Constraint | Source | Applies to |
|----|------------|--------|------------|
| C-1 | Java 21 only; Kotlin only in Gradle scripts | `AGENTS.md` (Code conventions), `build.gradle.kts:16-18` | all new code |
| C-2 | Feature packages with `api`/`service`/`persistence`; `persistence` never imports `api`; one-way layering | `ArchitectureTest.java:18-44`, `AGENTS.md:92` | entity/repository placement |
| C-3 | Classes annotated `@Entity` reside in `..persistence..`; no class in `..api..` depends on `jakarta.persistence..` | `ADR-004 - Persistence and migrations.md` (Confirmation) | both entities + new ArchUnit rules |
| C-4 | Field annotations `@Table(name=...)` / `@Column(name=..., nullable=..., length=...)` restate the migration exactly | `ADR-004` entity rule 2; `V1:2-7`, `V2:2-5` | entity mapping |
| C-5 | `@Getter` on class, `@Setter` only on mutable fields, `@NoArgsConstructor(PROTECTED)`; no setter on ids | `AGENTS.md:68`, `ADR-004` entity rules 3-4 | both entities |
| C-6 | No JPA associations; `ExternalProjectEntity` holds `userId` as a plain column; no collection fields | `ADR-004` entity rule 5 | `ExternalProjectEntity` |
| C-7 | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id`; no composite key class | `ADR-005 - Identifiers.md` (Concretely) | both entities |
| C-8 | `@Version Long version` on `UserEntity` only; `ExternalProjectEntity` has no version column | `V1:7`, `V2` (no `version`), `ADR-004` entity rule 9 | entities |
| C-9 | Hand-written `equals()`/`hashCode()` on the identifier with a constant `hashCode()`; `toString()` excludes the password hash and associations | `AGENTS.md:69-70`, `ADR-004` entity rules 7-8 | both entities |
| C-10 | Repositories extend `JpaRepository` in the same `persistence` package; email/username lookups use JPQL `lower(...)` on both sides, no `IgnoreCase` | `ADR-004` repository rules 1-2 | `UserRepository` |
| C-11 | `spring.jpa.hibernate.ddl-auto=validate` and `spring.jpa.open-in-view=false` | `ADR-004` (Concretely) | `application.yml` |
| C-12 | Migrations on `main` are never edited; V1/V2 are immutable | `AGENTS.md` (Off-limits paths), `ADR-004` migration process 2 | schema (no migration changes) |
| C-13 | Repository tests run `@DataJpaTest` against PostgreSQL 18 in Testcontainers; no H2; do not mock repositories | `AGENTS.md` (Testing strategy), `ADR-008`, `TestcontainersConfiguration.java:15` | repository tests |
| C-14 | Fixture builders live in `src/test/java/<base package>/fixtures/` | `AGENTS.md` (Testing strategy), `ADR-008` | `UserFixtures`, `ExternalProjectFixtures` |
| C-15 | AssertJ only; JUnit `assertEquals` and `org.junit.jupiter.api.Assertions` forbidden | `AGENTS.md` (Testing strategy), `TestCodeArchitectureTest.java:13-15` | all new tests |
| C-16 | `@DataJpaTest` comes from `spring-boot-starter-data-jpa-test` (Boot 4 modular starter), imported from `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest` | Spring Boot 4 migration (reprofix.com) + `build.gradle.kts:38` pattern | repository test dependency + imports |

## Assumptions check

| Ingest ID | Status | Evidence |
|-----------|--------|----------|
| A-1 | confirmed | `docs/decisions/ADR-00{2,3,4,5,8}` files carry no YAML status field; they are committed on `main` (`git log`: `c287f70 chore(adr): testing strategy`, earlier ADR commits). `AGENTS.md` treats only Accepted ADRs as binding; the repo does not record the status itself |
| A-2 | confirmed | `git log` shows `392fb61 Merge pull request #2 from pereira-a/feature/T04` (T04 merged) and ADR-004/ADR-008 commits on `main`, so the `blockedBy` preconditions hold |

## Risks

| ID | Risk | Evidence | Impact |
|----|------|----------|--------|
| R-1 | `@DataJpaTest` moved package in Boot 4 (`org.springframework.boot.data.jpa.test.autoconfigure`); the Boot 3 import `org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest` does not compile | reprofix.com Spring Boot 4 split; `build.gradle.kts:38` shows the project already uses Boot 4 modular test starters | low |
| R-2 | Both id columns are `generated always as identity` (`V1:2`, `V2:2`), so any fixture/test that sets the id explicitly fails; `GenerationType.IDENTITY` omits the id on insert, which is compatible | `V1:2`, `V2:2`, `ADR-005` | low |
| R-3 | The optimistic-locking test (stale update) needs two separate persistence contexts/transactions; `@DataJpaTest` is `@Transactional` and rolls back by default, so the test must escape that transaction | `ADR-008` (repository slice), AC-4 | medium |
| R-4 | `uk_tb_user_email`/`uk_tb_user_username` are unique *indexes* (`V1:11-12`), not table constraints, so they are absent from `pg_constraint` and `DatabaseMigrationIntegrationTest.java:32-43`; the `DataIntegrityViolationException` message must be matched on the index name | `V1:11-12`, `DatabaseMigrationIntegrationTest.java:29-73` | low |
| R-5 | The existing empty-layer ArchUnit rules carry `allowEmptyShould(true)` and a comment naming "T01"; once entities make the `persistence` layers non-empty, whether to drop `allowEmptyShould(true)` from the new rules affects whether they assert anything | `ArchitectureTest.java:34,44,54,64,71,81,97` | low |

## Open questions

| ID | Question | Blocking | Who can answer |
|----|----------|----------|----------------|
| RQ-1 | Whether `spring-boot-starter-test` remains declared alongside `spring-boot-starter-data-jpa-test` (the latter transitively includes it) is a build-config detail and does not change any AC, API, schema or migration | no | implementer (pear-plan) |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial research |
