package com.pereira_a.sky.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.UserFixtures;
import com.pereira_a.sky.user.persistence.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.ExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import({AuthenticationIntegrationTest.CallerTestController.class, TestcontainersConfiguration.class})
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
@ExtendWith(OutputCaptureExtension.class)
class AuthenticationIntegrationTest {

    private static final String CALLER_PATH = "/api/v1/test/caller";
    private static final String USERS_PATH = "/api/v1/users";
    private static final String USER_PASSWORD = "alice-password";
    private static final String USERNAME = "alice";

    private final RestTestClient client;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcClient jdbcClient;

    private String userPasswordHash;

    AuthenticationIntegrationTest(
            @Autowired RestTestClient client,
            @Autowired UserRepository userRepository,
            @Autowired PasswordEncoder passwordEncoder,
            @Autowired JdbcClient jdbcClient) {
        this.client = client;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcClient = jdbcClient;
    }

    @BeforeEach
    void setUp() {
        jdbcClient.sql("truncate table tb_user restart identity cascade").update();
        userPasswordHash = passwordEncoder.encode(USER_PASSWORD);
        userRepository.save(UserFixtures.aUser()
                .withUsername(USERNAME)
                .withPasswordHash(userPasswordHash)
                .build());
    }

    @Test
    void health_withoutCredentials_returns200WithoutDetails() {
        client.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo("UP")
                .jsonPath("$.components")
                .doesNotExist()
                .jsonPath("$.details")
                .doesNotExist();
    }

    @Test
    void apiRequest_withoutCredentials_returns401ProblemWithBasicChallenge() {
        client.get()
                .uri(CALLER_PATH)
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectHeader()
                .valueEquals(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"sky\"")
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo("about:blank")
                .jsonPath("$.title")
                .isEqualTo("Unauthorized")
                .jsonPath("$.status")
                .isEqualTo(401)
                .jsonPath("$.detail")
                .isEqualTo("Authentication is required to access this resource.")
                .jsonPath("$.instance")
                .isEqualTo(CALLER_PATH);
    }

