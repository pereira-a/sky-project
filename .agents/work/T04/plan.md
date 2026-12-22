---
task_id: T04
phase: plan
version: 1
based_on_ingest_version: 3
based_on_research_version: 1
status: complete
review: approved
phases: 4
steps: 19
decisions_for_review: 3
created_at: 2026-12-20T15:48:05Z
model: claude-opus-5-5
---

# Plan: T04 - DB schema and migrations

## Summary

This change adds the first two Flyway migrations for `tb_user` and `tb_user_external_project` on PostgreSQL 18.
It adds the build dependencies, the Flyway configuration and a Testcontainers setup for the tests.
It adds a `compose.yaml` file, so that `./gradlew bootRun` starts a PostgreSQL 18 container.
No file under `src/main/java` changes.

## Approach

The build gets only the dependencies that the migrations need: the Flyway starter, the Flyway PostgreSQL module and the PostgreSQL JDBC driver.
The JPA starter stays out of this task, because T05 adds the entities (see DR-1).

The tests get a PostgreSQL 18 container through a `@ServiceConnection` bean in a new `TestcontainersConfiguration` class.
`SkyApplicationIntegrationTest` imports this class in the same change, so the full-context test does not fail (research R-1).

A new `DatabaseMigrationIntegrationTest` reads the PostgreSQL catalog after Flyway runs.
It proves that both migrations apply, and that the constraint names, the case-insensitive indexes, the cascade and the comments agree with the task (see DR-2).

For `bootRun`, the build adds `spring-boot-docker-compose` as `developmentOnly`.
Spring Boot then starts the `postgres:18` service from `compose.yaml` and connects to it automatically (see DR-3).
Spring Boot skips Docker Compose support in tests, so the tests use only Testcontainers.

The migrations use the exact SQL in the section "Exact file content".
The comments use the wording of the brief's ERM.

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12 (Flyway part only, see DR-1).

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| Add the full ADR-004 stack now, with `spring-boot-starter-data-jpa` and the JPA properties | T04 adds no entities, and T05 owns the persistence layer. Hibernate validation has nothing to validate without entities. |
| Start PostgreSQL for `bootRun` with `bootTestRun` and the Testcontainers configuration | AC-3 names `bootRun`. Version 3 of the ingest removed `bootTestRun` on purpose. |
| Start PostgreSQL by hand and set `spring.datasource.*` in `application.yml` | AC-3 requires that `./gradlew bootRun` alone starts the application on a clean clone. A manual container step breaks this. |
| Test the migrations with `@JdbcTest` instead of `@SpringBootTest` | `AGENTS.md` names `@DataJpaTest` and `@SpringBootTest` for integration tests. `@SpringBootTest` also runs Flyway through the same auto-configuration as `bootRun`. |
| Use the deprecated `org.testcontainers.containers.PostgreSQLContainer` | Testcontainers 2.0.5 (Spring Boot 4.2.1 BOM) provides `org.testcontainers.postgresql.PostgreSQLContainer`. The old class is for backward compatibility only. |

## Decisions for review

| ID   | Decision | Proposal | Reason |
|------|----------|----------|--------|
| DR-1 | Research RQ-1: add `spring-boot-starter-data-jpa` and the JPA properties (`ddl-auto=validate`, `open-in-view=false`) now, or in T05? | Add them in T05. T04 adds only `spring-boot-starter-flyway`, `flyway-database-postgresql` and `postgresql`. | The task excludes entities and repositories. T05 owns the persistence layer. The ADR-004 dependency list stays complete after T05. |
| DR-2 | Add `DatabaseMigrationIntegrationTest`, which checks the schema through the PostgreSQL catalog? AC-4 says "checked in review", so the task does not require a test. | Add the test. | The test gives executable evidence for AC-3 and AC-4. It also catches a schema error before V1 and V2 reach `main` and become immutable (research R-4). |
| DR-3 | Research RQ-2: how does `bootRun` get PostgreSQL 18? | Use Spring Boot Docker Compose support with a root `compose.yaml` that has only a `postgres:18` service. The file has local-only credentials `sky`/`sky`/`sky`. | ADR-003 names this support. T15 later adds the application service to the same file. The credentials are for a disposable local container, but `AGENTS.md` forbids committed credentials, so a human must accept them. |

## Test plan

