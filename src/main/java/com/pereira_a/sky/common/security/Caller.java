package com.pereira_a.sky.common.security;

public record Caller(String username, boolean admin) {

    public boolean canAccess(String username) {
        return admin || this.username.equalsIgnoreCase(username);
    }
}
