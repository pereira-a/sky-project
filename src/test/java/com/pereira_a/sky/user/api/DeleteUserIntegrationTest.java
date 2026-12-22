package com.pereira_a.sky.user.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.CreateUserRequestFixtures;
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
class DeleteUserIntegrationTest {

    private static final String USERS_PATH = "/api/v1/users";
    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";
    private static final String DEFAULT_PASSWORD = "correct-horse-battery";

    private final RestTestClient client;
    private final JdbcClient jdbcClient;

    DeleteUserIntegrationTest(@Autowired RestTestClient client, @Autowired JdbcClient jdbcClient) {
        this.client = client;
        this.jdbcClient = jdbcClient;
    }

    @BeforeEach
    void setUp() {
        jdbcClient.sql("truncate table tb_user restart identity cascade").update();
    }

    @Test
    void admin_deletesUser_andLaterGetReturns404() {
        createUser("alice", "alice@example.com");

        deleteUser(USERS_PATH + "/alice", AdminFixtures.USERNAME, AdminFixtures.PASSWORD)
                .expectStatus()
                .isNoContent()
                .expectBody()
                .isEmpty();

        getUser(USERS_PATH + "/alice", AdminFixtures.USERNAME, AdminFixtures.PASSWORD)
                .expectStatus()
                .isNotFound()
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#user-not-found");
    }

    @Test
    void deletedUser_credentialsGet401() {
        createUser("alice", "alice@example.com");
        deleteUser(USERS_PATH + "/alice", AdminFixtures.USERNAME, AdminFixtures.PASSWORD)
                .expectStatus()
                .isNoContent();

        getUser(USERS_PATH + "/alice", "alice", DEFAULT_PASSWORD)
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void deleteUser_removesOwnExternalProjects_andKeepsOtherUsersProjects() {
        createUser("alice", "alice@example.com");
        createUser("bob", "bob@example.com");
        addExternalProject("alice", "project-1");
        addExternalProject("alice", "project-2");
        addExternalProject("bob", "project-1");
        long aliceId = userId("alice");
        long bobId = userId("bob");

        deleteUser(USERS_PATH + "/alice", AdminFixtures.USERNAME, AdminFixtures.PASSWORD)
                .expectStatus()
                .isNoContent();

        assertThat(countExternalProjects(aliceId)).isZero();
        assertThat(countExternalProjects(bobId)).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"alice", "bob", "nobody"})
    void regularUser_gets403_andNoUserIsDeleted(String target) {
        createUser("alice", "alice@example.com");
        createUser("bob", "bob@example.com");

        deleteUser(USERS_PATH + "/" + target, "alice", DEFAULT_PASSWORD)
                .expectStatus()
                .isForbidden()
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo("about:blank");

        assertThat(countUsers()).isEqualTo(2);
    }

    @Test
    void deleteSameUserTwice_returns204Then404() {
        createUser("alice", "alice@example.com");

        deleteUser(USERS_PATH + "/alice", AdminFixtures.USERNAME, AdminFixtures.PASSWORD)
                .expectStatus()
                .isNoContent();

        deleteUser(USERS_PATH + "/alice", AdminFixtures.USERNAME, AdminFixtures.PASSWORD)
                .expectStatus()
                .isNotFound()
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#user-not-found");
    }

    @Test
    void adminUsername_returns404() {
        deleteUser(USERS_PATH + "/" + AdminFixtures.USERNAME, AdminFixtures.USERNAME, AdminFixtures.PASSWORD)
                .expectStatus()
                .isNotFound()
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#user-not-found");
    }

    @Test
    void deleteUser_withoutCredentials_returns401_andDeletesNothing() {
        createUser("alice", "alice@example.com");

        client.delete()
                .uri(USERS_PATH + "/alice")
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);

        assertThat(countUsers()).isEqualTo(1);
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

    private RestTestClient.ResponseSpec deleteUser(String path, String username, String password) {
        return client.delete()
                .uri(path)
                .headers(headers -> headers.setBasicAuth(username, password))
                .exchange();
    }

    private RestTestClient.ResponseSpec getUser(String path, String username, String password) {
        return client.get()
                .uri(path)
                .headers(headers -> headers.setBasicAuth(username, password))
                .exchange();
    }

    private void addExternalProject(String username, String externalId) {
        jdbcClient.sql("""
                        insert into tb_user_external_project (user_id, external_id, name)
                        select id, :externalId, :name from tb_user where username = :username
                        """)
                .param("username", username)
                .param("externalId", externalId)
                .param("name", externalId)
                .update();
    }

    private long userId(String username) {
        return jdbcClient.sql("select id from tb_user where username = :username")
                .param("username", username)
                .query(Long.class)
                .single();
    }

    private long countUsers() {
        return jdbcClient.sql("select count(*) from tb_user").query(Long.class).single();
    }

    private long countExternalProjects(long userId) {
        return jdbcClient.sql("select count(*) from tb_user_external_project where user_id = :userId")
                .param("userId", userId)
                .query(Long.class)
                .single();
    }
}
