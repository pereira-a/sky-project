---
task_id: T07
phase: plan
version: 2
based_on_ingest_version: 4
based_on_research_version: 3
status: complete
review: approved
phases: 5
steps: 35
decisions_for_review: 3
created_at: 2026-12-21T18:02:48Z
model: claude-opus-5-5
---

# Plan: T07 - Basic auth

## Summary

This plan adds stateless HTTP Basic authentication and role checks in a new package `com.pereira_a.sky.common.security`. It adds one class `UserCredentialsService` in `user.service`, the security and actuator dependencies, the admin settings and a `mise.toml` `[env]` section. It proves the behavior with unit tests and one `AuthenticationIntegrationTest`. The existing `ArchitectureTest` rules check the new classes, and the plan adds no rule.

## Approach

### Types without Spring Security

`Caller`, `AdminProperties` and `CredentialsLookup` are plain Java types in `common.security`. `CredentialsLookup` returns `Optional<CredentialsLookup.Credentials>`, a nested record with `username` and `passwordHash` (A-4, C-17). `AdminProperties` is a `@Validated` `@ConfigurationProperties` record, the same pattern as `ProblemProperties`. Both records override `toString()` and leave out the password hash (C-15).

### User feature

`UserCredentialsService` in `user.service` implements `CredentialsLookup` on top of `UserRepository.findByUsername` in a read-only transaction (C-11, C-18). The dependency goes from `user` to `common` only. This keeps `commonDoesNotDependOnFeatures` and `noCyclesBetweenSlices` green (C-12, C-13, R-7).

### Security configuration

`SecurityConfiguration` is the only Spring bean source in `common.security`. It declares the `SecurityFilterChain`, the `PasswordEncoder` and the `UserDetailsService` (C-1, C-2, C-4, C-7). `SkyUserDetailsService`, `ProblemAuthenticationEntryPoint` and `ProblemAccessDeniedHandler` are plain classes that `SecurityConfiguration` creates. Thus a `@WebMvcTest` slice needs only three imports and one mock bean (R-2). The entry point and the denied handler write `about:blank` problem details with `ProblemDetailResponseWriter` from T06 (A-1, C-5, C-6). A generic detail text makes the `401` for a wrong password equal to the `401` for an unknown username (C-5).

`SecurityConfiguration` has `@EnableWebSecurity`. Thus `HttpSecurity` exists also in a web slice. The project `UserDetailsService` bean stops the Spring Boot default user, so Spring Boot does not log a generated password (R-3, C-15).

### Caller resolver

`CallerArgumentResolver` reads `NativeWebRequest.getUserPrincipal()`. Spring Security wraps the request, so the principal is the `Authentication`. `admin` is true when the authorities contain `ROLE_ADMIN` (C-3, C-10). `CallerWebMvcConfiguration` registers the resolver. A request without a principal gets an `IllegalStateException`, because only `/actuator/health/**` is open and it has no `Caller` parameter.

### Settings and startup failure

`application.yml` reads `${SKY_ADMIN_USERNAME:}` and `${SKY_ADMIN_PASSWORD_HASH:}` with an empty default. A missing variable gives an empty value, and Bean Validation stops the startup. The failure report names `sky.security.admin.username` or `sky.security.admin.password-hash` (C-8, R-4, DR-2). Actuator exposes only `health` with `show-details: never`.

### Tests

Test admin values come from `AdminFixtures` through `@TestPropertySource`, and `application.yml` stays as it is (A-2, C-19, DR-1). `AuthenticationIntegrationTest` truncates `tb_user` before each test and stores a user with a real `{bcrypt}` hash from the `PasswordEncoder` bean (R-5, R-6). A test controller at `/api/v1/test/caller` returns the `Caller`, so a success gives `200` and proves the resolver. `OutputCaptureExtension` captures the log output for AC-7. The existing Spring tests get the admin properties and credentials (R-1, R-2).

### Delivery

Each phase ends with one Conventional Commit, for example `feat(security): T07 P-1 add caller and admin properties`. This follows the T06 history. The pull request is the work of `pear-pr` (AC-9, C-24).

Constraints honored: C-1, C-2, C-3, C-4, C-5, C-6, C-7, C-8, C-9, C-10, C-11, C-12, C-13, C-14, C-15, C-16, C-17, C-18, C-19, C-20, C-21, C-22, C-23, C-24, C-25.

## Alternatives considered

