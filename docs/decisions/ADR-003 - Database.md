## Context and Problem Statement

The service stores users and the external projects that belong to each user. The brief allows SQL or NoSQL and offers an entity model as a starting point that may be changed: a user table with a numeric id, email, password and optional name, and an external project table whose primary key is the pair (project id, user id). A user has zero or more external projects. ADR-001 fixed the runtime: Spring MVC on Java 21 with Spring Boot 4.2, a blocking stack.

This ADR makes two linked decisions:

- **A.** Which data model fits the domain: relational or document?
- **B.** Which product implements it?

## Decision Drivers

Constraints:

- **C-1** Java 21, Spring Boot 4.2, Spring MVC (ADR-001). The store needs a mature blocking Java driver.
- **C-2** The brief allows SQL or NoSQL, and its entity model may be changed.
- **C-3** The brief's optional Docker Compose setup runs the database and the service together, so the store must run from an official container image.

Functional requirements (from the brief unless marked):

- **FR-1** Create, retrieve, update (optional) and delete a user. The email identifies the user at login, so it must be unique (inferred from basic auth).
- **FR-2** Add external projects to a user and list a user's external projects. A project id is unique per user, not globally (the brief's composite key).
- **FR-3** Deleting a user removes that user's external projects (inferred: no orphan data).
- **FR-4** Basic auth: every authenticated request looks up a user by email.

Non-functional requirements:

