package com.pereira_a.sky.user.api;

import com.pereira_a.sky.common.validation.MaxUtf8Bytes;
import com.pereira_a.sky.user.service.CreateUserCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request body of {@code POST /api/v1/users}. The password never appears in {@link #toString()}.
 */
@Schema(description = "Data for a new user.")
public record CreateUserRequest(
        @Schema(
                description = "Username of the new user. It is unique, ignoring letter case, and never changes.",
                example = "alice")
        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(
                regexp = "^[A-Za-z0-9][A-Za-z0-9._-]*$",
                message = "must start with a letter or digit and contain only letters, digits, '.', '_' and '-'")
        String username,

        @Schema(
                description = "Email address of the new user. It is unique, ignoring letter case.",
                example = "alice@example.com")
        @NotBlank
        @Email
        @Size(max = 200)
        String email,

        @Schema(
                description = "Password of the new user, 15 to 64 characters and at most 72 bytes in UTF-8.",
                example = "correct-horse-battery")
        @NotNull
        @Size(min = 15, max = 64)
        @MaxUtf8Bytes(max = 72)
        String password,

        @Schema(description = "Name of the new user. Optional.", example = "Alice Smith") @Size(max = 120)
        String name) {

    public CreateUserCommand toCommand() {
        return new CreateUserCommand(username, email, password, name);
    }

    @Override
    public String toString() {
        return "CreateUserRequest{username=" + username + "}";
    }
}
