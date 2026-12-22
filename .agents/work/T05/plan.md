---
task_id: T05
phase: plan
version: 1
based_on_ingest_version: 1
based_on_research_version: 1
status: complete
review: approved
phases: 6
steps: 17
decisions_for_review: 2
created_at: 2026-12-20T19:25:44Z
model: claude-opus-5-5
---

# Plan: T05 - Persistence layer

## Summary

This change adds the JPA persistence layer for `tb_user` and `tb_user_external_project`. It adds one entity and one Spring Data repository for each table, in `user.persistence` and `externalproject.persistence`. It also adds the JPA configuration, two ArchUnit rules, entity unit tests, repository tests against PostgreSQL in Testcontainers, and two fixture builders.

## Approach

The entities restate the V1 and V2 migrations exactly. The migrations do not change (C-4, C-12). Each entity uses `IDENTITY` ids, Lombok `@Getter`, `@Setter` on mutable fields only, and a protected no-argument constructor (C-5, C-7). The entities have no associations. `ExternalProjectEntity` holds `userId` as a plain column (C-6). Only `UserEntity` has `@Version` (C-8).

`equals()` compares the id and returns `false` while the id is `null`. `hashCode()` returns a constant per class (C-9). `equals()` reads `other.getId()`, so a Hibernate proxy compares correctly. `hashCode()` uses `UserEntity.class.hashCode()`, not `getClass()`, because a proxy has a different class.

`UserRepository` uses JPQL `lower(...)` on both sides for username and email (C-10). `ExternalProjectRepository` uses derived queries only. `application.yml` sets `ddl-auto: validate` and `open-in-view: false` (C-11).

Repository tests use `@DataJpaTest` with `@Import(TestcontainersConfiguration.class)` (C-13, C-16). In Boot 4.2, `@AutoConfigureTestDatabase` defaults to `Replace.NON_TEST`, so the slice keeps the `@ServiceConnection` data source. No extra annotation is necessary. The `spring-boot-flyway` module contributes to `AutoConfigureDataSourceInitialization`, so Flyway runs the migrations in the slice.

The stale update test stays inside the `@DataJpaTest` transaction (R-3). It detaches one copy of the user, updates a second copy, and merges the stale copy. Hibernate then sees a version mismatch, and Spring Data translates it to `ObjectOptimisticLockingFailureException`. Constraint tests match the index or constraint name in the exception message (R-4).

The ArchUnit rule for `@Entity` classes goes in before the first entity. It fails first because it checks no classes, and the first entity makes it pass. The `..api..` rule keeps `allowEmptyShould(true)`, because `..api..` has no classes yet (R-5).

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12, C-13, C-14, C-15, C-16.

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| Run the stale update test in two separate transactions with `TransactionTemplate` and `@Transactional(propagation = NOT_SUPPORTED)` | The detach and merge sequence proves the same failure inside the slice transaction. The rollback keeps the shared database clean. |
| Add a package-private id setter for the entity tests | ADR-004 entity rule 4 forbids a setter on ids. The fixtures set the id with `ReflectionTestUtils.setField` instead. |
| Remove `spring-boot-starter-test` because `spring-boot-starter-data-jpa-test` includes it (RQ-1) | The task does not ask for it. Other test starters and future tests use it directly. The plan keeps it. |
| Remove `allowEmptyShould(true)` from the existing rules (R-5) | Out of scope. `common` and `api` are still empty, so some of the rules still need it. |
| Add `@AutoConfigureTestDatabase(replace = NONE)` to the repository tests | The Boot 4.2 default `NON_TEST` already keeps the Testcontainers data source. |

## Decisions for review

| ID   | Decision | Proposal | Reason |
|------|----------|----------|--------|
| DR-1 | Commit message format. The `pear-implement` default is `T05: P-n <goal>`. AC-6 and `AGENTS.md` require Conventional Commits. | Use the Conventional Commit message that each phase below gives. | AC-6 requires Conventional Commits. Squash merge keeps only the PR title, but the branch history is also part of AC-6. |
| DR-2 | `UserEntity.toString()` content. The task only forbids the password hash. | Include `id`, `username` and `version`. Exclude `email`, `passwordHash` and `name`. Add a test that proves the email is absent. | `AGENTS.md` Security forbids email addresses in logs. ADR-004 entity rule 8 allows non-sensitive fields only. |

## Test plan

All paths start at `src/test/java/com/pereira_a/sky/`.