| Alternative | Reason not chosen |
|-------------|-------------------|
| `${SKY_ADMIN_USERNAME}` without a default value | The Spring Boot binder can keep an unresolved placeholder as literal text. Then `@NotBlank` passes and the startup does not fail for the username (R-4). |
| `@Component` on `SkyUserDetailsService`, the entry point and the denied handler | `@WebMvcTest` does not scan these types. Each slice test then needs more imports. |
| `SecurityContextHolder` in `CallerArgumentResolver` | `getUserPrincipal()` gives the same `Authentication` without static state. The unit test then needs no context cleanup. |
| `src/test/resources/application.yml` with admin values | This file shadows the main `application.yml`. The task forbids this. |
| `@DynamicPropertySource` that encodes the test password at run time | Each test class then gets its own context cache key. ADR-008 wants one shared context configuration for integration tests. |
| Logback `ListAppender` for AC-7 | `OutputCaptureExtension` is part of `spring-boot-test` and needs no appender setup. |
| Only unit tests for `CallerArgumentResolver` | No test then proves that `CallerWebMvcConfiguration` registers the resolver. |

## Decisions for review

| ID   | Decision | Proposal | Reason |
|------|----------|----------|--------|
| DR-1 | Test admin values | Commit a test-only `{bcrypt}` hash of `test-admin-password` as a constant in `AdminFixtures`. | `@TestPropertySource` needs compile-time constants. The value is test data, not a real credential. `AGENTS.md` says "never commit credentials". |
| DR-2 | Startup failure output for a bad hash | Accept that the Spring Boot failure report shows the rejected value when the hash has no `{id}` prefix. | This occurs only at startup with a wrong configuration. A custom check without Bean Validation conflicts with "validated `@ConfigurationProperties` record". AC-7 asks for no hash in log lines. |
| DR-3 | Closed in v2. The owner overruled the new `ArchitectureTest` rule. | No new rule. | Owner feedback: "DR-3: Im overrulling this spec, no need to make changes to the Architecture rules." Ingest v4 changed AC-2 to match. |
| DR-4 | Plan size | Continue with one task of 35 steps. | The dependency change breaks the existing tests until the security configuration exists. A split gives a task that does not build. |

## Test plan

Paths start at `src/test/java/com/pereira_a/sky/`.

