package com.pereira_a.sky.user.service;

import org.springframework.http.HttpStatus;

/**
 * Another request changed the user during the update.
 */
public class UserConcurrentUpdateException extends UserException {

    private static final HttpStatus STATUS = HttpStatus.CONFLICT;
    private static final String SLUG = "user-concurrent-update";
    private static final String TITLE = "User concurrent update";
    private static final String DETAIL =
            "Another request changed the user during this update. Get the user and try again.";

    public UserConcurrentUpdateException() {
        super(STATUS, SLUG, TITLE, DETAIL);
    }

    public UserConcurrentUpdateException(Throwable cause) {
        super(STATUS, SLUG, TITLE, DETAIL, cause);
    }
}