| ID   | Test | Location | Type | Proves |
|------|------|----------|------|--------|
| T-1  | `entitiesResideInPersistence` | `ArchitectureTest.java` | architecture | AC-2, C-3 |
| T-2  | `apiDoesNotDependOnJakartaPersistence` | `ArchitectureTest.java` | architecture | AC-2, C-3 |
| T-3  | `equals_withSameId_isTrue` | `user/persistence/UserEntityTest.java` (NEW) | unit | AC-5 |
| T-4  | `equals_withDifferentIds_isFalse` | `user/persistence/UserEntityTest.java` (NEW) | unit | AC-5, C-9 |
| T-5  | `equals_withoutId_isFalseForOtherInstance` | `user/persistence/UserEntityTest.java` (NEW) | unit | AC-5 |
| T-6  | `equals_withoutId_isTrueForSameInstance` | `user/persistence/UserEntityTest.java` (NEW) | unit | AC-5 |
| T-7  | `hashCode_afterIdAssigned_isUnchanged` | `user/persistence/UserEntityTest.java` (NEW) | unit | AC-5 |
| T-8  | `toString_excludesPasswordHash` | `user/persistence/UserEntityTest.java` (NEW) | unit | AC-5 |
| T-9  | `toString_excludesEmail` | `user/persistence/UserEntityTest.java` (NEW) | unit | DR-2 |
| T-10 | `equals_withSameId_isTrue` | `externalproject/persistence/ExternalProjectEntityTest.java` (NEW) | unit | AC-5 |
| T-11 | `equals_withDifferentIds_isFalse` | `externalproject/persistence/ExternalProjectEntityTest.java` (NEW) | unit | AC-5, C-9 |
| T-12 | `equals_withoutId_isFalseForOtherInstance` | `externalproject/persistence/ExternalProjectEntityTest.java` (NEW) | unit | AC-5 |
| T-13 | `equals_withoutId_isTrueForSameInstance` | `externalproject/persistence/ExternalProjectEntityTest.java` (NEW) | unit | AC-5 |
| T-14 | `hashCode_afterIdAssigned_isUnchanged` | `externalproject/persistence/ExternalProjectEntityTest.java` (NEW) | unit | AC-5 |
| T-15 | `findByUsername_withDifferentCase_returnsUser` | `user/persistence/UserRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4, C-10 |
| T-16 | `findByEmail_withDifferentCase_returnsUser` | `user/persistence/UserRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4, C-10 |
| T-17 | `saveAndFlush_withEmailDifferingOnlyInCase_isRejectedByUniqueEmailIndex` | `user/persistence/UserRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4 |
| T-18 | `saveAndFlush_withUsernameDifferingOnlyInCase_isRejectedByUniqueUsernameIndex` | `user/persistence/UserRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4 |
| T-19 | `saveAndFlush_newUser_startsVersionAtZero` | `user/persistence/UserRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4, C-8 |
| T-20 | `saveAndFlush_afterChange_incrementsVersion` | `user/persistence/UserRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4, C-8 |
| T-21 | `saveAndFlush_withStaleVersion_throwsOptimisticLockingFailure` | `user/persistence/UserRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4, C-8 |
| T-22 | `saveAndFlush_withSameExternalIdForSameUser_isRejectedByUniqueConstraint` | `externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4 |
| T-23 | `saveAndFlush_withSameExternalIdForTwoUsers_savesBoth` | `externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4 |
| T-24 | `saveAndFlush_forMissingUser_isRejectedByForeignKey` | `externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4 |
| T-25 | `findByUserIdOrderByExternalIdAsc_returnsOnlyUserProjectsInExternalIdOrder` | `externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4 |
| T-26 | `deleteUser_deletesUserExternalProjects` | `externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java` (NEW) | repository slice | AC-4, C-6 |
| T-27 | `contextStarts` (existing, full context with `ddl-auto: validate`) | `SkyApplicationIntegrationTest.java` | integration | AC-1, AC-3, C-11 |

## Phases and steps

### P-1: JPA dependencies and configuration

Commit message (DR-1): `build(persistence): add Spring Data JPA and JPA config`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Create the branch `feature/T05` from `main`. | none | AC-6 |
| S-2 | Add `implementation("org.springframework.boot:spring-boot-starter-data-jpa")` after the `spring-boot-starter-validation` line. | `build.gradle.kts` | AC-1, C-16 |
| S-3 | Add `testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")` after the `spring-boot-starter-webmvc-test` line. | `build.gradle.kts` | AC-4, C-16 |
| S-4 | Add `spring.jpa.hibernate.ddl-auto: validate` and `spring.jpa.open-in-view: false` under the `spring` key. | `src/main/resources/application.yml` | AC-3, C-11 |

