## Description

Create the initial Flyway migrations for `tb_user` and `tb_user_external_project` on PostgreSQL 18, and the test container setup the application needs to start once a database is required. The schema follows the brief with the changes below. No entities, repositories or business code.


**Migrations**

- `src/main/resources/db/migration/V1__create_user_table.sql`
- `src/main/resources/db/migration/V2__create_user_external_project_table.sql`

**`tb_user`**

| Column          | Type           | Null     | Notes                                        |
| --------------- | -------------- | -------- | -------------------------------------------- |
| `id`            | `bigint`       | not null | `generated always as identity`, `pk_tb_user` |
| `email`         | `varchar(200)` | not null | unique, case-insensitive                     |
| `username`      | `varchar(50)`  | not null | unique, case-insensitive                     |
| `password_hash` | `varchar(255)` | not null |                                              |
| `name`          | `varchar(120)` | null     |                                              |
| `version`       | `bigint`       | not null | default `0`, for optimistic locking          |


- `uk_tb_user_email`: unique index on `lower(email)`.
- `uk_tb_user_username`: unique index on `lower(username)`.

**`tb_user_external_project`**

| Column | Type | Null | Notes |
| --- | --- | --- | --- |
| `id` | `bigint` | not null | `generated always as identity`, `pk_tb_user_external_project` |
| `user_id` | `bigint` | not null | FK to `tb_user(id)` |
| `external_id` | `varchar(200)` | not null | supplied by the user |
| `name` | `varchar(120)` | not null | |

- `fk_tb_user_external_project_tb_user`: `foreign key (user_id) references tb_user (id) on delete cascade`.
- `uk_tb_user_external_project_user_id_external_id`: `unique (user_id, external_id)`. Its index starts with `user_id`, so it also serves "list projects by user". No extra index.

**Both tables**

- `COMMENT ON` for every table and column, worded from the brief.

## Acceptance Criteria

Run on a clean clone with Docker running:

1. `./gradlew build` exits 0.
2. `ArchitectureTest` passes.
3. `./gradlew bootRun` starts the application locally against a containerized PostgreSQL 18 and the log shows both migrations applied.
4. The migrations match the column tables and constraint names above, checked in review.
5. No file under `src/main/java` is added or changed. Only the build, configuration, migrations and test setup change.
6. Branch `feature/T04`, Conventional Commits, draft PR with the template filled in, and the new dependencies listed under "Notes for reviewers".

## Dependencies

## Related ADRs

- [[ADR-003 - Database]]
- [[ADR-004 - Persistence and migrations]]
- [[ADR-005 - Identifiers]]

## Documentation

- [[Planned Tasks and ADR]]
- [[Sky - Java Developer Exercise.pdf]]