    @Test
    void wrongPasswordAndUnknownUsername_returnIdentical401() {
        ExchangeResult wrongPassword = client.get()
                .uri(CALLER_PATH)
                .headers(headers -> headers.setBasicAuth(USERNAME, "wrong-password"))
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectBody()
                .returnResult();
        ExchangeResult unknownUsername = client.get()
                .uri(CALLER_PATH)
                .headers(headers -> headers.setBasicAuth("nobody", "wrong-password"))
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectBody()
                .returnResult();

        assertThat(wrongPassword.getResponseHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE))
                .isEqualTo(unknownUsername.getResponseHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE));
        assertThat(new String(wrongPassword.getResponseBodyContent(), StandardCharsets.UTF_8))
                .isEqualTo(new String(unknownUsername.getResponseBodyContent(), StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @ValueSource(strings = {"test-admin", "TEST-ADMIN", "Test-Admin"})
    void admin_withUsernameInAnyCase_passesAuthentication(String username) {
        client.get()
                .uri(CALLER_PATH)
                .headers(headers -> headers.setBasicAuth(username, AdminFixtures.PASSWORD))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.username")
                .isEqualTo(AdminFixtures.USERNAME)
                .jsonPath("$.admin")
                .isEqualTo(true);
    }

    @Test
    void storedUser_passesAuthentication() {
        client.get()
                .uri(CALLER_PATH)
                .headers(headers -> headers.setBasicAuth(USERNAME, USER_PASSWORD))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.username")
                .isEqualTo(USERNAME)
                .jsonPath("$.admin")
                .isEqualTo(false);
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST"})
    void regularUser_onAdminEndpoint_returns403Problem(String method) {
        client.method(HttpMethod.valueOf(method))
                .uri(USERS_PATH)
                .headers(headers -> headers.setBasicAuth(USERNAME, USER_PASSWORD))
                .exchange()
                .expectStatus()
                .isForbidden()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo("about:blank")
                .jsonPath("$.title")
                .isEqualTo("Forbidden")
                .jsonPath("$.status")
                .isEqualTo(403)
                .jsonPath("$.detail")
                .isEqualTo("You do not have permission to access this resource.")
                .jsonPath("$.instance")
                .isEqualTo(USERS_PATH);
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST"})
    void admin_onAdminEndpoint_passesAuthorization(String method) {
        ExchangeResult result = client.method(HttpMethod.valueOf(method))
                .uri(USERS_PATH)
                .headers(headers -> headers.setBasicAuth(AdminFixtures.USERNAME, AdminFixtures.PASSWORD))
                .exchange()
                .returnResult();

        assertThat(result.getStatus().value()).isNotIn(401, 403);
    }

    @Test
    void responses_doNotSetCookies() {
        ExchangeResult health = client.get().uri("/actuator/health").exchange().returnResult();
        ExchangeResult callerWithoutCredentials =
                client.get().uri(CALLER_PATH).exchange().returnResult();
        ExchangeResult callerAsAdmin = client.get()
                .uri(CALLER_PATH)
                .headers(headers -> headers.setBasicAuth(AdminFixtures.USERNAME, AdminFixtures.PASSWORD))
                .exchange()
                .returnResult();
        ExchangeResult usersAsAlice = client.get()
                .uri(USERS_PATH)
                .headers(headers -> headers.setBasicAuth(USERNAME, USER_PASSWORD))
                .exchange()
                .returnResult();

        assertThat(health.getResponseHeaders().containsHeader(HttpHeaders.SET_COOKIE))
                .isFalse();
        assertThat(callerWithoutCredentials.getResponseHeaders().containsHeader(HttpHeaders.SET_COOKIE))
                .isFalse();
        assertThat(callerAsAdmin.getResponseHeaders().containsHeader(HttpHeaders.SET_COOKIE))
                .isFalse();
        assertThat(usersAsAlice.getResponseHeaders().containsHeader(HttpHeaders.SET_COOKIE))
                .isFalse();
    }

    @Test
    void passwordEncoderBean_producesBcryptHashes() {
        String encoded = passwordEncoder.encode("any-password");

        assertThat(encoded).startsWith("{bcrypt}");
    }

    @Test
    void authentication_doesNotLogCredentials(CapturedOutput output) {
        client.get()
                .uri(CALLER_PATH)
                .headers(headers -> headers.setBasicAuth(AdminFixtures.USERNAME, AdminFixtures.PASSWORD))
                .exchange()
                .expectStatus()
                .isOk();
        client.get()
                .uri(CALLER_PATH)
                .headers(headers -> headers.setBasicAuth(USERNAME, USER_PASSWORD))
                .exchange()
                .expectStatus()
                .isOk();
        client.get()
                .uri(CALLER_PATH)
                .headers(headers -> headers.setBasicAuth(USERNAME, "wrong-password"))
                .exchange()
                .expectStatus()
                .isUnauthorized();

        String adminCredentials = Base64.getEncoder()
                .encodeToString(
                        (AdminFixtures.USERNAME + ":" + AdminFixtures.PASSWORD).getBytes(StandardCharsets.UTF_8));
        String userCredentials =
                Base64.getEncoder().encodeToString((USERNAME + ":" + USER_PASSWORD).getBytes(StandardCharsets.UTF_8));

        assertThat(output.getAll())
                .doesNotContain(AdminFixtures.PASSWORD)
                .doesNotContain(AdminFixtures.PASSWORD_HASH)
                .doesNotContain(USER_PASSWORD)
                .doesNotContain(userPasswordHash)
                .doesNotContain("wrong-password")
                .doesNotContain(adminCredentials)
                .doesNotContain(userCredentials);
    }

    @RestController
    static class CallerTestController {

        @GetMapping("/api/v1/test/caller")
        Caller caller(Caller caller) {
            return caller;
        }
    }
}