S-4 adds this block as a child of `spring`, at the same level as `flyway`:

```yaml
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
```

**Verify:** Run `./gradlew test --tests "*SkyApplicationIntegrationTest" --tests "*DatabaseMigrationIntegrationTest"`.
**Expected result:** All tests pass. The log shows Hibernate startup with no schema validation error.

### P-2: ArchUnit rules and `UserEntity`

Commit message (DR-1): `feat(user): add UserEntity and persistence ArchUnit rules`

CAUTION: T-2 passes before the entity exists, because `..api..` is empty. This result is expected. It is not a deviation.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-5 | Add the rule `entitiesResideInPersistence` to `ArchitectureTest`. | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | T-1, AC-2, C-3 |
| S-6 | Add the rule `apiDoesNotDependOnJakartaPersistence` to `ArchitectureTest`. | `src/test/java/com/pereira_a/sky/ArchitectureTest.java` | T-2, AC-2, C-3 |
| S-7 | Create the fixture builder `UserFixtures`. | `src/test/java/com/pereira_a/sky/fixtures/UserFixtures.java` (NEW) | C-14 |
| S-8 | Create `UserEntityTest` with the tests T-3 to T-9. | `src/test/java/com/pereira_a/sky/user/persistence/UserEntityTest.java` (NEW) | T-3 to T-9, AC-5 |
| S-9 | Create the entity class `UserEntity`. | `src/main/java/com/pereira_a/sky/user/persistence/UserEntity.java` (NEW) | AC-3, AC-5, C-4, C-5, C-7, C-8, C-9 |

S-5 rule. Import `classes` from `ArchRuleDefinition` and `jakarta.persistence.Entity`. Do not add `allowEmptyShould`.

```java
@ArchTest
static final ArchRule entitiesResideInPersistence =
        classes().that().areAnnotatedWith(Entity.class).should().resideInAPackage("..persistence..");
```

S-6 rule:

```java
@ArchTest
static final ArchRule apiDoesNotDependOnJakartaPersistence = noClasses()
        .that()
        .resideInAPackage("..api..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("jakarta.persistence..")
        // Remove allowEmptyShould once the first api class exists.
        .allowEmptyShould(true);
```

S-7 `UserFixtures`, package `com.pereira_a.sky.fixtures`:

- `public final class` with a private constructor.
- `public static UserFixtures aUser()` returns a new builder.
- Default values:
  - `email`: `"alice@example.com"`
  - `username`: `"alice"`
  - `passwordHash`: `"{bcrypt}fixture-password-hash"`
  - `name`: `"Alice"`
  - `id`: `null`
- Methods `withEmail(String)`, `withUsername(String)`, `withPasswordHash(String)`, `withName(String)` and `withId(Long)`. Each method sets the field and returns `this`.
- `public UserEntity build()` calls `new UserEntity(email, username, passwordHash)`, then `setName(name)`.
- If `id` is not `null`, `build()` calls `ReflectionTestUtils.setField(entity, "id", id)`.

S-8 `UserEntityTest`, package `com.pereira_a.sky.user.persistence`. Use AssertJ only (C-15).

- T-3: two users from `aUser().withId(1L)` are equal.
- T-4: a user with id `1L` is not equal to a user with id `2L`.
- T-5: two users from `aUser()` without an id are not equal.
- T-6: a user without an id is equal to itself.
- T-7: record `hashCode()` of a user without an id. Call `ReflectionTestUtils.setField(user, "id", 1L)`. Compare `hashCode()` with the recorded value.
- T-8: `toString()` of `aUser().withPasswordHash("{bcrypt}secret-hash")` does not contain `"secret-hash"`.
- T-9: `toString()` of `aUser().withEmail("alice@example.com")` does not contain `"alice@example.com"`.

S-9 `UserEntity`, package `com.pereira_a.sky.user.persistence`:

- Class annotations: `@Entity`, `@Table(name = "tb_user")`, `@Getter`, `@NoArgsConstructor(access = AccessLevel.PROTECTED)`. The class is `public` and not `final`.
- Fields, in this order:

