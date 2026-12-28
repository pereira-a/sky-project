package com.pereira_a.sky.user.service;

/**
 * Input for {@link UserService#updateUser}. A null name clears the name. A null password keeps the
 * stored password. The password is plain text and never appears in {@link #toString()}.
 */
public record UpdateUserCommand(String email, String name, String password) {

    @Override
    public String toString() {
        return "UpdateUserCommand{passwordPresent=" + (password != null) + "}";
    }
}
