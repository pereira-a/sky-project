## Context and Problem Statement

ADR-003 chose PostgreSQL 18 with a relational schema: a user table with a unique case-insensitive email, an external project table keyed by (user id, project id), and a foreign key that removes a user's projects when the user is deleted. ADR-001 fixed a blocking Spring MVC stack on Spring Boot 4.2. ADR-002 split the code into feature packages with `api`, `service` and `persistence` layers. Its `ArchitectureTest` allows only `service` to access `persistence`, allows only `api` to access `service`, and forbids a feature from using another feature's `persistence` package.

This ADR makes three linked decisions:

- **A.** How does the application read and write the database?
- **B.** How is the schema created and changed?
- **C.** How does data cross from the persistence layer to the API without exposing entities?

It also sets the rules for defining entities, repositories and migrations.

## Decision Drivers

Constraints:

- **C-1** Java 21, Spring Boot 4.2, Spring MVC, blocking I/O (ADR-001).
- **C-2** Layering and feature boundaries enforced by `ArchitectureTest`: `api` may not access `persistence`, `service` may not depend on `api`, and features do not use each other's `persistence` (ADR-002).
- **C-3** PostgreSQL 18, with integrity rules in the schema: unique `lower(email)`, composite primary key on external projects, `ON DELETE CASCADE` (ADR-003).

Functional requirements (from the brief):

- **FR-1** Create, retrieve, update (optional) and delete a user.
- **FR-2** Add an external project to a user and list a user's external projects.
- **FR-3** Deleting a user removes the user's external projects.
- **FR-4** Basic auth looks up a user by email on every authenticated request.

Non-functional requirements:

- **NFR-1 Data integrity:** the database constraints stay the source of truth, and concurrent updates to the same user are detected, not silently lost.
- **NFR-2 Schema design:** the schema is explicit, reviewable SQL (the brief evaluates "designing and implementing database schemas").
- **NFR-3 Reproducible schema evolution:** every environment reaches the same schema through the same versioned steps, and an applied step is never changed.
- **NFR-4 Maintainability:** mapping and query code is small, explicit and consistent across features.
- **NFR-5 API safety and contract stability:** responses never carry internal fields such as the password hash, and the API shape can change without changing the schema, and the reverse.
- **NFR-6 Predictable database access:** no queries run outside a service transaction, and no hidden lazy loading.
- **NFR-7 Ecosystem fit:** first-class Spring Boot 4.2 auto-configuration and wide community knowledge.
- **NFR-8 Licensing:** libraries and tools are under an OSI-approved open source license, as for the database in ADR-003.

## Considered Options

Decision A, data access:

1. **A1** Spring Data JPA with Hibernate
2. **A2** Spring Data JDBC
3. **A3** SQL-first access (Spring `JdbcClient`, or jOOQ)

Decision B, schema management:

1. **B1** Flyway versioned SQL migrations
2. **B2** Liquibase with formatted SQL changelogs
3. **B3** Hibernate schema generation (`ddl-auto=update`)

Decision C, boundary between persistence and API:

1. **C1** Services return service-layer result records, and controllers map them to API response DTOs
2. **C2** Services return entities, and controllers map them to API response DTOs
3. **C3** Controllers return entities directly as JSON

## Decision Outcome

Chosen options: "A1", "B1" and "C1".

- **A1 Spring Data JPA with Hibernate:** maps the composite key and optimistic locking out of the box (FR-2, NFR-1), and validates entities against the schema at startup (NFR-3).
- **B1 Flyway:** plain SQL migrations under an OSI-approved license (NFR-2, NFR-8), with fewer concepts than Liquibase (NFR-4).
- **C1 Service result records:** the only option the existing layering rules allow (C-2). It keeps entities out of the API (NFR-5).

### Concretely

**Dependencies and configuration**

- `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway`, `org.flywaydb:flyway-database-postgresql` (required for PostgreSQL since Flyway 10), and the PostgreSQL JDBC driver.
- `spring.jpa.hibernate.ddl-auto=validate`: Hibernate never changes the schema. Startup fails if an entity does not match the migrated tables.
- `spring.jpa.open-in-view=false`: the persistence context closes with the service transaction. Boot enables it by default and logs a warning.
- `spring.flyway.clean-disabled=true` (stated explicitly, even though it is the default) and `spring.flyway.validate-migration-naming=true`, so a misnamed file fails startup instead of being skipped.
- Flyway runs on application startup through Spring Boot's auto-configuration, before Hibernate validates the schema.