| ID   | Test | Location | Type | Proves |
|------|------|----------|------|--------|
| T-1  | `canAccess_asAdmin_returnsTrueForAnotherUser` | `common/security/CallerTest.java` (NEW) | unit | AC-5 |
| T-2  | `canAccess_withSameUsernameInOtherCase_returnsTrue` | `common/security/CallerTest.java` (NEW) | unit | AC-5 |
| T-3  | `canAccess_withAnotherUsername_returnsFalse` | `common/security/CallerTest.java` (NEW) | unit | AC-5 |
| T-4  | `validate_withValidValues_hasNoViolations` | `common/security/AdminPropertiesTest.java` (NEW) | unit | AC-3, AC-5 |
| T-5  | `validate_withMissingUsername_rejectsUsername`: `@ParameterizedTest` with `@NullAndEmptySource` and `@ValueSource(strings = " ")` | `common/security/AdminPropertiesTest.java` (NEW) | unit | AC-3, AC-5 |
| T-6  | `validate_withMissingPasswordHash_rejectsPasswordHash`: same sources as T-5 | `common/security/AdminPropertiesTest.java` (NEW) | unit | AC-3, AC-5 |
| T-7  | `validate_withHashWithoutIdPrefix_rejectsPasswordHash`: `@ValueSource(strings = {"$2a$10$abc", "plain-text"})` | `common/security/AdminPropertiesTest.java` (NEW) | unit | AC-5 |
| T-8  | `toString_doesNotContainPasswordHash` | `common/security/AdminPropertiesTest.java` (NEW) | unit | AC-7 |
| T-9  | `credentialsToString_doesNotContainPasswordHash` | `common/security/CredentialsLookupTest.java` (NEW) | unit | AC-7 |
| T-10 | `findByUsername_withStoredUser_returnsStoredHash` | `user/service/UserCredentialsServiceTest.java` (NEW) | unit | AC-5 |
| T-11 | `findByUsername_withUnknownUsername_returnsEmpty` | `user/service/UserCredentialsServiceTest.java` (NEW) | unit | AC-5 |
| T-12 | `loadUserByUsername_withAdminUsername_returnsAdminWithRoleAdmin` | `common/security/SkyUserDetailsServiceTest.java` (NEW) | unit | AC-5 |
| T-13 | `loadUserByUsername_withAdminUsernameInOtherCase_returnsAdmin` | `common/security/SkyUserDetailsServiceTest.java` (NEW) | unit | AC-5 |
| T-14 | `loadUserByUsername_withStoredUsername_returnsUserWithRoleUser` | `common/security/SkyUserDetailsServiceTest.java` (NEW) | unit | AC-5 |
| T-15 | `loadUserByUsername_withUnknownUsername_throwsUsernameNotFoundException` | `common/security/SkyUserDetailsServiceTest.java` (NEW) | unit | AC-5 |
| T-16 | `supportsParameter_withCallerParameter_returnsTrue` | `common/security/CallerArgumentResolverTest.java` (NEW) | unit | C-10 |
| T-17 | `supportsParameter_withOtherParameter_returnsFalse` | `common/security/CallerArgumentResolverTest.java` (NEW) | unit | C-10 |
| T-18 | `resolveArgument_withAdminRole_returnsAdminCaller` | `common/security/CallerArgumentResolverTest.java` (NEW) | unit | C-3, C-10 |
| T-19 | `resolveArgument_withUserRole_returnsRegularCaller` | `common/security/CallerArgumentResolverTest.java` (NEW) | unit | C-10 |
| T-20 | `resolveArgument_withoutPrincipal_throwsIllegalStateException` | `common/security/CallerArgumentResolverTest.java` (NEW) | unit | C-10 |
| T-21 | `health_withoutCredentials_returns200WithoutDetails` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-22 | `apiRequest_withoutCredentials_returns401ProblemWithBasicChallenge` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-23 | `wrongPasswordAndUnknownUsername_returnIdentical401` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-24 | `admin_withUsernameInAnyCase_passesAuthentication`: `@ValueSource(strings = {"test-admin", "TEST-ADMIN", "Test-Admin"})` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-25 | `storedUser_passesAuthentication` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-26 | `regularUser_onAdminEndpoint_returns403Problem`: `@ValueSource(strings = {"GET", "POST"})` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-27 | `admin_onAdminEndpoint_passesAuthorization`: `@ValueSource(strings = {"GET", "POST"})` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-28 | `responses_doNotSetCookies` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-4 |
| T-29 | `passwordEncoderBean_producesBcryptHashes` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-6 |
| T-30 | `authentication_doesNotLogCredentials` | `common/security/AuthenticationIntegrationTest.java` (NEW) | integration | AC-7 |
| T-31 | `handlesRequestOnVirtualThread`, changed to send admin credentials | `SkyApplicationIntegrationTest.java` | integration | AC-1 |
| T-32 | All existing tests, with the security configuration in the slice | `common/error/GlobalExceptionHandlerTest.java` | slice | AC-1 |
| T-33 | All existing tests, with admin properties | `DatabaseMigrationIntegrationTest.java` | integration | AC-1 |
| T-34 | Removed in v2 (owner overruled DR-3). | none | none | none |
| T-35 | Startup check: `./gradlew bootRun` with both variables, then without each variable | manual, output in `implement.md` | manual | AC-3 |
| T-36 | Scope check: `git diff --name-only main -- src/main build.gradle.kts` | manual, output in `implement.md` | review | AC-8 |
| T-37 | All existing rules, unchanged, against the new classes | `ArchitectureTest.java` | architecture | AC-2 |

### Assertions for the integration tests

| ID   | Request | Expected result |
|------|---------|-----------------|
| T-21 | `GET /actuator/health`, no credentials | `200`. `$.status` is `UP`. `$.components` and `$.details` do not exist. |
| T-22 | `GET /api/v1/test/caller`, no credentials | `401`. Header `WWW-Authenticate` is `Basic realm="sky"`. Content type `application/problem+json`. Body: `type` `about:blank`, `title` `Unauthorized`, `status` `401`, `detail` `Authentication is required to access this resource.`, `instance` `/api/v1/test/caller`. |
| T-23 | `GET /api/v1/test/caller` as `alice` with `wrong-password`, then as `nobody` with `wrong-password` | Both `401`. The `WWW-Authenticate` values are equal. The body strings are equal. |
| T-24 | `GET /api/v1/test/caller` as the parameter username with `AdminFixtures.PASSWORD` | `200`. `$.username` is `test-admin`. `$.admin` is `true`. |
| T-25 | `GET /api/v1/test/caller` as `alice` with `alice-password` | `200`. `$.username` is `alice`. `$.admin` is `false`. |
| T-26 | Parameter method on `/api/v1/users` as `alice` with `alice-password` | `403`. Content type `application/problem+json`. Body: `type` `about:blank`, `title` `Forbidden`, `status` `403`, `detail` `You do not have permission to access this resource.`, `instance` `/api/v1/users`. |
| T-27 | Parameter method on `/api/v1/users` as the admin | The status is not `401` and not `403`. |
| T-28 | Four requests: health without credentials, caller without credentials, caller as admin, users as `alice` | No response has the header `Set-Cookie`. Write four statements. Do not use a loop. |
| T-29 | `passwordEncoder.encode("any-password")` | The result starts with `{bcrypt}`. |
| T-30 | Caller as admin, caller as `alice`, caller as `alice` with `wrong-password`. The test takes a `CapturedOutput` parameter. | The output does not contain `AdminFixtures.PASSWORD`, `AdminFixtures.PASSWORD_HASH`, `alice-password`, the stored hash of `alice`, `wrong-password`, or the Base64 values of `test-admin:test-admin-password` and `alice:alice-password`. |

