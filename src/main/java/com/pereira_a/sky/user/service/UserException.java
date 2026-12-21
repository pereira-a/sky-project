package com.pereira_a.sky.user.service;

import com.pereira_a.sky.common.error.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Base exception for domain errors of the user feature.
 */
public abstract class UserException extends ApiException {

    protected UserException(HttpStatus status, String slug, String title, String detail) {
        super(status, slug, title, detail);
    }

    protected UserException(HttpStatus status, String slug, String title, String detail, Throwable cause) {
        super(status, slug, title, detail, cause);
    }
}
