package com.pereira_a.sky.common.error;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RequiredArgsConstructor
@RestControllerAdvice
@EnableConfigurationProperties(ProblemProperties.class)
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String VALIDATION_FAILED_DETAIL = "Request validation failed.";
    private static final String UNREADABLE_BODY_DETAIL = "Request body is malformed or contains invalid fields.";
    private static final String TYPE_MISMATCH_DETAIL = "Request parameter has an invalid value.";
    private static final String GENERIC_UNEXPECTED_DETAIL = "An unexpected error occurred.";

    private final ProblemProperties problemProperties;

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Object> handleApiException(ApiException ex, WebRequest request) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getDetail());
        problemDetail.setType(URI.create(problemProperties.baseUri() + "#" + ex.getSlug()));
        problemDetail.setTitle(ex.getTitle());
        return handleExceptionInternal(ex, problemDetail, new HttpHeaders(), ex.getStatus(), request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpectedException(Exception ex, WebRequest request) {
        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, GENERIC_UNEXPECTED_DETAIL);
        return handleExceptionInternal(
                ex, problemDetail, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldValidationError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldValidationError(error.getField(), error.getDefaultMessage()))
                .toList();
        return handleValidationErrors(ex, headers, status, request, errors);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldValidationError> errors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            String field = result.getMethodParameter().getParameterName();
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                errors.add(new FieldValidationError(field, error.getDefaultMessage()));
            }
        }
        return handleValidationErrors(ex, headers, status, request, errors);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, UNREADABLE_BODY_DETAIL);
        return handleExceptionInternal(ex, problemDetail, headers, status, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, TYPE_MISMATCH_DETAIL);
        return handleExceptionInternal(ex, problemDetail, headers, status, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ProblemDetail problemDetail =
                body instanceof ProblemDetail detail ? detail : ProblemDetail.forStatus(statusCode);
        if (problemDetail.getType() == null) {
            problemDetail.setType(URI.create("about:blank"));
        }
        String path = requestPath(request);
        if (problemDetail.getInstance() == null) {
            problemDetail.setInstance(URI.create(path));
        }
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.putAll(headers);
        responseHeaders.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        logException(ex, statusCode, path);
        return super.handleExceptionInternal(ex, problemDetail, responseHeaders, statusCode, request);
    }

    private ResponseEntity<Object> handleValidationErrors(
            Exception ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request,
            List<FieldValidationError> errors) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, VALIDATION_FAILED_DETAIL);
        problemDetail.setProperty("errors", errors);
        return handleExceptionInternal(ex, problemDetail, headers, status, request);
    }

    private void logException(Exception ex, HttpStatusCode statusCode, String path) {
        if (statusCode.is5xxServerError()) {
            log.error(
                    "Request {} failed with status {} due to {}",
                    path,
                    statusCode.value(),
                    ex.getClass().getSimpleName(),
                    ex);
        } else {
            log.warn(
                    "Request {} failed with status {} due to {}",
                    path,
                    statusCode.value(),
                    ex.getClass().getSimpleName());
        }
    }

    private static String requestPath(WebRequest request) {
        if (request instanceof ServletWebRequest servletWebRequest) {
            return servletWebRequest.getRequest().getRequestURI();
        }
        return request.getDescription(false);
    }
}
