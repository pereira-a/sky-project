package com.pereira_a.sky.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.ServletWebRequest;
import tools.jackson.databind.json.JsonMapper;

class ProblemDetailResponseWriterTest {

    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";

    private final JsonMapper jsonMapper = JsonMapper.builder()
            .addMixIn(ProblemDetail.class, ProblemDetailJacksonMixin.class)
            .build();

    private final ProblemDetailResponseWriter writer = new ProblemDetailResponseWriter(jsonMapper);

    @Test
    void writesSameBodyAndContentTypeAsGlobalExceptionHandler() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler(new ProblemProperties(URI.create(BASE_URI)));
        MockHttpServletRequest adviceRequest = new MockHttpServletRequest("GET", "/users/alice");
        ResponseEntity<Object> adviceResponse =
                handler.handleApiException(new TestApiException(), new ServletWebRequest(adviceRequest));
        ProblemDetail adviceBody = (ProblemDetail) adviceResponse.getBody();

        ProblemDetail writerBody = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Test detail.");
        writerBody.setType(URI.create(BASE_URI + "#test-conflict"));
        writerBody.setTitle("Test conflict");
        writerBody.setInstance(URI.create("/users/alice"));
        MockHttpServletRequest writerRequest = new MockHttpServletRequest("GET", "/users/alice");
        MockHttpServletResponse writerResponse = new MockHttpServletResponse();

        writer.write(writerRequest, writerResponse, writerBody);

        assertThat(adviceBody).isNotNull();
        assertThat(writerResponse.getStatus())
                .isEqualTo(adviceResponse.getStatusCode().value());
        assertThat(writerResponse.getContentType())
                .isEqualTo(adviceResponse.getHeaders().getContentType().toString());
        assertThat(writerResponse.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(writerResponse.getContentAsString()).isEqualTo(jsonMapper.writeValueAsString(adviceBody));
    }

    @Test
    void setsDefaultTypeAndInstanceWhenMissing() throws Exception {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Missing.");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/missing");
        MockHttpServletResponse response = new MockHttpServletResponse();

        writer.write(request, response, problemDetail);

        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(jsonMapper
                        .readTree(response.getContentAsString())
                        .get("type")
                        .asString())
                .isEqualTo("about:blank");
        assertThat(jsonMapper
                        .readTree(response.getContentAsString())
                        .get("instance")
                        .asString())
                .isEqualTo("/missing");
    }

    static class TestApiException extends ApiException {

        TestApiException() {
            super(HttpStatus.CONFLICT, "test-conflict", "Test conflict", "Test detail.");
        }
    }
}
