package com.pereira_a.sky.user.api;

import com.pereira_a.sky.common.validation.MaxUtf8Bytes;
import com.pereira_a.sky.user.service.UpdateUserCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * Request body of {@code PUT /api/v1/users/{username}}. An absent password is {@code null}. An
 * explicit {@code null} password fails validation. The password never appears in {@link #toString()}.
 */
@Schema(description = "New data for a user. The username cannot change.")
public record UpdateUserRequest(
        @Schema(
                description = "New email address of the user. It is unique, ignoring letter case.",
                example = "alice@example.com")
        @NotBlank
        @Email
        @Size(max = 200)
        String email,

        @Schema(
                description = "New name of the user. Optional. An absent or null name clears the name.",
                example = "Alice Smith")
        @Size(max = 120)
        String name,

        @Schema(
                description = "New password of the user, 15 to 64 characters and at most 72 bytes in UTF-8. Optional."
                        + " An absent password keeps the current password. A null password is not valid.",
                example = "correct-horse-battery")
        @JsonDeserialize(using = NullAsEmptyStringDeserializer.class)
        @Size(min = 15, max = 64)
        @MaxUtf8Bytes(max = 72)
        String password) {

    public UpdateUserCommand toCommand() {
        return new UpdateUserCommand(email, name, password);
    }

    @Override
    public String toString() {
        return "UpdateUserRequest{passwordPresent=" + (password != null) + "}";
    }
}
