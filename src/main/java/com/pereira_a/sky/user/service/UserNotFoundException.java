package com.pereira_a.sky.user.service;

import org.springframework.http.HttpStatus;

/**
 * The user does not exist, or the caller may not access this user.
 */
public class UserNotFoundException extends UserException {

    private static final HttpStatus STATUS = HttpStatus.NOT_FOUND;
    private static final String SLUG = "user-not-found";
    private static final String TITLE = "User not found";
    private static final String DETAIL = "The user does not exist.";

    public UserNotFoundException() {
        super(STATUS, SLUG, TITLE, DETAIL);
    }

    public UserNotFoundException(Throwable cause) {
        super(STATUS, SLUG, TITLE, DETAIL, cause);
    }
}
