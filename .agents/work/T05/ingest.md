---
task_id: T05
phase: ingest
version: 1
source: file:<redacted>/Projects/Sky Project/Tasks/T05 - Persistence layer.md
status: complete
gate: pass
open_questions: 0
blocking_questions: 0
assumptions: 2
created_at: 2026-12-20T19:16:46Z
model: deepseek-v4-pro
---

# Ingest: T05 - Persistence layer

## Summary

Add the JPA persistence layer for the two existing tables: one entity and one Spring Data repository each for `tb_user` and `tb_user_external_project`, the JPA configuration (`ddl-auto=validate`, `open-in-view=false`), and repository/entity tests against PostgreSQL in Testcontainers. Entities and repositories follow ADR-004's rules and ADR-005's identity strategy, and two new `ArchitectureTest` rules pin entities to `..persistence..` and keep `jakarta.persistence` out of `..api..`. No services, controllers, DTOs or security code are added.

## Acceptance criteria

Precondition stated in the task: "Run on a clean clone with Docker running".

| ID   | Criterion (verbatim) | Testable | Note |
|------|----------------------|----------|------|
| AC-1 | `./gradlew build` exits 0. | yes | |
| AC-2 | `ArchitectureTest` passes, including the two new rules. | yes | |
| AC-3 | `./gradlew bootRun` starts, and Hibernate's schema validation passes against the migrated database. | yes | |
| AC-4 | Repository tests prove that:<br>· a saved user is found by username and by email in a different letter case;<br>· a second user whose email or username differs only in case is rejected with a `DataIntegrityViolationException` naming `uk_tb_user_email` or `uk_tb_user_username`;<br>· `version` starts at `0` and increases on update, and a stale update fails with an optimistic locking exception;<br>· a user cannot add the same `externalId` twice (`uk_tb_user_external_project_user_id_external_id`), and two users can each add it once;<br>· an external project for a user that does not exist is rejected by `fk_tb_user_external_project_tb_user`;<br>· listing by user returns only that user's projects, ordered by `externalId`;<br>· deleting a user deletes their external projects. | yes | |
| AC-5 | Entity tests prove that two entities with the same `id` are equal, an entity without an `id` equals only itself, `hashCode()` does not change when the `id` is assigned, and `toString()` never contains the password hash. | yes | Source restarts list numbering at "1." here (formatting glitch); IDs assigned sequentially. |
| AC-6 | Branch `feature/T05`, Conventional Commits, draft PR with the template filled in, and the new dependencies listed under "Notes for reviewers". | yes | Source labels this "2." (continuation of the numbering glitch). |

## Scope