## Phases and steps

All main paths start at `src/main/java/com/pereira_a/sky/`. All test paths start at `src/test/java/com/pereira_a/sky/`.

### P-1: Shared security types without Spring Security

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-1 | Create the branch `feature/T07` from `main`. | none | AC-9 |
| S-2 | Create `CallerTest` with the tests T-1 to T-3. | `common/security/CallerTest.java` (NEW) | T-1, T-2, T-3 |
| S-3 | Create the record `Caller` as the P-1 details show. | `common/security/Caller.java` (NEW) | AC-5, C-3, C-10 |
| S-4 | Create `AdminPropertiesTest` with the tests T-4 to T-8. Use `Validation.buildDefaultValidatorFactory()` without Spring. | `common/security/AdminPropertiesTest.java` (NEW) | T-4 to T-8, C-20 |
| S-5 | Create the record `AdminProperties` as the P-1 details show. | `common/security/AdminProperties.java` (NEW) | AC-3, AC-5, C-8, C-15 |
| S-6 | Create `CredentialsLookupTest` with the test T-9. | `common/security/CredentialsLookupTest.java` (NEW) | T-9 |
| S-7 | Create the interface `CredentialsLookup` as the P-1 details show. | `common/security/CredentialsLookup.java` (NEW) | AC-5, C-10, C-15, C-17 |

**P-1 details:**

```java
// Caller.java
public record Caller(String username, boolean admin) {
    public boolean canAccess(String username) {
        return admin || this.username.equalsIgnoreCase(username);
    }
}

// AdminProperties.java
@Validated
@ConfigurationProperties(prefix = "sky.security.admin")
public record AdminProperties(
        @NotBlank(message = "must be set with the SKY_ADMIN_USERNAME environment variable") String username,
        @NotBlank(message = "must be set with the SKY_ADMIN_PASSWORD_HASH environment variable")
        @Pattern(regexp = "^\\{[^{}]+\\}.+$", message = "must start with an encoder id, for example \\{bcrypt\\}")
        String passwordHash) {
    @Override
    public String toString() {
        return "AdminProperties{username=" + username + "}";
    }
}

// CredentialsLookup.java
public interface CredentialsLookup {
    Optional<Credentials> findByUsername(String username);

    record Credentials(String username, String passwordHash) {
        @Override
        public String toString() {
            return "Credentials{username=" + username + "}";
        }
    }
}
```

The backslashes in the `@Pattern` message stop Bean Validation from reading `{bcrypt}` as a message parameter. T-5 to T-7 assert the property path of the violation: `username` or `passwordHash`.

**Verify:** Run `./gradlew test --tests "*CallerTest" --tests "*AdminPropertiesTest" --tests "*CredentialsLookupTest"`.
**Expected result:** All tests pass. Commit the phase.

### P-2: Credentials lookup in the user feature

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-8 | Create `UserCredentialsServiceTest` with the tests T-10 and T-11. Mock `UserRepository` with `MockitoExtension`. | `user/service/UserCredentialsServiceTest.java` (NEW) | T-10, T-11, C-20 |
| S-9 | Create the class `UserCredentialsService` as the P-2 details show. | `user/service/UserCredentialsService.java` (NEW) | AC-5, C-11, C-16, C-18 |

**P-2 details:**

```java
@Service
@RequiredArgsConstructor
public class UserCredentialsService implements CredentialsLookup {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Credentials> findByUsername(String username) {
        return userRepository
                .findByUsername(username)
                .map(user -> new Credentials(user.getUsername(), user.getPasswordHash()));
    }
}
```

`@Transactional` is `org.springframework.transaction.annotation.Transactional`. T-10 builds the stored user with `UserFixtures.aUser()`. The test creates `UserCredentialsService` with its constructor in a `@BeforeEach` method.

