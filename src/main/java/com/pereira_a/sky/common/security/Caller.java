package com.pereira_a.sky.common.security;

/**
 * The authenticated caller of a request, used by controllers for ownership checks.
 */
public record Caller(String username, boolean admin) {

    /**
     * Returns {@code true} when this caller is an admin or the username matches this caller's
     * username, ignoring case.
     */
    public boolean canAccess(String username) {
        return admin || this.username.equalsIgnoreCase(username);
    }

    /**
     * Returns {@code true} when this caller is not an admin and the username matches this caller's
     * username, ignoring case.
     */
    public boolean isSelf(String username) {
        return !admin && this.username.equalsIgnoreCase(username);
    }
}