| ID  | Test | Location | Type | Proves |
|-----|------|----------|------|--------|
| T-1 | `contextStarts` (existing, now with a PostgreSQL 18 container) | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` | integration | AC-1 |
| T-2 | `appliesBothMigrations` | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | integration | AC-3, AC-4 |
| T-3 | `createsNamedPrimaryForeignAndUniqueConstraints` | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-4 | `createsCaseInsensitiveUniqueIndexesOnEmailAndUsername` | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-5 | `deletesExternalProjectsWithTheirUser` | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-6 | `commentsEveryTableAndColumn` | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-7 | All `ArchitectureTest` rules (existing, unchanged) | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | architecture | AC-2 |
| T-8 | Manual check: `./gradlew bootRun` log | none | manual | AC-3 |
| T-9 | Manual check: `git diff --name-only main -- src/main/java` is empty | none | manual | AC-5 |

## Phases and steps

### P-1: Add the dependencies and the test database

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Create the branch `feature/T04` from `main`. | none | AC-6 |
| S-2 | Add `implementation("org.springframework.boot:spring-boot-starter-flyway")` to the `dependencies` block. | `build.gradle.kts` | AC-1, AC-3, DR-1 |
| S-3 | Add `implementation("org.flywaydb:flyway-database-postgresql")` to the `dependencies` block. | `build.gradle.kts` | AC-1, AC-3, C-1 |
| S-4 | Add `runtimeOnly("org.postgresql:postgresql")` to the `dependencies` block. | `build.gradle.kts` | AC-1, AC-3, C-1 |
| S-5 | Add `testImplementation` for `org.springframework.boot:spring-boot-testcontainers` and `org.testcontainers:testcontainers-postgresql`. | `build.gradle.kts` | T-1, C-11 |
| S-6 | Create `TestcontainersConfiguration` as given in "Exact file content". | `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java` (NEW) | T-1, C-1, C-11 |
| S-7 | Add `TestcontainersConfiguration.class` to the `@Import` annotation of `SkyApplicationIntegrationTest`. | `src/test/java/com/pereira_a/sky/SkyApplicationIntegrationTest.java` | T-1, AC-1 |

Do not add versions to the dependencies in S-2 to S-5. The Spring Boot BOM manages them.

**Verify:** Run `./gradlew test --tests "*SkyApplicationIntegrationTest"` with Docker running.
**Expected result:** Both tests pass. The log shows a `postgres:18` container start.

### P-2: Write the schema tests, then the migrations

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-8 | Create `DatabaseMigrationIntegrationTest` with the test `appliesBothMigrations`, as given in "Exact file content". | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | T-2, DR-2 |
| S-9 | Add the test `createsNamedPrimaryForeignAndUniqueConstraints` to `DatabaseMigrationIntegrationTest`. | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | T-3, C-4 |
| S-10 | Add the test `createsCaseInsensitiveUniqueIndexesOnEmailAndUsername` to `DatabaseMigrationIntegrationTest`. | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | T-4, C-9 |
| S-11 | Add the test `deletesExternalProjectsWithTheirUser` to `DatabaseMigrationIntegrationTest`. | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | T-5 |
| S-12 | Add the test `commentsEveryTableAndColumn` to `DatabaseMigrationIntegrationTest`. | `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (NEW) | T-6, C-6 |
| S-13 | Create `V1__create_user_table.sql` with the exact SQL in "Exact file content". | `src/main/resources/db/migration/V1__create_user_table.sql` (NEW) | AC-4, C-2, C-4, C-5, C-6, C-7, C-9 |
| S-14 | Create `V2__create_user_external_project_table.sql` with the exact SQL in "Exact file content". | `src/main/resources/db/migration/V2__create_user_external_project_table.sql` (NEW) | AC-4, C-2, C-4, C-5, C-6, C-7, C-8 |
| S-15 | Add `spring.flyway.clean-disabled: true` and `spring.flyway.validate-migration-naming: true` to `application.yml`. | `src/main/resources/application.yml` | C-12 |

**Verify:** Run `./gradlew test --tests "*IntegrationTest"` with Docker running.
**Expected result:** All tests in `SkyApplicationIntegrationTest` and `DatabaseMigrationIntegrationTest` pass.

### P-3: Start the application locally against PostgreSQL 18

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-16 | Add `developmentOnly("org.springframework.boot:spring-boot-docker-compose")` to the `dependencies` block. | `build.gradle.kts` | AC-3, DR-3 |
| S-17 | Create `compose.yaml` in the project root with the exact content in "Exact file content". | `compose.yaml` (NEW) | AC-3, C-1, DR-3 |