**Migration process (Flyway)**

1. Migrations live in `src/main/resources/db/migration/` and are named `V<n>__<snake_case_description>.sql`, with `<n>` a whole number: `V1__create_user_table.sql`, `V2__create_user_external_project_table.sql`.
2. A migration on `main` is never edited, renamed or deleted. To change the schema, add a new migration. Flyway's checksum validation fails startup if an applied migration changes.
3. There are no undo migrations (a paid Flyway feature). A mistake is fixed forward with a new migration.
4. One logical change per migration. It must run on an empty database and on the current `main` schema.
5. If two branches claim the same version, the branch merged second renumbers its migration before merge. This is allowed only because that migration is not on `main` yet.
6. Every constraint and index has an explicit name: `pk_<table>`, `fk_<table>_<referenced_table>`, `uk_<table>_<columns>`, `ix_<table>_<columns>`. Error handling depends on these names.
7. Tables and columns are `snake_case`. Tables keep the brief's names, `tb_user` and `tb_user_external_project`, which also avoids `user`, a reserved word in PostgreSQL.
8. Tables and columns carry `COMMENT ON` descriptions, taken from the brief's model.
9. Migrations contain schema only. Test data belongs to tests, not migrations.

**Entity rules (JPA and Hibernate)**

1. Entities are classes in `<feature>.persistence`. They are not records and not `final`.
2. Annotations go on fields. Every entity has `@Table(name = ...)`, and every field has `@Column(name = ..., nullable = ..., length = ...)` matching the migration exactly. The migration is the source of truth, and the annotations restate it.
3. A `protected` no-argument constructor for JPA (`@NoArgsConstructor(access = AccessLevel.PROTECTED)`) and a public constructor that takes every required field.
4. `@Getter` on the class. `@Setter` only on fields that change after creation (for a user: name, email, password hash). No setter on identifiers.
5. No JPA associations between entities of different features, because the feature boundary forbids it (C-2). An external project holds `userId` as a plain column. Deleting a user's projects is done by the database's `ON DELETE CASCADE`, not by `CascadeType` or `orphanRemoval`. No collection fields on entities.
6. Composite keys are Java records used as `@IdClass`: `ExternalProjectId(Long userId, String id)`. Hibernate supports records as `@IdClass` since 6.5.
7. `equals()` and `hashCode()` are written by hand. `equals()` compares the identifier and returns `false` while it is still `null`. `hashCode()` returns a constant per class, so it stays stable before and after the identifier is assigned.
8. `toString()` is written by hand. It lists the identifier and non-sensitive fields only. It never includes the password hash or another entity.
9. Entities that can be updated have a `@Version` column (for the user: `version bigint not null`). Concurrent updates fail with an optimistic locking error instead of overwriting each other.
10. Temporal fields use `java.time` types, and enums use `@Enumerated(EnumType.STRING)`.
11. Entities hold no Jackson, validation or web annotations. They are never serialized.

**Repository and transaction rules**

1. One repository per entity, in the same `persistence` package, extending `JpaRepository<Entity, Id>`.
2. Derived queries are fine for simple lookups by key. Email lookups use an explicit JPQL query, `where lower(u.email) = lower(:email)`, which matches ADR-003's index. Spring Data's `IgnoreCase` keyword is not used for email, because it generates `UPPER(...)`, which the `lower(email)` index cannot serve.
3. Native SQL queries need a comment saying why JPQL is not enough.
4. `@Transactional` goes on public service methods only, with `readOnly = true` for reads. One service call is one transaction.
5. A unique-constraint violation (`DataIntegrityViolationException`) is translated in the service into the feature's domain exception, matched on the constraint name (for example `uk_tb_user_email`). The database decides who wins a race, and no application lock is needed.
6. An optimistic locking failure is translated into the feature's conflict exception.

**Persistence to API boundary**

