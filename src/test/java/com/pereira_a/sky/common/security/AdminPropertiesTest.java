package com.pereira_a.sky.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class AdminPropertiesTest {

    private static final String VALID_USERNAME = "test-admin";
    private static final String VALID_PASSWORD_HASH = "{bcrypt}$2a$10$abcdefghijklmnopqrstuv";

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validate_withValidValues_hasNoViolations() {
        AdminProperties properties = new AdminProperties(VALID_USERNAME, VALID_PASSWORD_HASH);

        Set<ConstraintViolation<AdminProperties>> violations = validator.validate(properties);

        assertThat(violations).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void validate_withMissingUsername_rejectsUsername(String username) {
        AdminProperties properties = new AdminProperties(username, VALID_PASSWORD_HASH);

        Set<ConstraintViolation<AdminProperties>> violations = validator.validate(properties);

        assertThat(violations)
                .isNotEmpty()
                .allSatisfy(violation ->
                        assertThat(violation.getPropertyPath().toString()).isEqualTo("username"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void validate_withMissingPasswordHash_rejectsPasswordHash(String passwordHash) {
        AdminProperties properties = new AdminProperties(VALID_USERNAME, passwordHash);

        Set<ConstraintViolation<AdminProperties>> violations = validator.validate(properties);

        assertThat(violations)
                .isNotEmpty()
                .allSatisfy(violation ->
                        assertThat(violation.getPropertyPath().toString()).isEqualTo("passwordHash"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"$2a$10$abc", "plain-text"})
    void validate_withHashWithoutIdPrefix_rejectsPasswordHash(String passwordHash) {
        AdminProperties properties = new AdminProperties(VALID_USERNAME, passwordHash);

        Set<ConstraintViolation<AdminProperties>> violations = validator.validate(properties);

        assertThat(violations)
                .isNotEmpty()
                .allSatisfy(violation ->
                        assertThat(violation.getPropertyPath().toString()).isEqualTo("passwordHash"));
    }

    @Test
    void toString_doesNotContainPasswordHash() {
        AdminProperties properties = new AdminProperties(VALID_USERNAME, VALID_PASSWORD_HASH);

        assertThat(properties.toString()).doesNotContain(VALID_PASSWORD_HASH);
    }
}
