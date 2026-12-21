package com.pereira_a.sky.common.security;

import java.util.Optional;

public interface CredentialsLookup {

    Optional<Credentials> findByUsername(String username);

    record Credentials(String username, String passwordHash) {

        @Override
        public String toString() {
            return "Credentials{username=" + username + "}";
        }
    }
}
