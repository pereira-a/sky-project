package com.pereira_a.sky.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.common.security.CredentialsLookup;
import com.pereira_a.sky.common.security.SecurityConfiguration;
import com.pereira_a.sky.fixtures.AdminFixtures;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResultAssert;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(GlobalExceptionHandlerTest.TestErrorController.class)
@Import({
    GlobalExceptionHandlerTest.TestErrorController.class,
    SecurityConfiguration.class,
    ProblemDetailResponseWriter.class
})
@MockitoBean(types = CredentialsLookup.class)
@WithMockUser
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
class GlobalExceptionHandlerTest {

    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";

    private final MockMvcTester mvc;

    GlobalExceptionHandlerTest(@Autowired MockMvcTester mvc) {
        this.mvc = mvc;
    }

    @Test
    void returnsProblemDetailForApiException() {
        MvcTestResultAssert result = assertThat(mvc.get().uri("/api-exception"));

        result.hasStatus(HttpStatus.CONFLICT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#test-conflict");
        result.bodyJson().extractingPath("$.title").asString().isEqualTo("Test conflict");
        result.bodyJson().extractingPath("$.status").isEqualTo(409);
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("Test detail.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/api-exception");
    }

    @Test
    void rendersNewApiExceptionSubclassWithoutHandlerChanges() {
        MvcTestResultAssert result = assertThat(mvc.get().uri("/other-api-exception"));

        result.hasStatus(HttpStatus.GONE).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#other-conflict");
        result.bodyJson().extractingPath("$.title").asString().isEqualTo("Other conflict");
        result.bodyJson().extractingPath("$.status").isEqualTo(410);
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("Other detail.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/other-api-exception");
    }

    @Test
    void returns400WithFieldErrorsWhenRequestBodyFailsValidation() {
        MvcTestResultAssert result = assertThat(mvc.post()
                .uri("/validate-body")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"email\":\"not-an-email\"}"));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("Request validation failed.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/validate-body");
        result.bodyJson().extractingPath("$.errors").asArray().hasSize(2);
        result.bodyJson()
                .extractingPath("$.errors")
                .asArray()
                .extracting(error -> (Object) ((Map<?, ?>) error).get("field"))
                .containsExactlyInAnyOrder("name", "email");
        result.bodyJson()
                .extractingPath("$.errors")
                .asArray()
                .extracting(error -> ((Map<?, ?>) error).get("message"))
                .allSatisfy(message -> assertThat(message).asString().isNotBlank());
    }

    @Test
    void returns400WithFieldErrorsWhenRequestParameterFailsValidation() {
        MvcTestResultAssert result =
                assertThat(mvc.get().uri("/validate-parameter").param("count", "0"));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("Request validation failed.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/validate-parameter");
        result.bodyJson().extractingPath("$.errors").asArray().hasSize(1);
        result.bodyJson().extractingPath("$.errors[0].field").asString().isEqualTo("count");
        result.bodyJson().extractingPath("$.errors[0].message").asString().isNotBlank();
    }

    @Test
    void returns400WithGenericDetailForMalformedJson() {
        MvcTestResultAssert result = assertThat(mvc.post()
                .uri("/validate-body")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":"));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson()
                .extractingPath("$.detail")
                .asString()
                .isEqualTo("Request body is malformed or contains invalid fields.");
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/validate-body");
        result.bodyText().doesNotContain("Exception");
    }

    @Test
    void returns400WithGenericDetailForUnknownField() {
        MvcTestResultAssert result = assertThat(mvc.post()
                .uri("/validate-body")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Alice\",\"email\":\"alice@example.com\",\"unknown\":\"value\"}"));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson()
                .extractingPath("$.detail")
                .asString()
                .isEqualTo("Request body is malformed or contains invalid fields.");
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/validate-body");
        result.bodyText().doesNotContain("unknown").doesNotContain("Exception");
    }

    @Test
    void returns400WithGenericDetailForWrongFieldType() {
        MvcTestResultAssert bodyResult = assertThat(mvc.post()
                .uri("/validate-body")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":{\"value\":\"Alice\"},\"email\":\"alice@example.com\"}"));

        bodyResult.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        bodyResult
                .bodyJson()
                .extractingPath("$.detail")
                .asString()
                .isEqualTo("Request body is malformed or contains invalid fields.");
        bodyResult.bodyJson().extractingPath("$.instance").asString().isEqualTo("/validate-body");
        bodyResult.bodyText().doesNotContain("Exception");

        MvcTestResultAssert parameterResult =
                assertThat(mvc.get().uri("/typed-parameter").param("count", "abc"));

        parameterResult.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        parameterResult
                .bodyJson()
                .extractingPath("$.detail")
                .asString()
                .isEqualTo("Request parameter has an invalid value.");
        parameterResult.bodyJson().extractingPath("$.instance").asString().isEqualTo("/typed-parameter");
        parameterResult.bodyText().doesNotContain("abc").doesNotContain("Exception");
    }

    @Test
    void returns404ForUnknownRoute() {
        MvcTestResultAssert result = assertThat(mvc.get().uri("/unknown-route"));

        result.hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(404);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/unknown-route");
        result.bodyText().doesNotContain("Exception");
    }

    @Test
    void returns405ForUnsupportedMethod() {
        MvcTestResultAssert result = assertThat(mvc.post().uri("/api-exception"));

        result.hasStatus(HttpStatus.METHOD_NOT_ALLOWED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(405);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/api-exception");
        result.bodyText().doesNotContain("Exception");
    }

    @Test
    void returns406ForUnsupportedAcceptHeader() {
        MvcTestResultAssert result = assertThat(mvc.get().uri("/json").accept(MediaType.TEXT_PLAIN));

        result.hasStatus(HttpStatus.NOT_ACCEPTABLE).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(406);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/json");
    }

    @Test
    void returns415ForUnsupportedContentType() {
        MvcTestResultAssert result = assertThat(mvc.post()
                .uri("/validate-body")
                .contentType(MediaType.TEXT_PLAIN)
                .content("plain text"));

        result.hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(415);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/validate-body");
    }

    @Test
    void returns500WithGenericDetailForUnexpectedException() {
        MvcTestResultAssert result = assertThat(mvc.get().uri("/unexpected"));

        result.hasStatus(HttpStatus.INTERNAL_SERVER_ERROR).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("An unexpected error occurred.");
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(500);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo("/unexpected");
        result.bodyText().doesNotContain("IllegalStateException").doesNotContain("secret internal detail");
    }

    record TestRequest(@NotBlank String name, @Email String email) {}

    static class TestApiException extends ApiException {

        TestApiException() {
            super(HttpStatus.CONFLICT, "test-conflict", "Test conflict", "Test detail.");
        }
    }

    static class OtherTestApiException extends ApiException {

        OtherTestApiException() {
            super(HttpStatus.GONE, "other-conflict", "Other conflict", "Other detail.");
        }
    }

    @RestController
    static class TestErrorController {

        @GetMapping("/api-exception")
        void apiException() {
            throw new TestApiException();
        }

        @GetMapping("/other-api-exception")
        void otherApiException() {
            throw new OtherTestApiException();
        }

        @PostMapping("/validate-body")
        void validateBody(@Valid @RequestBody TestRequest request) {}

        @GetMapping("/validate-parameter")
        int validateParameter(@RequestParam("count") @Min(1) int count) {
            return count;
        }

        @GetMapping("/typed-parameter")
        int typedParameter(@RequestParam("count") int count) {
            return count;
        }

        @GetMapping("/json")
        Map<String, String> json() {
            return Map.of("status", "ok");
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("secret internal detail");
        }
    }
}
