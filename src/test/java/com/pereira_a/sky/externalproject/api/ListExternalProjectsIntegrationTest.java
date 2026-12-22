package com.pereira_a.sky.externalproject.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.AddExternalProjectRequestFixtures;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.CreateUserRequestFixtures;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
class ListExternalProjectsIntegrationTest {

    private static final String USERS_PATH = "/api/v1/users";
    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";
    private static final String DEFAULT_PASSWORD = "correct-horse-battery";

    private final RestTestClient client;
    private final JdbcClient jdbcClient;

    ListExternalProjectsIntegrationTest(@Autowired RestTestClient client, @Autowired JdbcClient jdbcClient) {
        this.client = client;
        this.jdbcClient = jdbcClient;
    }

    @BeforeEach
    void setUp() {
        jdbcClient.sql("truncate table tb_user restart identity cascade").update();
    }

    @Test
    void user_listsOwnProjects_orderedByExternalId() {
        createUser("alice", "alice@example.com");
        addProject("alice", "c-project", "C project");
        addProject("alice", "a-project", "A project");
        addProject("alice", "b-project", "B project");

        RestTestClient.ResponseSpec response = listProjects("alice", "alice", DEFAULT_PASSWORD);

        response.expectStatus().isOk();
        assertThat(body(response))
                .isEqualTo(Map.of(
                        "items",
                        List.of(
                                Map.of("externalId", "a-project", "name", "A project"),
                                Map.of("externalId", "b-project", "name", "B project"),
                                Map.of("externalId", "c-project", "name", "C project"))));
    }

    @Test
    void user_listsOnlyOwnProjects_whenOtherUserHasSameExternalId() {
        createUser("alice", "alice@example.com");
        createUser("bob", "bob@example.com");
        addProject("alice", "sky-project", "Alice project");
        addProject("bob", "sky-project", "Bob project");
        addProject("bob", "bob-project", "Bob only");

        RestTestClient.ResponseSpec response = listProjects("alice", "alice", DEFAULT_PASSWORD);

        response.expectStatus().isOk();
        assertThat(body(response))
                .isEqualTo(Map.of("items", List.of(Map.of("externalId", "sky-project", "name", "Alice project"))));
    }

    @Test
    void admin_listsProjectsOfAnyUser() {
        createUser("alice", "alice@example.com");
        addProject("alice", "a-project", "A project");

        RestTestClient.ResponseSpec response =
                listProjects("alice", AdminFixtures.USERNAME, AdminFixtures.PASSWORD);

        response.expectStatus().isOk();
        assertThat(body(response))
                .isEqualTo(Map.of("items", List.of(Map.of("externalId", "a-project", "name", "A project"))));
    }

    @Test
    void user_withoutProjects_getsEmptyItems() {
        createUser("alice", "alice@example.com");

        RestTestClient.ResponseSpec response = listProjects("alice", "alice", DEFAULT_PASSWORD);

        response.expectStatus().isOk();
        assertThat(body(response)).isEqualTo(Map.of("items", List.of()));
    }

    @Test
    void user_listingOtherUser_gets404SameAsUnknownUsername() {
        createUser("alice", "alice@example.com");
        createUser("bob", "bob@example.com");
        addProject("alice", "a-project", "A project");

        RestTestClient.ResponseSpec otherUserResponse = listProjects("alice", "bob", DEFAULT_PASSWORD);
        RestTestClient.ResponseSpec unknownUserResponse = listProjects("nobody", "bob", DEFAULT_PASSWORD);

        otherUserResponse.expectStatus().isNotFound();
        unknownUserResponse.expectStatus().isNotFound();
        Map<String, Object> otherUser = body(otherUserResponse);
        Map<String, Object> unknownUser = body(unknownUserResponse);
        assertThat(otherUser).isNotNull();
        assertThat(unknownUser).isNotNull();
        assertThat(otherUser.get("type")).isEqualTo(BASE_URI + "#user-not-found");
        assertThat(otherUser.get("type")).isEqualTo(unknownUser.get("type"));
        assertThat(otherUser.get("title")).isEqualTo(unknownUser.get("title"));
        assertThat(otherUser.get("detail")).isEqualTo(unknownUser.get("detail"));
    }

    @Test
    void adminUsername_returns404ForAdmin() {
        RestTestClient.ResponseSpec response =
                listProjects(AdminFixtures.USERNAME, AdminFixtures.USERNAME, AdminFixtures.PASSWORD);

        response.expectStatus().isNotFound();
        Map<String, Object> error = body(response);
        assertThat(error).isNotNull();
        assertThat(error.get("type")).isEqualTo(BASE_URI + "#user-not-found");
    }

    @Test
    void listExternalProjects_withoutCredentials_returns401() {
        createUser("alice", "alice@example.com");

        client.get()
                .uri(USERS_PATH + "/alice/external-projects")
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    private void createUser(String username, String email) {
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
    }

    private void addProject(String username, String externalId, String name) {
        client.post()
                .uri(USERS_PATH + "/" + username + "/external-projects")
                .headers(headers -> headers.setBasicAuth(username, DEFAULT_PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .body(AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                        .with("externalId", externalId)
                        .with("name", name)
                        .toJson())
                .exchange()
                .expectStatus()
                .isCreated();
    }

    private RestTestClient.ResponseSpec listProjects(String pathUsername, String username, String password) {
        return client.get()
                .uri(USERS_PATH + "/" + pathUsername + "/external-projects")
                .headers(headers -> headers.setBasicAuth(username, password))
                .exchange();
    }

    private Map<String, Object> body(RestTestClient.ResponseSpec response) {
        return response.returnResult(new ParameterizedTypeReference<Map<String, Object>>() {})
                .getResponseBody();
    }
}
