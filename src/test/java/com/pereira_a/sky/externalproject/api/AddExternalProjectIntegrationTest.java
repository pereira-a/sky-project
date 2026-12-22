package com.pereira_a.sky.externalproject.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.AddExternalProjectRequestFixtures;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.CreateUserRequestFixtures;
import java.util.List;
import java.util.Map;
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
class AddExternalProjectIntegrationTest {

    private static final String USERS_PATH = "/api/v1/users";
    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";
    private static final String DEFAULT_PASSWORD = "correct-horse-battery";

    private final RestTestClient client;
    private final JdbcClient jdbcClient;

    AddExternalProjectIntegrationTest(@Autowired RestTestClient client, @Autowired JdbcClient jdbcClient) {
        this.client = client;
        this.jdbcClient = jdbcClient;
    }

    @BeforeEach
    void setUp() {
        jdbcClient.sql("truncate table tb_user restart identity cascade").update();
    }

    @Test
    void user_addsProjectToOwnUser_storesRowWithUserId() {
        createUser("alice", "alice@example.com");
        String json =
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson();

        addProject("alice", "alice", DEFAULT_PASSWORD, json)
                .expectStatus()
                .isCreated()
                .expectBody()
                .jsonPath("$.externalId")
                .isEqualTo("sky-project")
                .jsonPath("$.name")
                .isEqualTo("Sky project");
        Long userId = jdbcClient
                .sql("select user_id from tb_user_external_project where external_id = 'sky-project'")
                .query(Long.class)
                .single();
        assertThat(userId).isEqualTo(userId("alice"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"alice", "nobody", AdminFixtures.USERNAME})
    void admin_gets403_andNothingIsSaved(String pathUsername) {
        createUser("alice", "alice@example.com");
        String json =
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson();

        addProject(pathUsername, AdminFixtures.USERNAME, AdminFixtures.PASSWORD, json)
                .expectStatus()
                .isForbidden()
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo("about:blank");
        assertThat(countExternalProjects()).isZero();
    }

    @Test
    void sameExternalIdTwice_returns201Then409() {
        createUser("alice", "alice@example.com");
        String json =
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson();

        addProject("alice", "alice", DEFAULT_PASSWORD, json).expectStatus().isCreated();
        addProject("alice", "alice", DEFAULT_PASSWORD, json)
                .expectStatus()
                .isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.type")
                .isEqualTo(BASE_URI + "#external-project-already-exists");
    }

    @Test
    void twoUsers_canAddSameExternalId() {
        createUser("alice", "alice@example.com");
        createUser("bob", "bob@example.com");
        String json =
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson();

        addProject("alice", "alice", DEFAULT_PASSWORD, json).expectStatus().isCreated();
        addProject("bob", "bob", DEFAULT_PASSWORD, json).expectStatus().isCreated();
        assertThat(countExternalProjects()).isEqualTo(2);
    }

    @Test
    void externalIdDifferingOnlyInCase_isDifferentProject() {
        createUser("alice", "alice@example.com");

        addProject(
                        "alice",
                        "alice",
                        DEFAULT_PASSWORD,
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .toJson())
                .expectStatus()
                .isCreated();
        addProject(
                        "alice",
                        "alice",
                        DEFAULT_PASSWORD,
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .with("externalId", "SKY-PROJECT")
                                .toJson())
                .expectStatus()
                .isCreated();
        assertThat(countExternalProjects()).isEqualTo(2);
    }

    @Test
    void user_addingToOtherUser_gets404SameAsUnknownUsername_andNothingIsSaved() {
        createUser("alice", "alice@example.com");
        createUser("bob", "bob@example.com");
        String json =
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson();

        Map<String, Object> otherUser = addProject("alice", "bob", DEFAULT_PASSWORD, json)
                .expectStatus()
                .isNotFound()
                .returnResult(new ParameterizedTypeReference<Map<String, Object>>() {})
                .getResponseBody();
        Map<String, Object> unknownUser = addProject("nobody", "bob", DEFAULT_PASSWORD, json)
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
        assertThat(countExternalProjects()).isZero();
    }

    @Test
    void addExternalProject_withoutCredentials_returns401_andNothingIsSaved() {
        createUser("alice", "alice@example.com");

        client.post()
                .uri(USERS_PATH + "/alice/external-projects")
                .contentType(MediaType.APPLICATION_JSON)
                .body(AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                        .toJson())
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(countExternalProjects()).isZero();
    }

    @Test
    void concurrentRequests_withSameUserAndExternalId_returnOne201AndOne409() throws Exception {
        createUser("alice", "alice@example.com");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            String json = AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                    .toJson();
            Future<Integer> first = executor.submit(() -> addAfterStart(start, json));
            Future<Integer> second = executor.submit(() -> addAfterStart(start, json));
            start.countDown();

            assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        } finally {
            executor.shutdown();
        }
    }

    private int addAfterStart(CountDownLatch start, String json) throws InterruptedException {
        start.await();
        return addProject("alice", "alice", DEFAULT_PASSWORD, json)
                .returnResult()
                .getStatus()
                .value();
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

    private RestTestClient.ResponseSpec addProject(String pathUsername, String username, String password, String json) {
        return client.post()
                .uri(USERS_PATH + "/" + pathUsername + "/external-projects")
                .headers(headers -> headers.setBasicAuth(username, password))
                .contentType(MediaType.APPLICATION_JSON)
                .body(json)
                .exchange();
    }

    private long userId(String username) {
        return jdbcClient
                .sql("select id from tb_user where username = :username")
                .param("username", username)
                .query(Long.class)
                .single();
    }

    private long countExternalProjects() {
        return jdbcClient
                .sql("select count(*) from tb_user_external_project")
                .query(Long.class)
                .single();
    }
}
