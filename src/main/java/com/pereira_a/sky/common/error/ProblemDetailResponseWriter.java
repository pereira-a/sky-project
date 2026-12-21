package com.pereira_a.sky.common.error;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class ProblemDetailResponseWriter {

    private final JsonMapper jsonMapper;

    public void write(HttpServletRequest request, HttpServletResponse response, ProblemDetail problemDetail)
            throws IOException {
        if (problemDetail.getType() == null) {
            problemDetail.setType(URI.create("about:blank"));
        }
        if (problemDetail.getInstance() == null) {
            problemDetail.setInstance(URI.create(request.getRequestURI()));
        }
        response.setStatus(problemDetail.getStatus());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), problemDetail);
    }
}