**In scope:**
- Dependencies: `spring-boot-starter-data-jpa`, and `spring-boot-starter-data-jpa-test` for tests
- `application.yml`: `spring.jpa.hibernate.ddl-auto: validate`, `spring.jpa.open-in-view: false`
- `user.persistence.UserEntity` mapping `tb_user` (fields and setter rules per the task's table)
- `externalproject.persistence.ExternalProjectEntity` mapping `tb_user_external_project` (fields and setter rules per the task's table)
- `UserRepository extends JpaRepository<UserEntity, Long>`: `findByUsername` and `findByEmail`, both case-insensitive via JPQL `lower(...)` on both sides (no Spring Data `IgnoreCase`)
- `ExternalProjectRepository extends JpaRepository<ExternalProjectEntity, Long>`: `findByUserIdOrderByExternalIdAsc`, `findByUserIdAndExternalId` (case-sensitive)
- `UserRepositoryIntegrationTest` and `ExternalProjectRepositoryIntegrationTest` (`@DataJpaTest` with the existing `TestcontainersConfiguration`)
- `UserEntityTest` and `ExternalProjectEntityTest` for hand-written `equals()`, `hashCode()`, `toString()`
- `UserFixtures` and `ExternalProjectFixtures` in the test `fixtures` package
- Two new `ArchitectureTest` rules: `@Entity` classes reside in `..persistence..`; no class in `..api..` depends on `jakarta.persistence..`

**Out of scope (stated in the task):**
- Services, command and result records, and translating database exceptions into domain exceptions
- Controllers, DTOs and the `UserDetailsService`

## Referenced material

| Source | What was taken from it |
|--------|------------------------|
| T05 task note (spec.md) | Entity/repository/configuration/test spec, acceptance criteria, dependencies |
| ADR-004 - Persistence and migrations | Entity rules (field annotations matching the migration, `@Version`, no associations, `userId` plain column, hand-written `equals()`/`hashCode()`/`toString()`), repository rules (JPQL `lower(...)` for email, no `IgnoreCase`), `ddl-auto=validate`/`open-in-view=false`, the two new `ArchitectureTest` rules |
| ADR-005 - Identifiers | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id` on both entities; the composite key record is gone |
| ADR-008 - Testing strategy | Repository slice tests are `@DataJpaTest` + Testcontainers; fixture builders in `src/test/java/<base package>/fixtures/` |
| ADR-002 - Architecture and quality gates | Feature packages `user`/`externalproject` with `api`/`service`/`persistence`; `ArchitectureTest` enforces layering and boundaries |
| ADR-003 - Database | PostgreSQL 18; unique indexes on `lower(email)` (and username) served by `lower(...)` lookups |

## Dependencies and blockers

| ID  | Depends on | Type | Status | Blocking |
|-----|------------|------|--------|----------|
| D-1 | T04 - DB schema and migrations | task | done (merged to `main`, PR #2) | no |
| D-2 | ADR-004 - Persistence and migrations | decision | done (committed on `main`) | no |
| D-3 | ADR-008 - Testing strategy | decision | done (committed on `main`) | no |

The task's frontmatter `blockedBy` lists T04, ADR-004 and ADR-008 (all FINISHTOSTART); the body "Dependencies" section lists only T04. ADR-002, ADR-003 and ADR-005 are listed under "Related ADRs" and are covered in Referenced material.

## Open questions

None.

## Assumptions

| ID  | Assumption | Why | Risk if wrong |
|-----|------------|-----|---------------|
| A-1 | All referenced ADRs (002, 003, 004, 005, 008) are Accepted and binding. The repo copies in `docs/decisions/` carry no explicit status field; they are committed on `main`, and the vault records them as done. | AGENTS.md treats only Accepted ADRs as binding, but the repo files do not record a status. | low |
| A-2 | The task's frontmatter `blockedBy` (T04, ADR-004, ADR-008) together with the body "Dependencies" (T04) is the complete dependency set, and all of it is satisfied now, so nothing blocks T05. | T04 is merged to `main` and the ADRs are committed, so the FINISHTOSTART preconditions hold. | low |

## Hints for research

- ADR-004 entity/repository rules: exact `@Table`/`@Column(nullable, length)` mapping against migrations V1/V2, no JPA associations or collection fields, `@Version` on `UserEntity`, hand-written `equals()`/`hashCode()`/`toString()`.
- ADR-005: `GenerationType.IDENTITY`; confirm the composite-key `@IdClass` is not used.
- ADR-008: `@DataJpaTest` + the existing `TestcontainersConfiguration`; fixture builders in the test `fixtures` package; do not mock repositories in repository tests.
- Existing `ArchitectureTest` in `src/test/java` — the two new rules extend the same class.
- Existing migrations `V1__create_user_table.sql` and `V2__create_user_external_project_table.sql` and their constraint names (`uk_tb_user_email`, `uk_tb_user_username`, `uk_tb_user_external_project_user_id_external_id`, `fk_tb_user_external_project_tb_user`).
- Verify whether `spring-boot-starter-data-jpa-test` is a real Spring Boot 4.2 starter, or whether `@DataJpaTest` support comes from `spring-boot-starter-test` (the task names the former explicitly).

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial ingest |