**Verify:** Run `./gradlew test --tests "*UserCredentialsServiceTest"`.
**Expected result:** All tests pass. Commit the phase.

### P-3: Dependencies and integration tests

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-10 | Add the three dependencies from the P-3 details to the `dependencies` block. | `build.gradle.kts` | AC-1, C-24 |
| S-11 | Run `./gradlew compileJava` to download the new dependencies. | none | AC-1 |
| S-12 | Generate a `{bcrypt}` hash of `test-admin-password` with the `jshell` command in the P-3 details. | none | DR-1 |
| S-13 | Create `AdminFixtures` with the constants in the P-3 details. | `fixtures/AdminFixtures.java` (NEW) | C-19, DR-1 |
| S-14 | Create `AuthenticationIntegrationTest` with the class setup in the P-3 details. | `common/security/AuthenticationIntegrationTest.java` (NEW) | AC-4, C-19, C-21 |
| S-15 | Add the tests T-21 to T-30 to `AuthenticationIntegrationTest`. Use the assertions table in the test plan. | `common/security/AuthenticationIntegrationTest.java` (NEW) | T-21 to T-30 |
| S-16 | Add `@TestPropertySource` with the two `AdminFixtures` properties to `DatabaseMigrationIntegrationTest`. | `DatabaseMigrationIntegrationTest.java` | T-33, R-1 |
| S-17 | Add `@TestPropertySource` with the two `AdminFixtures` properties to `SkyApplicationIntegrationTest`. | `SkyApplicationIntegrationTest.java` | T-31, R-1 |
| S-18 | In `handlesRequestOnVirtualThread`, send Basic credentials `AdminFixtures.USERNAME` and `AdminFixtures.PASSWORD`. | `SkyApplicationIntegrationTest.java` | T-31, R-1 |

**P-3 details:**

Dependencies:

```kotlin
implementation("org.springframework.boot:spring-boot-starter-security")
implementation("org.springframework.boot:spring-boot-starter-actuator")
testImplementation("org.springframework.boot:spring-boot-starter-security-test")
```

Hash command. Replace `<password>` with the password to encode:

```bash
CP=$(find ~/.gradle/caches/modules-2/files-2.1/org.springframework.security/spring-security-crypto \
          ~/.gradle/caches/modules-2/files-2.1/commons-logging \
          -name '*.jar' ! -name '*sources*' 2>/dev/null | paste -sd:)
echo 'System.out.println(org.springframework.security.crypto.factory.PasswordEncoderFactories.createDelegatingPasswordEncoder().encode("<password>"))' \
  | jshell -q --class-path "$CP"
```

If `jshell` reports a missing class, add the jar with that class from `~/.gradle/caches/modules-2/files-2.1` to `CP`. The output must start with `{bcrypt}$2a$10$`.

`AdminFixtures` constants:

| Constant | Value |
|----------|-------|
| `USERNAME` | `"test-admin"` |
| `PASSWORD` | `"test-admin-password"` |
| `PASSWORD_HASH` | The hash from S-12 |
| `USERNAME_PROPERTY` | `"sky.security.admin.username=" + USERNAME` |
| `PASSWORD_HASH_PROPERTY` | `"sky.security.admin.password-hash=" + PASSWORD_HASH` |

`AdminFixtures` is `public final` and has a `private` constructor, as `UserFixtures` has.

`AuthenticationIntegrationTest` class setup:

- Annotations: `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)`, `@AutoConfigureRestTestClient`, `@Import({AuthenticationIntegrationTest.CallerTestController.class, TestcontainersConfiguration.class})`, `@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})`, `@ExtendWith(OutputCaptureExtension.class)`.
- Constructor with `@Autowired` parameters: `RestTestClient`, `UserRepository`, `PasswordEncoder`, `JdbcClient`.
- Constants: `CALLER_PATH = "/api/v1/test/caller"`, `USERS_PATH = "/api/v1/users"`, `USER_PASSWORD = "alice-password"`.
- `@BeforeEach`: run `truncate table tb_user restart identity cascade` with `JdbcClient`.
- `@BeforeEach`: save `UserFixtures.aUser().withPasswordHash(passwordEncoder.encode(USER_PASSWORD)).build()`. Keep the hash in the field `userPasswordHash`.
- Nested `@RestController static class CallerTestController` with `@GetMapping("/api/v1/test/caller") Caller caller(Caller caller)`. The method returns its parameter.
- Send credentials with `headers(headers -> headers.setBasicAuth(username, password))`.

