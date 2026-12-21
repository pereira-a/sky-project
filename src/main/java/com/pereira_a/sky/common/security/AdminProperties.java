package com.pereira_a.sky.common.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "sky.security.admin")
public record AdminProperties(
        @NotBlank(message = "must be set with the SKY_ADMIN_USERNAME environment variable")
        String username,

        @NotBlank(message = "must be set with the SKY_ADMIN_PASSWORD_HASH environment variable")
        @Pattern(regexp = "^\\{[^{}]+\\}.+$", message = "must start with an encoder id, for example \\{bcrypt\\}")
        String passwordHash) {

    @Override
    public String toString() {
        return "AdminProperties{username=" + username + "}";
    }
}
