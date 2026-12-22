package com.pereira_a.sky.externalproject.service;

import com.pereira_a.sky.common.error.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Base exception for domain errors of the external project feature.
 */
public abstract class ExternalProjectException extends ApiException {

    protected ExternalProjectException(HttpStatus status, String slug, String title, String detail) {
        super(status, slug, title, detail);
    }

    protected ExternalProjectException(HttpStatus status, String slug, String title, String detail, Throwable cause) {
        super(status, slug, title, detail, cause);
    }
}
