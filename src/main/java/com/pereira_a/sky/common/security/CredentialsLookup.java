package com.pereira_a.sky.common.security;

import java.util.Optional;

/**
 * Source of stored user credentials for authentication.
 */
public interface CredentialsLookup {

    /**
     * Returns the stored credentials for the username, ignoring case, or empty when no user matches.
     */
    Optional<Credentials> findByUsername(String username);

    /**
     * Stored username and password hash of a user.
     */
    record Credentials(String username, String passwordHash) {

        /**
         * Returns a description that omits the password hash.
         */
        @Override
        public String toString() {
            return "Credentials{username=" + username + "}";
        }
    }
}