1. Services take command records and return result records, defined in the feature's `service` package, for example `CreateUserCommand` and `UserDetails`.
2. Controllers map result records to response DTOs in `api`, and request DTOs to command records.
3. Result records never contain the password hash. A service that needs the hash, such as authentication, uses it internally and does not return it.

### Consequences

- Good, because all integrity rules stay in the database, and the application only translates their errors. This is safe under concurrent requests (NFR-1, FR-1, FR-3).
- Good, because concurrent updates to one user are detected through `@Version` instead of the last write winning (NFR-1).
- Good, because the schema is plain SQL, versioned and immutable once applied, and every environment builds it the same way (NFR-2, NFR-3).
- Good, because startup fails fast if entities and schema drift apart (NFR-3).
- Good, because entities never leave the service layer, so lazy loading cannot happen outside a transaction, and no API response can carry an internal field (NFR-5, NFR-6).
- Good, because the API and the schema change independently: a new column needs no API change, and a renamed JSON field needs no migration (NFR-5).
- Neutral, because having no associations gives up JPA navigation such as `user.getProjects()`. Listing projects is a repository query by user id instead (FR-2).
- Bad, because there are two mapping steps per read, entity to result record and result record to response DTO. That is more code than returning entities (NFR-4).
- Bad, because JPA's persistence context (dirty checking, flush timing) is implicit behaviour every contributor must understand (NFR-4).
- Bad, because there is no undo. A wrong migration that reached `main` can only be corrected by another migration (NFR-3).
- Bad, because migration version numbers can collide across branches and must be renumbered before merge (NFR-3).

### Confirmation

- Application startup against an empty PostgreSQL 18 database runs every migration and passes Hibernate's schema validation.
- `ArchitectureTest` gains rules that:
  - classes annotated with `@Entity` reside in `..persistence..`
  - no class in `..api..` depends on `jakarta.persistence..`
- Repository tests against PostgreSQL prove that:
  - a second user whose email differs only in case is rejected
  - deleting a user removes its external projects
  - two concurrent updates to one user raise an optimistic locking failure
- Code review checks that new constraints are named per the convention, and that no entity has associations, collections or a `toString()` with sensitive fields.

## Pros and Cons of the Options

### Decision A

| Driver | A1 Spring Data JPA | A2 Spring Data JDBC | A3 SQL-first |
| --- | --- | --- | --- |
| C-1 to C-3 Constraints | Meets | Meets | Meets |
| FR-2 Composite key | Good (record `@IdClass`) | Not checked | Manual |
| NFR-1 Optimistic locking | Built in | Built in | Manual |
| NFR-3 Schema validation at startup | Built in | None | None |
| NFR-4 Maintainability | Good, with rules | Good | More code |
| NFR-6 Predictable access | Needs rules | Good | Good |
| NFR-7 Ecosystem fit | Good | Good | Good |

#### A1 Spring Data JPA with Hibernate

- Good, because the composite key maps as a record `@IdClass`, and `@Version` gives optimistic locking with no extra code (FR-2, NFR-1).
- Good, because `ddl-auto=validate` checks entities against the migrated schema at startup (NFR-3).
- Good, because derived queries and JPQL cover every query this domain needs (NFR-4).
- Good, because it is Spring Boot's default persistence stack, with the widest documentation (NFR-7).
- Bad, because lazy loading, dirty checking and flush timing are implicit, and need configuration (`open-in-view=false`) and rules to stay predictable (NFR-6).
- Bad, because the persistence context adds a layer of behaviour that plain SQL does not have (NFR-4).

#### A2 Spring Data JDBC

- Good, because it has no lazy loading and no persistence context. A repository call maps directly to SQL (NFR-6).
- Good, because it supports `@Version` (NFR-1).
- Bad, because nothing checks entities against the schema at startup. Drift shows up only when a query fails (NFR-3).
- Bad, because its aggregate model deletes and re-inserts child rows when an aggregate with children is saved. It must stay limited to single-table aggregates, which cancels much of its convenience (NFR-4).

#### A3 SQL-first (`JdbcClient` or jOOQ)

- Good, because every query is explicit SQL, with full use of PostgreSQL features (NFR-2, NFR-6).
- Bad, because row mapping, optimistic locking and the composite key are hand-written, which means more code per feature (NFR-1, NFR-4).
- Bad, because jOOQ adds a code generation step from the schema to the build (NFR-4).