| Field | Annotations |
|-------|-------------|
| `Long id` | `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`, `@Column(name = "id", nullable = false)` |
| `String email` | `@Setter`, `@Column(name = "email", nullable = false, length = 200)` |
| `String username` | `@Column(name = "username", nullable = false, length = 50)` |
| `String passwordHash` | `@Setter`, `@Column(name = "password_hash", nullable = false, length = 255)` |
| `String name` | `@Setter`, `@Column(name = "name", nullable = true, length = 120)` |
| `Long version` | `@Version`, `@Column(name = "version", nullable = false)` |

- Public constructor `UserEntity(String email, String username, String passwordHash)`. It sets the three fields.
- `equals(Object o)`: return `true` if `this == o`. Return `false` if `o` is not an `instanceof UserEntity other`. Return `id != null && id.equals(other.getId())`.
- `hashCode()`: return `UserEntity.class.hashCode()`.
- `toString()`: return `"UserEntity{id=" + id + ", username=" + username + ", version=" + version + "}"` (DR-2).

**Verify:** Run `./gradlew test --tests "*UserEntityTest" --tests "*ArchitectureTest"`.
**Expected result:** All tests pass. T-1 changes from red to green.

### P-3: `ExternalProjectEntity`

Commit message (DR-1): `feat(externalproject): add ExternalProjectEntity`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-10 | Create the fixture builder `ExternalProjectFixtures`. | `src/test/java/com/pereira_a/sky/fixtures/ExternalProjectFixtures.java` (NEW) | C-14 |
| S-11 | Create `ExternalProjectEntityTest` with the tests T-10 to T-14. | `src/test/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectEntityTest.java` (NEW) | T-10 to T-14, AC-5 |
| S-12 | Create the entity class `ExternalProjectEntity`. | `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectEntity.java` (NEW) | AC-3, AC-5, C-4, C-5, C-6, C-7, C-9 |

S-10 `ExternalProjectFixtures`, package `com.pereira_a.sky.fixtures`:

- `public final class` with a private constructor.
- `public static ExternalProjectFixtures anExternalProject()` returns a new builder.
- Default values:
  - `userId`: `1L`
  - `externalId`: `"project-1"`
  - `name`: `"Project One"`
  - `id`: `null`
- Methods `withUserId(Long)`, `withExternalId(String)`, `withName(String)` and `withId(Long)`. Each method sets the field and returns `this`.
- `public ExternalProjectEntity build()` calls `new ExternalProjectEntity(userId, externalId, name)`.
- If `id` is not `null`, `build()` calls `ReflectionTestUtils.setField(entity, "id", id)`.

S-11 `ExternalProjectEntityTest`, package `com.pereira_a.sky.externalproject.persistence`. Use AssertJ only (C-15). T-10 to T-14 use the same cases as T-3 to T-7, with `anExternalProject()`.

S-12 `ExternalProjectEntity`, package `com.pereira_a.sky.externalproject.persistence`:

- Class annotations: `@Entity`, `@Table(name = "tb_user_external_project")`, `@Getter`, `@NoArgsConstructor(access = AccessLevel.PROTECTED)`. The class is `public` and not `final`.
- No field has `@Setter`. No field has a JPA association annotation (C-6).
- Fields, in this order:

| Field | Annotations |
|-------|-------------|
| `Long id` | `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`, `@Column(name = "id", nullable = false)` |
| `Long userId` | `@Column(name = "user_id", nullable = false)` |
| `String externalId` | `@Column(name = "external_id", nullable = false, length = 200)` |
| `String name` | `@Column(name = "name", nullable = false, length = 120)` |

- Public constructor `ExternalProjectEntity(Long userId, String externalId, String name)`. It sets the three fields.
- `equals(Object o)`: the same logic as `UserEntity`, with `instanceof ExternalProjectEntity other`.
- `hashCode()`: return `ExternalProjectEntity.class.hashCode()`.
- `toString()`: return `"ExternalProjectEntity{id=" + id + ", userId=" + userId + ", externalId=" + externalId + ", name=" + name + "}"`.

**Verify:** Run `./gradlew test --tests "*ExternalProjectEntityTest" --tests "*ArchitectureTest"`.
**Expected result:** All tests pass.

### P-4: `UserRepository`

