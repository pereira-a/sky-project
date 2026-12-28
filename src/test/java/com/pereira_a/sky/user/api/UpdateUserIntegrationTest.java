package com.pereira_a.sky.user.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.CreateUserRequestFixtures;
import com.pereira_a.sky.fixtures.UpdateUserRequestFixtures;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
class UpdateUserIntegrationTest {

    private static final String USERS_PATH = "/api/v1/users";
    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";
    private static final String DEFAULT_PASSWORD = "correct-horse-battery";

    private final RestTestClient client;
    private final JdbcClient jdbcClient;

    UpdateUserIntegrationTest(@Autowired RestTestClient client, @Autowired JdbcClient jdbcClient) {
        this.client = client;
        this.jdbcClient = jdbcClient;
    }

    @BeforeEach
    void setUp() {
        jdbcClient.sql("truncate table tb_user restart identity cascade").update();
    }

    @Test
    void user_updatesOwnEmailAndName_andLaterGetReturnsNewValues() {
        createUser("alice", "alice@example.com");

        updateUser(
                        "alice",
                        "alice",
                        DEFAULT_PASSWORD,
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .without("password")
                                .toJson())
                .expectStatus()
                .isOk();

        getUser(USERS_PATH + "/alice", "alice", DEFAULT_PASSWORD)
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.email")
                .isEqualTo("alice.new@example.com")
                .jsonPath("$.name")
                .isEqualTo("Alice Smith");
    }

    @Test
    void user_changesPassword_oldPasswordGets401AndNewPasswordAuthenticates() {
        createUser("alice", "alice@example.com");

        updateUser(
                        "alice",
                        "alice",
                        DEFAULT_PASSWORD,
                        UpdateUserRequestFixtures.anUpdateUserRequest().toJson())
                .expectStatus()
                .isOk();

        getUser(USERS_PATH + "/alice", "alice", DEFAULT_PASSWORD).expectStatus().isUnauthorized();
        getUser(USERS_PATH + "/alice", "alice", "new-correct-horse-battery")
                .expectStatus()
                .isOk();
    }

    @Test
    void updateUser_withoutPassword_keepsOldPasswordWorking() {
        createUser("alice", "alice@example.com");

        updateUser(
                        "alice",
                        "alice",
                        DEFAULT_PASSWORD,
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .without("password")
                                .toJson())
                .expectStatus()
                .isOk();

        getUser(USERS_PATH + "/alice", "alice", DEFAULT_PASSWORD).expectStatus().isOk();
    }

    @Test
    void admin_updatesAnyUser() {
        createUser("alice", "alice@example.com");

        updateUser(
                        "alice",
                        AdminFixtures.USERNAME,
                        AdminFixtures.PASSWORD,
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .without("password")
                                .toJson())
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.email")
                .isEqualTo("alice.new@example.com")
                .jsonPath("$.name")
                .isEqualTo("Alice Smith");
    }

    @Test
    void user_updatingOtherUser_gets404SameAsUnknownUsernameAndChangesNothing() {
        createUser("alice", "alice@example.com");
        createUser("bob", "bob@example.com");
        String json = UpdateUserRequestFixtures.anUpdateUserRequest().toJson();

        Map<String, Object> otherUser = updateUser("alice", "bob", DEFAULT_PASSWORD, json)
                .expectStatus()
                .isNotFound()
                .returnResult(new ParameterizedTypeReference<Map<String, Object>>() {})
                .getResponseBody();
        Map<String, Object> unknownUser = updateUser("nobody", "bob", DEFAULT_PASSWORD, json)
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
        getUser(USERS_PATH + "/alice", "alice", DEFAULT_PASSWORD)
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.email")
                .isEqualTo("alice@example.com")
                .jsonPath("$.name")
                .isEqualTo("Alice");
    }

    @ParameterizedTest
    @ValueSource(strings = {"bob@example.com", "BOB@EXAMPLE.COM"})
    void updateUser_withEmailOfOtherUserInAnyCase_returns409(String email) {
        createUser("alice", "alice@example.com");
        createUser("bob", "bob@example.com");

        updateUser(
                        "alice",
                        "alice",
                        DEFAULT_PASSWORD,
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .without("password")
                                .with("email", email)
                                .toJson())
                .expectStatus()
                .isEqualTo(409)
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#email-already-registered");
    }

    @Test
    void updateUser_withOwnEmailInOtherCase_returns200() {
        createUser("alice", "alice@example.com");

        updateUser(
                        "alice",
                        "alice",
                        DEFAULT_PASSWORD,
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .without("password")
                                .with("email", "ALICE@example.com")
                                .toJson())
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.email")
                .isEqualTo("ALICE@example.com");
    }

    @Test
    void adminUsername_returns404ForAdmin() {
        updateUser(
                        AdminFixtures.USERNAME,
                        AdminFixtures.USERNAME,
                        AdminFixtures.PASSWORD,
                        UpdateUserRequestFixtures.anUpdateUserRequest().toJson())
                .expectStatus()
                .isNotFound()
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#user-not-found");
    }

    @Test
    void updateUser_withoutCredentials_returns401() {
        client.put()
                .uri(USERS_PATH + "/alice")
                .contentType(MediaType.APPLICATION_JSON)
                .body(UpdateUserRequestFixtures.anUpdateUserRequest().toJson())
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

    private RestTestClient.ResponseSpec updateUser(
            String username, String callerUsername, String password, String json) {
        return client.put()
                .uri(USERS_PATH + "/" + username)
                .headers(headers -> headers.setBasicAuth(callerUsername, password))
                .contentType(MediaType.APPLICATION_JSON)
                .body(json)
                .exchange();
    }
}
