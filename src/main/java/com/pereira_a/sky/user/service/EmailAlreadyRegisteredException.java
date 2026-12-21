package com.pereira_a.sky.user.service;

import org.springframework.http.HttpStatus;

/**
 * The email is already registered, ignoring letter case.
 */
public class EmailAlreadyRegisteredException extends UserException {

    private static final HttpStatus STATUS = HttpStatus.CONFLICT;
    private static final String SLUG = "email-already-registered";
    private static final String TITLE = "Email already registered";
    private static final String DETAIL = "The email is already registered.";

    public EmailAlreadyRegisteredException() {
        super(STATUS, SLUG, TITLE, DETAIL);
    }

    public EmailAlreadyRegisteredException(Throwable cause) {
        super(STATUS, SLUG, TITLE, DETAIL, cause);
    }
}