Commit message (DR-1): `feat(user): add UserRepository with case-insensitive lookups`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-13 | Create `UserRepositoryIntegrationTest` with the tests T-15 to T-21. | `src/test/java/com/pereira_a/sky/user/persistence/UserRepositoryIntegrationTest.java` (NEW) | T-15 to T-21, AC-4, C-13 |
| S-14 | Create the repository interface `UserRepository`. | `src/main/java/com/pereira_a/sky/user/persistence/UserRepository.java` (NEW) | AC-4, C-10 |

S-13 `UserRepositoryIntegrationTest`, package `com.pereira_a.sky.user.persistence`:

- Class annotations: `@DataJpaTest` from `org.springframework.boot.data.jpa.test.autoconfigure` and `@Import(TestcontainersConfiguration.class)`.
- Constructor injection with `@Autowired` on each parameter, as in `DatabaseMigrationIntegrationTest`:
  - `UserRepository userRepository`
  - `TestEntityManager entityManager` from `org.springframework.boot.jpa.test.autoconfigure`
- Test cases:
  - T-15: save `aUser().withUsername("alice")` with `saveAndFlush`. Call `entityManager.clear()`. `findByUsername("ALICE")` returns a user with the saved id.
  - T-16: save `aUser().withEmail("alice@example.com")` with `saveAndFlush`. Call `entityManager.clear()`. `findByEmail("Alice@Example.COM")` returns a user with the saved id.
  - T-17: save `aUser()` with `saveAndFlush`. A second `saveAndFlush` of `aUser().withEmail("ALICE@example.com").withUsername("bob")` throws `DataIntegrityViolationException`. The message contains `uk_tb_user_email`.
  - T-18: save `aUser()` with `saveAndFlush`. A second `saveAndFlush` of `aUser().withEmail("bob@example.com").withUsername("ALICE")` throws `DataIntegrityViolationException`. The message contains `uk_tb_user_username`.
  - T-19: `saveAndFlush(aUser().build())` returns a user with `getVersion()` equal to `0L`.
  - T-20: save `aUser()` with `saveAndFlush`. Call `setName("Changed")`, then `saveAndFlush`. `getVersion()` is equal to `1L`.
  - T-21: the stale update sequence below.
- T-21 sequence:
  1. Save `aUser()` with `saveAndFlush`. Keep its id.
  2. Call `entityManager.clear()`.
  3. Load the user with `findById(id).orElseThrow()` as `stale`.
  4. Call `entityManager.detach(stale)`.
  5. Load the user again as `current`. Call `current.setName("Current")`, then `saveAndFlush(current)`.
  6. Call `stale.setName("Stale")`.
  7. Assert that `saveAndFlush(stale)` throws `OptimisticLockingFailureException` (`org.springframework.dao`).

S-14 `UserRepository`, package `com.pereira_a.sky.user.persistence`:

```java
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    @Query("select u from UserEntity u where lower(u.username) = lower(:username)")
    Optional<UserEntity> findByUsername(@Param("username") String username);

    @Query("select u from UserEntity u where lower(u.email) = lower(:email)")
    Optional<UserEntity> findByEmail(@Param("email") String email);
}
```

**Verify:** Run `./gradlew test --tests "*UserRepositoryIntegrationTest"`.
**Expected result:** All 7 tests pass.

### P-5: `ExternalProjectRepository`

Commit message (DR-1): `feat(externalproject): add ExternalProjectRepository`

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-15 | Create `ExternalProjectRepositoryIntegrationTest` with the tests T-22 to T-26. | `src/test/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepositoryIntegrationTest.java` (NEW) | T-22 to T-26, AC-4, C-13 |
| S-16 | Create the repository interface `ExternalProjectRepository`. | `src/main/java/com/pereira_a/sky/externalproject/persistence/ExternalProjectRepository.java` (NEW) | AC-4, C-6 |

S-15 `ExternalProjectRepositoryIntegrationTest`, package `com.pereira_a.sky.externalproject.persistence`:

- Class annotations: the same as `UserRepositoryIntegrationTest`.
- Constructor injection with `@Autowired` on each parameter:
  - `ExternalProjectRepository externalProjectRepository`
  - `UserRepository userRepository`
  - `TestEntityManager entityManager`
