package com.pereira_a.sky;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.fixtures.AdminFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import({SkyApplicationIntegrationTest.VirtualThreadTestController.class, TestcontainersConfiguration.class})
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
class SkyApplicationIntegrationTest {

    private final ApplicationContext context;
    private final RestTestClient client;

    SkyApplicationIntegrationTest(@Autowired ApplicationContext context, @Autowired RestTestClient client) {
        this.context = context;
        this.client = client;
    }

    @Test
    void contextStarts() {
        assertThat(context.getBean(SkyApplication.class)).isNotNull();
    }

    @Test
    void handlesRequestOnVirtualThread() {
        Boolean body = client.get()
                .uri("/test/virtual-thread")
                .headers(headers -> headers.setBasicAuth(AdminFixtures.USERNAME, AdminFixtures.PASSWORD))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(Boolean.class)
                .returnResult()
                .getResponseBody();

        assertThat(body).isTrue();
    }

    @RestController
    static class VirtualThreadTestController {

        @GetMapping("/test/virtual-thread")
        boolean isVirtualThread() {
            return Thread.currentThread().isVirtual();
        }
    }
}
