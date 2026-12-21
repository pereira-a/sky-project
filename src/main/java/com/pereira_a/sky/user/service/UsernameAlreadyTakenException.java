package com.pereira_a.sky.user.service;

import org.springframework.http.HttpStatus;

/**
 * The username is already taken, ignoring letter case, or it is the admin username.
 */
public class UsernameAlreadyTakenException extends UserException {

    private static final HttpStatus STATUS = HttpStatus.CONFLICT;
    private static final String SLUG = "username-already-taken";
    private static final String TITLE = "Username already taken";
    private static final String DETAIL = "The username is already taken.";

    public UsernameAlreadyTakenException() {
        super(STATUS, SLUG, TITLE, DETAIL);
    }

    public UsernameAlreadyTakenException(Throwable cause) {
        super(STATUS, SLUG, TITLE, DETAIL, cause);
    }
}
