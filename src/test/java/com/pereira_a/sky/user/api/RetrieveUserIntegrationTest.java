package com.pereira_a.sky.user.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.CreateUserRequestFixtures;
import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
class RetrieveUserIntegrationTest {

    private static final String USERS_PATH = "/api/v1/users";
    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";
    private static final String DEFAULT_PASSWORD = "correct-horse-battery";

    private final RestTestClient client;
    private final JdbcClient jdbcClient;

    RetrieveUserIntegrationTest(@Autowired RestTestClient client, @Autowired JdbcClient jdbcClient) {
        this.client = client;
        this.jdbcClient = jdbcClient;
    }

    @BeforeEach
    void setUp() {
        jdbcClient.sql("truncate table tb_user restart identity cascade").update();
    }

    @Test
    void locationFromCreateUser_resolvesTo200ForAdmin() {
        URI location = createUser("alice", "alice@example.com")
                .returnResult()
                .getResponseHeaders()
                .getLocation();

        client.get()
                .uri(location)
                .headers(headers -> headers.setBasicAuth(AdminFixtures.USERNAME, AdminFixtures.PASSWORD))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.username")
                .isEqualTo("alice");
    }

    @Test
    void user_getsOwnUser() {
        createUser("alice", "alice@example.com");

        RestTestClient.ResponseSpec response = getUser(USERS_PATH + "/alice", "alice", DEFAULT_PASSWORD);

        response.expectStatus().isOk();
        response.expectBody()
                .jsonPath("$.username")
                .isEqualTo("alice")
                .jsonPath("$.email")
                .isEqualTo("alice@example.com")
                .jsonPath("$.name")
                .isEqualTo("Alice");
        assertThat(response.returnResult(String.class).getResponseBody())
                .doesNotContain("password")
                .doesNotContain("{bcrypt}");
    }

    @Test
    void user_getsOwnUser_withUsernameInOtherCase() {
        createUser("alice", "alice@example.com");

        getUser(USERS_PATH + "/ALICE", "alice", DEFAULT_PASSWORD)
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.username")
                .isEqualTo("alice");
    }

    @Test
    void user_askingForOtherUser_gets404SameAsUnknownUsername() {
        createUser("alice", "alice@example.com");
        createUser("bob", "bob@example.com");

        Map<String, Object> otherUser = getUser(USERS_PATH + "/alice", "bob", DEFAULT_PASSWORD)
                .expectStatus()
                .isNotFound()
                .returnResult(new ParameterizedTypeReference<Map<String, Object>>() {})
                .getResponseBody();
        Map<String, Object> unknownUser = getUser(USERS_PATH + "/nobody", "bob", DEFAULT_PASSWORD)
                .expectStatus()
                .isNotFound()
                .returnResult(new ParameterizedTypeReference<Map<String, Object>>() {})
                .getResponseBody();

        assertThat(otherUser).isNotNull();
        assertThat(unknownUser).isNotNull();
        assertThat(otherUser.get("type")).isEqualTo(BASE_URI + "#user-not-found");
        assertThat(otherUser.get("type")).isEqualTo(unknownUser.get("type"));
        assertThat(otherUser.get("title")).isEqualTo(unknownUser.get("title"));
        assertThat(otherUser.get("detail")).isEqualTo(unknownUser.get("detail"));
    }

    @Test
    void admin_getsAnyUser() {
        createUser("alice", "alice@example.com");

        getUser(USERS_PATH + "/alice", AdminFixtures.USERNAME, AdminFixtures.PASSWORD)
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.username")
                .isEqualTo("alice");
    }

    @Test
    void adminUsername_returns404ForAdmin() {
        getUser(USERS_PATH + "/" + AdminFixtures.USERNAME, AdminFixtures.USERNAME, AdminFixtures.PASSWORD)
                .expectStatus()
                .isEqualTo(HttpStatus.NOT_FOUND)
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#user-not-found");
    }

    @Test
    void getUser_withoutCredentials_returns401() {
        client.get()
                .uri(USERS_PATH + "/alice")
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    private RestTestClient.ResponseSpec createUser(String username, String email) {
        RestTestClient.ResponseSpec response = client.post()
                .uri(USERS_PATH)
                .headers(headers -> headers.setBasicAuth(AdminFixtures.USERNAME, AdminFixtures.PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .body(CreateUserRequestFixtures.aCreateUserRequest()
                        .with("username", username)
                        .with("email", email)
                        .toJson())
                .exchange();
        response.expectStatus().isCreated();
        return response;
    }

    private RestTestClient.ResponseSpec getUser(String path, String username, String password) {
        return client.get()
                .uri(path)
                .headers(headers -> headers.setBasicAuth(username, password))
                .exchange();
    }
}