CAUTION: `AuthenticationIntegrationTest`, `SkyApplicationIntegrationTest` and `DatabaseMigrationIntegrationTest` fail until P-4 is complete.

**Verify:** Run `./gradlew compileJava compileTestJava`. Do not run the tests in this phase.
**Expected result:** The command exits 0. Commit the phase.

### P-4: Security configuration

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-19 | Create `SkyUserDetailsServiceTest` with the tests T-12 to T-15. Mock `CredentialsLookup` with `MockitoExtension`. | `common/security/SkyUserDetailsServiceTest.java` (NEW) | T-12 to T-15, C-20 |
| S-20 | Create the class `SkyUserDetailsService` as the P-4 details show. | `common/security/SkyUserDetailsService.java` (NEW) | AC-5, C-3, C-9 |
| S-21 | Create `CallerArgumentResolverTest` with the tests T-16 to T-20. | `common/security/CallerArgumentResolverTest.java` (NEW) | T-16 to T-20 |
| S-22 | Create the class `CallerArgumentResolver` as the P-4 details show. | `common/security/CallerArgumentResolver.java` (NEW) | C-3, C-10 |
| S-23 | Create the class `CallerWebMvcConfiguration` as the P-4 details show. | `common/security/CallerWebMvcConfiguration.java` (NEW) | C-10 |
| S-24 | Create the class `ProblemAuthenticationEntryPoint` as the P-4 details show. | `common/security/ProblemAuthenticationEntryPoint.java` (NEW) | AC-4, C-5, C-6 |
| S-25 | Create the class `ProblemAccessDeniedHandler` as the P-4 details show. | `common/security/ProblemAccessDeniedHandler.java` (NEW) | AC-4, C-2, C-6 |
| S-26 | Create the class `SecurityConfiguration` as the P-4 details show. | `common/security/SecurityConfiguration.java` (NEW) | AC-4, AC-6, C-1, C-2, C-4, C-7, C-14 |
| S-27 | Add the key `sky.security.admin` from the P-4 details to `application.yml`. | `src/main/resources/application.yml` | AC-3, C-8 |
| S-28 | Add the key `management` from the P-4 details to `application.yml`. | `src/main/resources/application.yml` | AC-4 |
| S-29 | Change the class annotations of `GlobalExceptionHandlerTest` as the P-4 details show. | `common/error/GlobalExceptionHandlerTest.java` | T-32, R-2 |

**P-4 details:**

```java
// SkyUserDetailsService.java: no stereotype annotation
@RequiredArgsConstructor
public class SkyUserDetailsService implements UserDetailsService {
    private final AdminProperties adminProperties;
    private final CredentialsLookup credentialsLookup;

    @Override
    public UserDetails loadUserByUsername(String username) {
        if (adminProperties.username().equalsIgnoreCase(username)) {
            return User.withUsername(adminProperties.username())
                    .password(adminProperties.passwordHash())
                    .roles("ADMIN")
                    .build();
        }
        return credentialsLookup
                .findByUsername(username)
                .map(credentials -> User.withUsername(credentials.username())
                        .password(credentials.passwordHash())
                        .roles("USER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Bad credentials"));
    }
}

// CallerArgumentResolver.java: no stereotype annotation
public class CallerArgumentResolver implements HandlerMethodArgumentResolver {
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return Caller.class.equals(parameter.getParameterType());
    }

    @Override
    public Caller resolveArgument(
            MethodParameter parameter,
            @Nullable ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            @Nullable WebDataBinderFactory binderFactory) {
        if (!(webRequest.getUserPrincipal() instanceof Authentication authentication)) {
            throw new IllegalStateException("No authenticated caller for this request.");
        }
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        return new Caller(authentication.getName(), admin);
    }
}

// CallerWebMvcConfiguration.java
@Configuration(proxyBeanMethods = false)
public class CallerWebMvcConfiguration implements WebMvcConfigurer {
    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new CallerArgumentResolver());
    }
}

// ProblemAuthenticationEntryPoint.java: no stereotype annotation
@RequiredArgsConstructor
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {
    static final String DETAIL = "Authentication is required to access this resource.";
    private final ProblemDetailResponseWriter problemDetailResponseWriter;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"sky\"");
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, DETAIL);
        problemDetail.setTitle(HttpStatus.UNAUTHORIZED.getReasonPhrase());
        problemDetailResponseWriter.write(request, response, problemDetail);
    }
}

// ProblemAccessDeniedHandler.java: no stereotype annotation
@RequiredArgsConstructor
public class ProblemAccessDeniedHandler implements AccessDeniedHandler {
    static final String DETAIL = "You do not have permission to access this resource.";
    private final ProblemDetailResponseWriter problemDetailResponseWriter;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, DETAIL);
        problemDetail.setTitle(HttpStatus.FORBIDDEN.getReasonPhrase());
        problemDetailResponseWriter.write(request, response, problemDetail);
    }
}

// SecurityConfiguration.java
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableConfigurationProperties(AdminProperties.class)
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ProblemDetailResponseWriter problemDetailResponseWriter)
            throws Exception {
        ProblemAuthenticationEntryPoint entryPoint = new ProblemAuthenticationEntryPoint(problemDetailResponseWriter);
        ProblemAccessDeniedHandler accessDeniedHandler = new ProblemAccessDeniedHandler(problemDetailResponseWriter);
        http.authorizeHttpRequests(requests -> requests
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/users").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/users").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .httpBasic(basic -> basic.authenticationEntryPoint(entryPoint))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(AdminProperties adminProperties, CredentialsLookup credentialsLookup) {
        return new SkyUserDetailsService(adminProperties, credentialsLookup);
    }
}
```

