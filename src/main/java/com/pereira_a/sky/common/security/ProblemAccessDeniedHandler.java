package com.pereira_a.sky.common.security;

import com.pereira_a.sky.common.error.ProblemDetailResponseWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * Writes a {@code 403} problem detail when an authenticated caller lacks the required role.
 */
@RequiredArgsConstructor
public class ProblemAccessDeniedHandler implements AccessDeniedHandler {

    static final String DETAIL = "You do not have permission to access this resource.";

    private final ProblemDetailResponseWriter problemDetailResponseWriter;

    @Override
    public void handle(
            HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException)
            throws IOException {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, DETAIL);
        problemDetail.setTitle(HttpStatus.FORBIDDEN.getReasonPhrase());
        problemDetailResponseWriter.write(request, response, problemDetail);
    }
}