- **NFR-1 Data integrity:** uniqueness and ownership rules hold under concurrent requests and are enforced by the store, not only by application code (from the brief's robustness and concurrency topics).
- **NFR-2 Schema design:** the data model is explicit and reviewable (the brief evaluates "designing and implementing database schemas").
- **NFR-3 Evolvability:** schema changes are applied safely and reproducibly, and a failed change does not leave the store half-changed.
- **NFR-4 Local and test parity:** the same store runs as one container in local runs and tests, with no extra cluster setup.
- **NFR-5 Ecosystem fit:** first-class support in Spring Boot 4.2 and a large body of community knowledge.
- **NFR-6 Supportability and licensing:** the chosen major version receives security fixes for the life of the project, under an OSI-approved open source license.
- **NFR-7 Performance:** low load and a small data set, with point lookups by id and by email. Every candidate meets this, so it does not separate the options.

## Considered Options

Decision A, data model:

1. **A1** Relational: a users table and an external projects table with a foreign key
2. **A2** Document, embedded: one document per user, with external projects as an array inside it
3. **A3** Document, referenced: users and external projects in separate collections, linked by user id

Document options were evaluated against MongoDB. Key-value and graph stores were not kept: access goes by key and by owner, with no traversal, and the ownership and uniqueness rules need constraints that key-value stores lack.

Decision B, product (for the relational model):

1. **B1** PostgreSQL
2. **B2** MySQL
3. **B3** MariaDB

## Decision Outcome

Chosen options: "A1" and "B1".

A1 because every rule in the domain maps to a constraint the database enforces itself: a unique email (FR-1), a composite primary key for projects (FR-2), and a foreign key with cascading delete (FR-3). Those constraints hold under concurrent requests without application locking (NFR-1), and the schema is explicit, which is what the brief evaluates (NFR-2). The document options each leave one rule to application code: A2 cannot stop duplicate project ids inside one user's array with an index, and A3 has no referential integrity and needs a replica set for multi-document transactions (NFR-1, NFR-4).

B1 because PostgreSQL runs schema changes inside transactions, so a failed change rolls back completely (NFR-3). It also has the richest constraint support of the three (NFR-1), the widest community use (NFR-5), and a permissive license with a five-year support window per major version (NFR-6).

Concretely:

- PostgreSQL major version 18, from the official `postgres` image. This is a side setting: PostgreSQL 19 was released on 19 November 2026, and moving to it is a version bump, not a new decision.
- Users table with a generated numeric primary key, a unique index on `lower(email)` so login emails are unique regardless of case, and a not-null password hash.
- External projects table with primary key `(user_id, id)` and a foreign key to users with `ON DELETE CASCADE`.
- The brief's DDL uses MySQL's inline `COMMENT` syntax. Comments are written with PostgreSQL's `COMMENT ON` instead.

### Consequences

- Good, because uniqueness of email, uniqueness of project id per user and removal of a user's projects are enforced by the database in one place, whatever code path writes the data (FR-1, FR-2, FR-3, NFR-1).
- Good, because concurrent inserts with the same email fail at the database with a unique violation. Handling the race comes down to translating that error, with no locks in application code (NFR-1).
- Good, because the schema itself documents the model: tables, keys and constraints are explicit and reviewable (NFR-2).
- Good, because a schema change that fails partway rolls back fully, so the database is never left half-migrated (NFR-3).
- Good, because local runs and tests use the same single `postgres` container, and Spring Boot's Docker Compose support recognises it (NFR-4, NFR-5).
- Neutral, because performance does not separate the options at this load (NFR-7).
- Bad, because the domain must be mapped between objects and tables, which is extra code compared with storing a document (NFR-2).
- Bad, because every schema change needs a versioned migration, where a document store would accept new fields without one (NFR-3).
- Bad, because case-insensitive email uniqueness needs an expression index on `lower(email)`, and lookups must use the same expression. MySQL's default collation would give this for free (FR-1, FR-4).

### Confirmation

- The Compose file and the test setup use the `postgres:18` image.
- The schema contains the unique index on `lower(email)`, the composite primary key on external projects and the foreign key with `ON DELETE CASCADE`.
- A test inserts two users whose emails differ only in case and asserts that the second insert fails.
- A test deletes a user and asserts that the user's external projects are gone.
- Code review checks that no application code repeats a rule the database already enforces.

## Pros and Cons of the Options

### Decision A

| Driver | A1 Relational | A2 Document, embedded | A3 Document, referenced |
| --- | --- | --- | --- |
| C-1 to C-3 Constraints | Meets | Meets | Meets |
| FR-1 Unique email | Good | Good | Good |
| FR-2 Project id unique per user | Good | Needs schema validation | Good |
| FR-3 Delete user removes projects | Good | Good | Needs transaction |
| NFR-1 Data integrity | Good | Weaker | Weaker |
| NFR-2 Schema design | Good | Weaker | Weaker |
| NFR-3 Evolvability | Needs migrations | Good | Good |
| NFR-4 Local and test parity | Good | Good | Needs replica set |
| NFR-6 Licensing | Good | Not OSI-approved | Not OSI-approved |

#### A1 Relational

- Good, because unique constraints, a composite primary key and a cascading foreign key express FR-1, FR-2 and FR-3 directly (NFR-1).
- Good, because multi-row transactions work on a single node, so local and test setups need no cluster (NFR-4).
- Good, because the schema is explicit and the brief's model is already relational (NFR-2).
- Bad, because objects must be mapped to tables (NFR-2).
- Bad, because adding a field needs a migration (NFR-3).

#### A2 Document, embedded

- Good, because a user and all of its projects are one document, so listing projects is one read, and deleting the user deletes the projects atomically (FR-2, FR-3).
- Good, because a unique index on email works as in a relational store (FR-1).
- Good, because new fields need no migration (NFR-3).
- Bad, because a unique multikey index does not stop the same project id from appearing twice in one user's array. MongoDB documents this and recommends schema validation with an `$expr` rule instead (FR-2, NFR-1).
- Bad, because the schema is implicit unless JSON schema validation is added, which weakens what the brief evaluates (NFR-2).
- Bad, because MongoDB Community Server is licensed under the SSPL, which is not OSI-approved (NFR-6).

#### A3 Document, referenced

- Good, because a unique compound index on (user id, project id) enforces FR-2 (NFR-1).
- Good, because new fields need no migration (NFR-3).
- Bad, because nothing stops a project from referencing a deleted user. Removing a user and its projects together needs a multi-document transaction (FR-3, NFR-1).
- Bad, because MongoDB transactions do not run on a standalone server. Local runs and tests need at least a single-node replica set (NFR-4).
- Bad, because of the same implicit schema and license concerns as A2 (NFR-2, NFR-6).

### Decision B

| Driver | B1 PostgreSQL | B2 MySQL | B3 MariaDB |
| --- | --- | --- | --- |
| C-1 to C-3 Constraints | Meets | Meets | Meets |
| FR-1 Case-insensitive unique email | Expression index | Default collation | Default collation |
| NFR-1 Data integrity | Good | Good | Good |
| NFR-2 Fit with the brief's DDL | Translate comments | Same dialect | Same dialect |
| NFR-3 Evolvability | Transactional DDL | Statement-level atomic DDL | Not checked |
| NFR-4 Local and test parity | Good | Good | Good |
| NFR-5 Ecosystem fit | Good | Good | Weaker |
| NFR-6 Supportability and licensing | 5 years, permissive | LTS line, GPLv2 | 3 years per LTS, GPLv2 |

#### B1 PostgreSQL

- Good, because DDL is transactional: several schema changes can run in one transaction and roll back together (NFR-3).
- Good, because it supports expression and partial unique indexes and check constraints, which cover rules beyond plain uniqueness (NFR-1).
- Good, because it was the most used database in the 2025 Stack Overflow Developer Survey, and the most desired and admired since 2023 (NFR-5).
- Good, because each major version is supported for five years. Version 18 is supported until November 2030, and the PostgreSQL License is permissive (NFR-6).
- Bad, because case-insensitive uniqueness needs an expression index or an extension (FR-1).
- Bad, because the brief's sample DDL is MySQL syntax and must be translated (NFR-2).

#### B2 MySQL

- Good, because the default collation `utf8mb4_0900_ai_ci` compares strings case-insensitively, so a plain unique index on email already rejects case variants (FR-1).
- Good, because the brief's sample DDL runs nearly as written (NFR-2).
- Good, because LTS series such as 8.4 and 9.7 follow a long support policy (NFR-6).
- Bad, because DDL statements implicitly commit and cannot be grouped in a transaction. A multi-statement schema change that fails partway leaves the earlier statements applied (NFR-3).
- Bad, because the server is owned by Oracle under GPLv2, with some features historically reserved for the commercial edition (NFR-6).

#### B3 MariaDB

- Good, because it shares MySQL's dialect, so the brief's DDL runs nearly as written (NFR-2).
- Good, because it is GPLv2 and community-governed (NFR-6).
- Bad, because each yearly LTS gets three years of community maintenance. 11.8 is maintained until 2028, shorter than PostgreSQL's window (NFR-6).
- Bad, because it is a smaller ecosystem than either PostgreSQL or MySQL, with fewer examples for Spring Boot (NFR-5).