`@Nullable` is `org.jspecify.annotations.Nullable` (rule `onlyJSpecifyNullable`). The configuration has no `cors(...)` call (C-4).

`application.yml` additions:

```yaml
sky:
  security:
    admin:
      username: ${SKY_ADMIN_USERNAME:}
      password-hash: ${SKY_ADMIN_PASSWORD_HASH:}

management:
  endpoints:
    web:
      exposure:
        include: health
  endpoint:
    health:
      show-details: never
```

Put `security` under the existing `sky` key, beside `problems`. Put `management` at the top level.

`GlobalExceptionHandlerTest` class annotations:

- `@WebMvcTest`, unchanged.
- `@Import({GlobalExceptionHandlerTest.TestErrorController.class, SecurityConfiguration.class, ProblemDetailResponseWriter.class})`.
- `@MockitoBean(types = CredentialsLookup.class)` on the class, not on a field.
- `@WithMockUser` on the class.
- `@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})`.

CAUTION: If `GlobalExceptionHandlerTest` fails with `401` or a missing bean, stop and report the error. Do not use `addFilters = false`.

**Verify:** Run `./gradlew test`.
**Expected result:** All tests pass, including T-21 to T-33. Commit the phase.

### P-5: Architecture check, local tooling and gate

| Step | Instruction | Files | Serves |
|------|-------------|-------|--------|
| S-30 | Removed in v2. Do not change `ArchitectureTest` (owner feedback on DR-3). | none | none |
| S-36 | Run `./gradlew test --tests "*ArchitectureTest"`. Make sure that all existing rules pass. Do not change the rules. | none | AC-2, T-37, C-12, C-13 |
| S-31 | Generate a `{bcrypt}` hash of `sky` with the `jshell` command from the P-3 details. | none | AC-3 |
| S-32 | Add the `[env]` section from the P-5 details to `mise.toml`. | `mise.toml` | AC-3, R-9 |
| S-33 | Run `mise env`. Make sure that `SKY_ADMIN_PASSWORD_HASH` is equal to the hash from S-31. | none | AC-3 |
| S-34 | Do the startup check T-35 with the commands in the P-5 details. Record the result in `implement.md`. | none | AC-3, T-35 |
| S-35 | Do the scope check T-36. Record the result in `implement.md`. | none | AC-8, T-36 |

**P-5 details:**

If S-36 fails, fix the new production class. Do not change or suppress the rule.

`mise.toml` addition:

```toml
[env]
# Local development only. The admin password is "sky".
SKY_ADMIN_USERNAME = "sky"
SKY_ADMIN_PASSWORD_HASH = '<hash from S-31>'
```

Startup check commands. Docker must run. Replace `<hash>` with the hash from S-31:

1. `SKY_ADMIN_USERNAME=sky SKY_ADMIN_PASSWORD_HASH='<hash>' timeout 180 ./gradlew bootRun --no-daemon`. The output contains `Started SkyApplication`.
2. `env -u SKY_ADMIN_USERNAME SKY_ADMIN_PASSWORD_HASH='<hash>' ./gradlew bootRun --no-daemon`. The startup fails. The output contains `sky.security.admin.username`.
3. `env -u SKY_ADMIN_PASSWORD_HASH SKY_ADMIN_USERNAME=sky ./gradlew bootRun --no-daemon`. The startup fails. The output contains `sky.security.admin.password-hash`.

If check 2 or 3 does not name the property, stop and report the output.

