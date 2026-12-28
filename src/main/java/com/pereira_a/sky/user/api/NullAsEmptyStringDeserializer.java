package com.pereira_a.sky.user.api;

import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.jdk.StringDeserializer;
import tools.jackson.databind.util.AccessPattern;

/**
 * Reads an explicit JSON {@code null} as an empty string, so that validation rejects it. An absent
 * field stays {@code null}.
 */
public class NullAsEmptyStringDeserializer extends StringDeserializer {

    @Override
    public Object getNullValue(DeserializationContext ctxt) {
        return "";
    }

    @Override
    public AccessPattern getNullAccessPattern() {
        return AccessPattern.CONSTANT;
    }

    @Override
    public Object getAbsentValue(DeserializationContext ctxt) {
        return null;
    }
}
