---
task_id: T07
phase: pr
version: 1
based_on_verify_version: 1
status: complete
pr_url: https://github.com/pereira-a/sky-project/pull/5
pr_number: 5
state: draft
base: main
head: feature/T07
head_commit: 2a32282
created_at: 2026-12-21T18:58:28Z
model: claude-opus-5-5
---

# PR: T07 - Basic auth

## Conventions used

| Part | Source |
|------|--------|
| Title format | AGENTS.md |
| Description sections | repo PR template (`.github/pull_request_template.md`) |
| Labels | AGENTS.md (none) |
| Reviewers | AGENTS.md (none) |
| Base branch | AGENTS.md (`main`) |
| Draft policy | AGENTS.md (draft) |

## Pre-flight override

verify.md (GO) checked implement v1 at `b6da345`. After that, the owner added
`bf00647` (AGENTS.md), `4229f2c` (Javadoc, implement v2), `3c76253` (shorter
validation messages) and `2a32282` (spotless fix) during their review. The owner
told us to proceed without re-running pear-verify. The PR phase re-ran the gate on `2a32282`:
`spotlessCheck compileJava compileTestJava test --rerun-tasks` exited 0 with 99 tests,
0 failures. Running `bootRun` without the admin variables still fails and names both properties (AC-3).
The first rerun, on `3c76253`, failed `spotlessCheck`. The owner fixed it in `2a32282`.

## Title

`feat: add HTTP Basic authentication and roles (T07)`

## Description (as submitted)

## Summary

Adds stateless HTTP Basic authentication and role checks (ADR-006). The admin comes from environment variables. Regular users come from `tb_user`.

**Task file:** T07 - Basic auth

## Key changes

- **Security:** `SecurityConfiguration` with HTTP Basic, no sessions and BCrypt hashes. `/actuator/health` is open. `POST` and `GET /api/v1/users` need `ROLE_ADMIN`.
- **Errors:** `401` and `403` return `application/problem+json`.
- **Users:** `UserCredentialsService` looks up stored credentials for login.
- **Ownership:** `Caller` is a controller parameter for later ownership checks.
- **Config:** admin settings in `application.yml`. Local defaults (`sky` / `sky`) in `mise.toml`.
- **Tests:** `AuthenticationIntegrationTest` against Testcontainers, plus unit tests.

## How to verify

```bash
./gradlew test                                          # 99 tests pass
mise exec -- ./gradlew bootRun
curl -i localhost:8080/actuator/health                  # 200
curl -i localhost:8080/api/v1/users                     # 401 problem detail
curl -i -u sky:sky localhost:8080/api/v1/users          # not 401 or 403
```

## Related ADRs and tasks

- **ADRs:** ADR-006
- **Tasks:** depends on T05, T06

## Notes for reviewers

- **New dependencies:** `spring-boot-starter-security`, `spring-boot-starter-actuator`, `spring-boot-starter-security-test` (tests only).
- The `mise.toml` and test hashes are dev-only, not real credentials.

## Changelog

| Version | Change |
|---------|--------|
| 1 | PR opened (simplified description, per owner feedback) |
