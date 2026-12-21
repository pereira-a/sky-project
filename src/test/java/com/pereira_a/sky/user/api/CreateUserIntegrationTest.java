package com.pereira_a.sky.user.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.CreateUserRequestFixtures;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
class CreateUserIntegrationTest {

    private static final String USERS_PATH = "/api/v1/users";
    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";
    private static final String DEFAULT_PASSWORD = "correct-horse-battery";

    private final RestTestClient client;
    private final JdbcClient jdbcClient;

    CreateUserIntegrationTest(@Autowired RestTestClient client, @Autowired JdbcClient jdbcClient) {
        this.client = client;
        this.jdbcClient = jdbcClient;
    }

    @BeforeEach
    void setUp() {
        jdbcClient.sql("truncate table tb_user restart identity cascade").update();
    }

    @Test
    void admin_createsUser_storesBcryptHashAndNewUserCanAuthenticate() {
        createUserAsAdmin(CreateUserRequestFixtures.aCreateUserRequest().toJson())
                .expectStatus()
                .isCreated();

        String passwordHash = jdbcClient
                .sql("select password_hash from tb_user where username = ?")
                .param("alice")
                .query(String.class)
                .single();

        assertThat(passwordHash).startsWith("{bcrypt}");
        client.get()
                .uri("/v3/api-docs")
                .headers(headers -> headers.setBasicAuth("alice", DEFAULT_PASSWORD))
                .exchange()
                .expectStatus()
                .isOk();
    }

    @Test
    void createUser_withUsernameDifferingOnlyInCase_returns409() {
        createUserAsAdmin(CreateUserRequestFixtures.aCreateUserRequest().toJson())
                .expectStatus()
                .isCreated();

        createUserAsAdmin(CreateUserRequestFixtures.aCreateUserRequest()
                        .with("username", "ALICE")
                        .with("email", "other@example.com")
                        .toJson())
                .expectStatus()
                .isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#username-already-taken");
    }

    @Test
    void createUser_withEmailDifferingOnlyInCase_returns409() {
        createUserAsAdmin(CreateUserRequestFixtures.aCreateUserRequest().toJson())
                .expectStatus()
                .isCreated();

        createUserAsAdmin(CreateUserRequestFixtures.aCreateUserRequest()
                        .with("username", "bob")
                        .with("email", "ALICE@EXAMPLE.COM")
                        .toJson())
                .expectStatus()
                .isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#email-already-registered");
    }

    @ParameterizedTest
    @ValueSource(strings = {"test-admin", "TEST-ADMIN"})
    void createUser_withAdminUsernameInAnyCase_returns409(String username) {
        createUserAsAdmin(CreateUserRequestFixtures.aCreateUserRequest()
                        .with("username", username)
                        .toJson())
                .expectStatus()
                .isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#username-already-taken");
    }

    @Test
    void createUser_asRegularUser_returns403() {
        createUserAsAdmin(CreateUserRequestFixtures.aCreateUserRequest()
                        .with("username", "bob")
                        .with("email", "bob@example.com")
                        .toJson())
                .expectStatus()
                .isCreated();

        createUserAs(
                        "bob",
                        DEFAULT_PASSWORD,
                        CreateUserRequestFixtures.aCreateUserRequest().toJson())
                .expectStatus()
                .isForbidden()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void createUser_withoutCredentials_returns401() {
        client.post()
                .uri(USERS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .body(CreateUserRequestFixtures.aCreateUserRequest().toJson())
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void concurrentRequests_withSameUsername_returnOne201AndOne409() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Integer> first = executor.submit(() -> createAfterStart(
                    start,
                    CreateUserRequestFixtures.aCreateUserRequest()
                            .with("email", "alice1@example.com")
                            .toJson()));
            Future<Integer> second = executor.submit(() -> createAfterStart(
                    start,
                    CreateUserRequestFixtures.aCreateUserRequest()
                            .with("email", "alice2@example.com")
                            .toJson()));
            start.countDown();

            assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        } finally {
            executor.shutdown();
        }
    }

    private int createAfterStart(CountDownLatch start, String json) throws InterruptedException {
        start.await();
        return createUserAsAdmin(json).returnResult().getStatus().value();
    }

    private RestTestClient.ResponseSpec createUserAsAdmin(String json) {
        return createUserAs(AdminFixtures.USERNAME, AdminFixtures.PASSWORD, json);
    }

    private RestTestClient.ResponseSpec createUserAs(String username, String password, String json) {
        return client.post()
                .uri(USERS_PATH)
                .headers(headers -> headers.setBasicAuth(username, password))
                .contentType(MediaType.APPLICATION_JSON)
                .body(json)
                .exchange();
    }
}