**Verify:** Run `./gradlew bootRun` with Docker running. When the application is ready, stop it with Ctrl+C.
**Expected result:** The log shows `Migrating schema "public" to version "1 - create user table"`. The log shows `Migrating schema "public" to version "2 - create user external project table"`. The log shows `Successfully applied 2 migrations`. The log shows `Started SkyApplication`.

### P-4: Run the gate and commit

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-18 | Run `./gradlew spotlessApply`. | all changed files | AC-1 |
| S-19 | Commit all changes with the message `feat(db): add user and external project schema migrations`. | all changed files | AC-6 |

**Verify:**
1. Run `./gradlew spotlessCheck compileJava compileTestJava test`.
2. Run `./gradlew build`.
3. Run `git diff --name-only main -- src/main/java`.

**Expected result:**
1. All commands exit 0. `ArchitectureTest` passes.
2. `./gradlew build` exits 0.
3. The `git diff` output is empty.

### Exact file content

#### `src/main/resources/db/migration/V1__create_user_table.sql` (S-13)

The comment text comes from the brief's ERM. The brief has no comment for `username`, `name` and `version`, so these comments use the same style.

```sql
create table tb_user (
    id            bigint       generated always as identity,
    email         varchar(200) not null,
    username      varchar(50)  not null,
    password_hash varchar(255) not null,
    name          varchar(120),
    version       bigint       not null default 0,
    constraint pk_tb_user primary key (id)
);

create unique index uk_tb_user_email on tb_user (lower(email));
create unique index uk_tb_user_username on tb_user (lower(username));

comment on table tb_user is 'All users';
comment on column tb_user.id is 'unique identifier of the user';
comment on column tb_user.email is 'email for user, unique regardless of case';
comment on column tb_user.username is 'username for user, unique regardless of case';
comment on column tb_user.password_hash is 'hashed password for user';
comment on column tb_user.name is 'name of the user';
comment on column tb_user.version is 'version for optimistic locking';
```

#### `src/main/resources/db/migration/V2__create_user_external_project_table.sql` (S-14)

```sql
create table tb_user_external_project (
    id          bigint       generated always as identity,
    user_id     bigint       not null,
    external_id varchar(200) not null,
    name        varchar(120) not null,
    constraint pk_tb_user_external_project primary key (id),
    constraint fk_tb_user_external_project_tb_user
        foreign key (user_id) references tb_user (id) on delete cascade,
    constraint uk_tb_user_external_project_user_id_external_id
        unique (user_id, external_id)
);

comment on table tb_user_external_project is 'External Project identifier for users';
comment on column tb_user_external_project.id is 'unique identifier of the external project link';
comment on column tb_user_external_project.user_id is 'unique identifier of the user';
comment on column tb_user_external_project.external_id is 'identifier of external project, supplied by the user';
comment on column tb_user_external_project.name is 'Name of external project';
```

Do not add an index on `user_id`. The task states that `uk_tb_user_external_project_user_id_external_id` starts with `user_id` and serves the list query.

#### `src/test/java/com/pereira_a/sky/TestcontainersConfiguration.java` (S-6)

```java
package com.pereira_a.sky;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:18"));
    }
}
```

#### `src/test/java/com/pereira_a/sky/DatabaseMigrationIntegrationTest.java` (S-8 to S-12)

The class has these properties:

- Annotations: `@SpringBootTest` and `@Import(TestcontainersConfiguration.class)`.
- Constructor injection of `Flyway` and `JdbcClient`, with `@Autowired` on each parameter. `SkyApplicationIntegrationTest` uses the same pattern.
- AssertJ for all assertions.

The tests:

| Test | Given | Then |
|------|-------|------|
| `appliesBothMigrations` (S-8) | `flyway.info().applied()` | The versions are exactly `"1"`, `"2"`, in this order. Each state is `MigrationState.SUCCESS`. |
| `createsNamedPrimaryForeignAndUniqueConstraints` (S-9) | `select conname from pg_constraint where conrelid in ('tb_user'::regclass, 'tb_user_external_project'::regclass) and contype in ('p', 'f', 'u')` | The names are exactly, in any order: `pk_tb_user`, `pk_tb_user_external_project`, `fk_tb_user_external_project_tb_user`, `uk_tb_user_external_project_user_id_external_id`. |
| `createsCaseInsensitiveUniqueIndexesOnEmailAndUsername` (S-10) | `select indexname, indexdef from pg_indexes where tablename = 'tb_user'` | The index names are exactly, in any order: `pk_tb_user`, `uk_tb_user_email`, `uk_tb_user_username`. The `indexdef` of `uk_tb_user_email` contains `UNIQUE` and `lower((email)::text)`. The `indexdef` of `uk_tb_user_username` contains `UNIQUE` and `lower((username)::text)`. |
| `deletesExternalProjectsWithTheirUser` (S-11) | `select confdeltype from pg_constraint where conname = 'fk_tb_user_external_project_tb_user'` | The value is `"c"` (cascade). |
| `commentsEveryTableAndColumn` (S-12) | Query 1: `select c.relname from pg_class c where c.relname in ('tb_user', 'tb_user_external_project') and obj_description(c.oid, 'pg_class') is null`. Query 2: `select table_name \|\| '.' \|\| column_name from information_schema.columns where table_schema = 'public' and table_name in ('tb_user', 'tb_user_external_project') and col_description(format('%I.%I', table_schema, table_name)::regclass, ordinal_position) is null`. | Both results are empty. |

CAUTION: PostgreSQL 18 stores `NOT NULL` constraints in `pg_constraint` with `contype = 'n'`. Keep the `contype in ('p', 'f', 'u')` filter in S-9.

`deletesExternalProjectsWithTheirUser` reads the catalog only. It does not insert data, because migrations contain schema only and T05 adds the data tests.

#### `compose.yaml` (S-17)

```yaml
services:
  postgres:
    image: 'postgres:18'
    environment:
      - 'POSTGRES_DB=sky'
      - 'POSTGRES_USER=sky'
      - 'POSTGRES_PASSWORD=sky'
    ports:
      - '5432'
```

The port has no fixed host port. Docker selects a free host port, and Spring Boot reads it from Docker Compose.

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-2, S-3, S-4, S-5, S-6, S-7, S-18 | T-1, P-4 verify |
| AC-2 | S-18 (no step changes `ArchitectureTest` or `src/main/java`) | T-7 |
| AC-3 | S-2, S-3, S-4, S-13, S-14, S-16, S-17 | T-2, T-8 |
| AC-4 | S-13, S-14 | T-2, T-3, T-4, T-5, T-6 |
| AC-5 | No step touches `src/main/java` | T-9 |
| AC-6 | S-1, S-19 (the PR phase opens the draft PR) | none |

| Research item | Handled by |
|---------------|------------|
| R-1 (full-context test breaks without a database) | S-6 and S-7 land in P-1, before the migrations. |
| R-2 (`username` is not in the brief or ADRs) | The migration follows the task (A-2). The PR phase states the difference under "Notes for reviewers". |
| R-3 (`created_at` not in the task) | The migration follows the task (A-2). The PR phase states the omission under "Notes for reviewers". |
| R-4 (V1 and V2 become immutable on `main`) | T-2 to T-6 check the schema before the commit in S-19. |
| RQ-1 | DR-1 |
| RQ-2 | DR-3 |
| ADR-003 composite primary key on external projects | ADR-005 supersedes this part of ADR-003. V2 follows ADR-005 and the task. |

## Do not change

| Item | Reason |
|------|--------|
| All files under `src/main/java` | AC-5 and C-10. |
| `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | AC-2 requires the existing rules to pass as they are. |
| Existing keys in `src/main/resources/application.yml` | The task does not change the application name or the virtual thread setting. |
| `lombok.config`, `gradle/wrapper/`, `AGENTS.md`, `docs/decisions/` | `AGENTS.md` marks these paths as off-limits. |
| Existing plugins and versions in `build.gradle.kts` | The task adds dependencies only. |

## Not planned

| Item | Reason |
|------|--------|
| `spring-boot-starter-data-jpa`, `ddl-auto=validate`, `open-in-view=false` | T05 owns the persistence layer (DR-1). |
| Data tests that insert two users with emails that differ only in case, and that delete a user with projects | ADR-004 assigns these tests to the repository tests. T05 adds them. |
| The application service, health checks and env-based config in `compose.yaml` | T15 owns the full Docker Compose setup. |
| `spring.datasource.*` properties for runs outside Docker Compose | T14 and ADR-009 own the runtime configuration. |
| README note on the change from the brief's model | T20 owns the README. ADR-005 requires this note. |
| Remove `.allowEmptyShould(true)` from `ArchitectureTest` | T04 adds no feature classes. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 1 | Approved by the user. Feedback (verbatim): "I accept all the proposals din DR-1, DR-2, DR-3. Plan approved." DR-1, DR-2 and DR-3 accepted as proposed. No other change. |
