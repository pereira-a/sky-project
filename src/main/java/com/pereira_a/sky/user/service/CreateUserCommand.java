package com.pereira_a.sky.user.service;

/**
 * Input for {@link UserService#createUser(CreateUserCommand)}. The password is plain text and
 * never appears in {@link #toString()}.
 */
public record CreateUserCommand(String username, String email, String password, String name) {

    @Override
    public String toString() {
        return "CreateUserCommand{username=" + username + "}";
    }
}