- The tests create users with `userRepository.saveAndFlush(aUser()...build())`. A second user uses `withEmail("bob@example.com").withUsername("bob")`.
- Test cases:
  - T-22: save a project with `externalId` `"project-1"` for user A. A second `saveAndFlush` with the same `userId` and `externalId` throws `DataIntegrityViolationException`. The message contains `uk_tb_user_external_project_user_id_external_id`.
  - T-23: save a project with `externalId` `"project-1"` for user A and for user B. Both saved entities have a non-null `getId()`.
  - T-24: `saveAndFlush` of `anExternalProject().withUserId(Long.MAX_VALUE)` throws `DataIntegrityViolationException`. The message contains `fk_tb_user_external_project_tb_user`.
  - T-25: save projects `"b-project"`, `"c-project"` and `"a-project"` for user A, in this order. Save `"a-other"` for user B. Call `entityManager.clear()`. `findByUserIdOrderByExternalIdAsc(userA.getId())` returns external ids `"a-project"`, `"b-project"`, `"c-project"`, exactly in this order.
  - T-26: the delete sequence below.
- T-26 sequence:
  1. Save user A. Save two projects for user A with `saveAndFlush`. Keep the two project ids.
  2. Call `userRepository.delete(userA)`, then `userRepository.flush()`.
  3. Call `entityManager.clear()`.
  4. Assert that `externalProjectRepository.findById(...)` is empty for each project id.

S-16 `ExternalProjectRepository`, package `com.pereira_a.sky.externalproject.persistence`:

```java
public interface ExternalProjectRepository extends JpaRepository<ExternalProjectEntity, Long> {

    List<ExternalProjectEntity> findByUserIdOrderByExternalIdAsc(Long userId);

    Optional<ExternalProjectEntity> findByUserIdAndExternalId(Long userId, String externalId);
}
```

**Verify:** Run `./gradlew test --tests "*ExternalProjectRepositoryIntegrationTest"`.
**Expected result:** All 5 tests pass.

### P-6: Application startup and full build

No commit. This phase changes no files.

CAUTION: Docker must run. `spring-boot-docker-compose` starts the `postgres` service from `compose.yaml`.

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-17 | Run `timeout 180 ./gradlew bootRun`. Record the log lines for Flyway, Hibernate and `Started SkyApplication`. | none | AC-3, T-27 |

If the log shows `SchemaManagementException` or no `Started SkyApplication` line, stop. Fix the entity mapping in S-9 or S-12.

**Verify:** Run `./gradlew build`.
**Expected result:** Exit code 0. The S-17 log contains `Started SkyApplication` and no schema validation error.

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-2, S-3, S-4, P-6 verify | T-27, all tests |
| AC-2 | S-5, S-6, S-9, S-12 | T-1, T-2 |
| AC-3 | S-2, S-4, S-9, S-12, S-17 | T-27 |
| AC-4 | S-3, S-13, S-14, S-15, S-16 | T-15 to T-26 |
| AC-5 | S-7, S-8, S-9, S-10, S-11, S-12 | T-3 to T-14 |
| AC-6 | S-1, commit messages in DR-1 | none (process). `pear-pr` writes the PR and lists the two new dependencies under "Notes for reviewers". |

## Do not change

| Item | Reason |
|------|--------|
| `src/main/resources/db/migration/V1__create_user_table.sql`, `V2__create_user_external_project_table.sql` | C-12: the migrations are on `main`. The entities follow the schema. |
| Existing rules in `ArchitectureTest`, including their `allowEmptyShould(true)` | Out of scope (R-5). `common` and `api` are still empty. |
| `TestcontainersConfiguration.java`, `DatabaseMigrationIntegrationTest.java`, `TestCodeArchitectureTest.java` | The new tests use them as they are. |
| `testImplementation("org.springframework.boot:spring-boot-starter-test")` | RQ-1: the plan keeps it. |
| `lombok.config`, `gradle/wrapper/`, `docs/decisions/`, `docs/tasks/`, `AGENTS.md` | Off-limits paths in `AGENTS.md`. |
| `compose.yaml` | AC-3 uses it as it is. |

## Not planned

| Item | Reason |
|------|--------|
| Delete the `.gitkeep` files in the four `persistence` folders | The packages are not empty after this task. The task does not ask for it. |
| A test for `findByUserIdAndExternalId` | ADR-008 does not test derived methods without custom logic. No AC names it. |
| Remove `allowEmptyShould(true)` and the "(T01)" comments from the existing rules | R-5. A separate clean-up task can do it. |
| Translate `DataIntegrityViolationException` to domain exceptions | Out of scope in the task. A service task does it. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 1 | User approved the plan in chat: "Approved. I accept all the proposals for decisions". DR-1 and DR-2 are accepted as proposed. |
