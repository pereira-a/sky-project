package com.pereira_a.sky.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MaxUtf8BytesValidatorTest {

    private MaxUtf8BytesValidator validator;

    @BeforeEach
    void setUp() throws NoSuchFieldException {
        MaxUtf8Bytes annotation = Sample.class.getDeclaredField("value").getAnnotation(MaxUtf8Bytes.class);
        validator = new MaxUtf8BytesValidator();
        validator.initialize(annotation);
    }

    @Test
    void isValid_withNull_returnsTrue() {
        assertThat(validator.isValid(null, null)).isTrue();
    }

    @Test
    void isValid_atByteLimit_returnsTrue() {
        assertThat(validator.isValid("éé", null)).isTrue();
    }

    @Test
    void isValid_withMultiByteTextAboveLimit_returnsFalse() {
        assertThat(validator.isValid("ééé", null)).isFalse();
    }

    private record Sample(@MaxUtf8Bytes(max = 4) String value) {}
}
