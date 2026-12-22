package com.pereira_a.sky.externalproject.service;

import org.springframework.http.HttpStatus;

/**
 * The user already has an external project with the same external id.
 */
public class ExternalProjectAlreadyExistsException extends ExternalProjectException {

    private static final HttpStatus STATUS = HttpStatus.CONFLICT;
    private static final String SLUG = "external-project-already-exists";
    private static final String TITLE = "External project already exists";
    private static final String DETAIL = "The user already has an external project with this external id.";

    public ExternalProjectAlreadyExistsException() {
        super(STATUS, SLUG, TITLE, DETAIL);
    }

    public ExternalProjectAlreadyExistsException(Throwable cause) {
        super(STATUS, SLUG, TITLE, DETAIL, cause);
    }
}
