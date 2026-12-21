package com.pereira_a.sky.user.api;

import com.pereira_a.sky.user.service.UserResult;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Response body of the user endpoints. It never contains the password or the password hash.
 */
@Schema(description = "A user. The response never contains the password.")
public record UserResponse(
        @Schema(description = "Username of the user. It never changes.", example = "alice")
        String username,

        @Schema(description = "Email address of the user.", example = "alice@example.com")
        String email,

        @Schema(description = "Name of the user, null when not set.", example = "Alice Smith")
        String name) {

    public static UserResponse from(UserResult result) {
        return new UserResponse(result.username(), result.email(), result.name());
    }
}
