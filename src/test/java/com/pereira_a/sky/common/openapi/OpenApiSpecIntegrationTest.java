package com.pereira_a.sky.common.openapi;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.AdminFixtures;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.ExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
class OpenApiSpecIntegrationTest {

    private static final Path SPEC_FILE = Path.of("docs/api/openapi.yaml");

    private final RestTestClient client;

    OpenApiSpecIntegrationTest(@Autowired RestTestClient client) {
        this.client = client;
    }

    @Test
    @DisabledIfSystemProperty(named = "sky.openapi.update", matches = "true")
    void liveSpec_matchesCommittedFile() throws IOException {
        String committed = Files.exists(SPEC_FILE) ? Files.readString(SPEC_FILE, StandardCharsets.UTF_8) : "";

        assertThat(liveSpec())
                .as("docs/api/openapi.yaml is out of date. Run ./gradlew updateOpenApiSpec and commit the file.")
                .isEqualTo(committed);
    }

    @Test
    @EnabledIfSystemProperty(named = "sky.openapi.update", matches = "true")
    void updateCommittedSpec() throws IOException {
        String liveSpec = liveSpec();

        Files.writeString(SPEC_FILE, liveSpec, StandardCharsets.UTF_8);

        assertThat(Files.readString(SPEC_FILE, StandardCharsets.UTF_8)).isEqualTo(liveSpec);
    }

    @Test
    void apiDocs_withoutCredentials_returns401() {
        client.get().uri("/v3/api-docs").exchange().expectStatus().isUnauthorized();
    }

    private String liveSpec() {
        ExchangeResult result = client.get()
                .uri("/v3/api-docs.yaml")
                .headers(headers -> headers.setBasicAuth(AdminFixtures.USERNAME, AdminFixtures.PASSWORD))
                .exchange()
                .expectStatus()
                .isOk()
                .returnResult();
        return new String(result.getResponseBodyContent(), StandardCharsets.UTF_8);
    }
}