Scope check: run `git diff --name-only main -- src/main build.gradle.kts`. The list contains only these paths:

- `build.gradle.kts`
- `src/main/resources/application.yml`
- `src/main/java/com/pereira_a/sky/common/security/` files
- `src/main/java/com/pereira_a/sky/user/service/UserCredentialsService.java`

**Verify:** Run `./gradlew spotlessApply compileJava compileTestJava test`, then `./gradlew build`.
**Expected result:** Both commands exit 0. Commit the phase.

## Traceability

| AC   | Steps | Tests |
|------|-------|-------|
| AC-1 | S-10, S-11, S-16, S-17, S-18, S-29 | T-31, T-32, T-33, P-5 gate |
| AC-2 | S-36 | T-37 |
| AC-3 | S-5, S-27, S-31, S-32, S-33, S-34 | T-4, T-5, T-6, T-35 |
| AC-4 | S-14, S-15, S-22, S-23, S-24, S-25, S-26, S-28 | T-21 to T-28 |
| AC-5 | S-2 to S-9, S-19, S-20 | T-1 to T-7, T-10 to T-15 |
| AC-6 | S-26 | T-29 |
| AC-7 | S-5, S-7, S-20, S-24, S-25, S-26 | T-8, T-9, T-30 |
| AC-8 | S-35 | T-36 |
| AC-9 | S-1, one commit for each phase. `pear-pr` opens the draft PR. | none |

## Human actions

The owner makes these changes. Agents do not edit `AGENTS.md` (research RQ-1).

| ID   | File | Suggested change | Reason |
|------|------|------------------|--------|
| HA-1 | `AGENTS.md:114` | Replace "Every endpoint except user creation and the health endpoint requires authentication." with "Every endpoint except the health endpoint requires authentication. `POST /api/v1/users` and `GET /api/v1/users` also require the admin role (ADR-006)." | ADR-006 (`:14`, `:81-82`) makes only health public. User creation and the user list need `ROLE_ADMIN`. |

## Do not change

| Item | Reason |
|------|--------|
| `src/main/resources/db/migration/V1__create_user_table.sql`, `V2__create_user_external_project_table.sql` | Applied schema history (`AGENTS.md` off-limits). |
| `UserEntity`, `UserRepository` | AC-8 allows only the `CredentialsLookup` implementation in the user feature. |
| `GlobalExceptionHandler`, `ProblemDetailResponseWriter`, `ProblemProperties` | T06 output. The plan uses these classes as they are (AC-8). |
| `docs/api/problems.md` | `401` and `403` use `about:blank`. The catalogue is for domain errors (A-1). |
| `.sdkmanrc` | The owner limits local tooling to mise (ingest Q-1). |
| `ArchitectureTest.java` | AC-2 (ingest v4) and owner feedback on DR-3: no rule changes. |
| `UserFixtures` | Tests set a real hash with `withPasswordHash`. |
| `AGENTS.md`, `lombok.config`, `docs/decisions/`, `docs/tasks/`, `gradle/wrapper/` | Off-limits paths (C-25). |

## Not planned

| Item | Reason |
|------|--------|
| The `SKY_ADMIN_*` variables in the `AGENTS.md` "Environment variables: TBD" line | `AGENTS.md` is owner-only. The owner can add this with HA-1. |
| Rules for `/error` dispatches in the filter chain (R-8) | The task does not ask for it. `GlobalExceptionHandler` handles all MVC errors, and the entry point writes `401` without a dispatch. |
| Unit tests for `ProblemAuthenticationEntryPoint` and `ProblemAccessDeniedHandler` | T-22, T-23 and T-26 assert the full status and body through real HTTP. |
| JaCoCo coverage floor (research RQ-3) | Outside T07 scope. |
| A test that keeps `service` and `persistence` free of Spring Security types (research R-10) | The owner overruled the rule (DR-3). Code review checks ADR-006:96. |

## Changelog

| Version | Change |
|---------|--------|
| 1 | Initial plan |
| 2 | Re-based on ingest v4 and research v3. Applied owner feedback: "DR-3: Im overrulling this spec, no need to make changes to the Architecture rules." Removed S-30 and T-34 (IDs kept). Added S-36 and T-37 to cover AC-2 with the existing rules. Closed DR-3. Removed the rule code from the P-5 details. Updated the Summary, the P-5 title, Traceability, "Do not change" and "Not planned" (R-10). No other changes. |
| 2 | Owner approved the plan in chat ("approved"). Set `review: approved`. Accepted the proposals for DR-1, DR-2 and DR-4. No other changes. |