### Decision B

| Driver | B1 Flyway SQL | B2 Liquibase SQL | B3 Hibernate generation |
| --- | --- | --- | --- |
| C-3 PostgreSQL features | Good | Good | Weaker |
| NFR-2 Schema design | Good | Good | Fails |
| NFR-3 Reproducible evolution | Good | Good | Fails |
| NFR-3 Rollback | Forward only (undo is paid) | Free rollback | None |
| NFR-4 Concepts to learn | Fewer | More | Fewest |
| NFR-7 Ecosystem fit | Good | Good | Good |
| NFR-8 Licensing | Apache 2.0 | FSL from 5.0, not OSI | Inherits Hibernate |

#### B1 Flyway versioned SQL migrations

- Good, because the version is in the file name and also sets the order, so a migration is just a SQL file with no extra metadata (NFR-4).
- Good, because Flyway Community is licensed under Apache 2.0 (NFR-8).
- Good, because each versioned migration runs in a transaction on PostgreSQL, so a failure leaves no partial change (NFR-3).
- Neutral, because plain SQL migrations, checksums on applied migrations and startup through Spring Boot are shared with B2 (NFR-2, NFR-3, NFR-7).
- Bad, because undo migrations are not in the free Community edition, so every fix goes forward (NFR-3).
- Bad, because version numbers can collide between branches (NFR-3).

#### B2 Liquibase changelogs

- Good, because formatted SQL changelogs are plain SQL with metadata in comments, so expression indexes and `COMMENT ON` are written as they run (C-3, NFR-2).
- Good, because each changeset can declare its rollback with `--rollback`, and rollback is free in the Community edition (NFR-3).
- Good, because preconditions and contexts allow conditional changes, although this project needs neither (NFR-3).
- Neutral, because applied changesets are checksummed and Spring Boot runs Liquibase at startup, as with B1 (NFR-3, NFR-7).
- Bad, because Liquibase Community 5.0 and later is under the Functional Source License, which is not OSI-approved. Each release reverts to Apache 2.0 two years after it ships (NFR-8).
- Bad, because each changeset needs an `author:id` header, the id does not set the order, and SQL changelogs cannot include other files, so a root XML or YAML changelog is still required (NFR-4).

#### B3 Hibernate schema generation (`ddl-auto=update`)

- Good, because it needs no migration files (NFR-4).
- Bad, because the schema is derived from entities, not designed and reviewed as SQL (NFR-2).
- Bad, because changes are not versioned or repeatable. It never drops or renames, and environments drift (NFR-3).
- Bad, because constraints like a unique index on `lower(email)` cannot be expressed through entity annotations alone (C-3, NFR-1).

### Decision C

| Driver | C1 Service result records | C2 Services return entities | C3 Entities as JSON |
| --- | --- | --- | --- |
| C-2 Layering | Meets | Fails | Fails |
| NFR-4 Maintainability | Two mappings | One mapping | No mapping |
| NFR-5 API safety and contract | Good | Good | Fails |
| NFR-6 Predictable access | Good | Weaker | Fails |

#### C1 Service-layer result records

- Good, because it satisfies the existing `ArchitectureTest` with no rule changes (C-2).
- Good, because entities stay inside the transaction, so no lazy load can happen outside it (NFR-6).
- Good, because the API, the service contract and the schema can each change on their own (NFR-5).
- Bad, because each read is mapped twice (NFR-4).

#### C2 Services return entities

- Good, because there is one mapping step, in the controller (NFR-4).
- Bad, because controllers would depend on `persistence`, which `ArchitectureTest` forbids. It would need a superseding ADR (C-2).
- Bad, because with `open-in-view=false` any lazy attribute touched in the controller fails outside the transaction (NFR-6).

#### C3 Entities returned as JSON

- Good, because it needs no mapping code (NFR-4).
- Bad, because the password hash and every future column are exposed unless each one is excluded by hand (NFR-5).
- Bad, because the API shape is tied to the table shape, so a column rename breaks clients (NFR-5).
- Bad, because serializing lazy attributes either fails or triggers queries outside a transaction (NFR-6).
- Bad, because it breaks the layering rules (C-2).
