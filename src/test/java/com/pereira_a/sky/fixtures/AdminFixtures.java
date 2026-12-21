package com.pereira_a.sky.fixtures;

public final class AdminFixtures {

    public static final String USERNAME = "test-admin";
    public static final String PASSWORD = "test-admin-password";
    public static final String PASSWORD_HASH = "{bcrypt}$2a$10$w.0Rm3Fqx1u5vJGMi3y58uxEmr4Vkn9ZsOjtL85311J2zePwTIkRC";
    public static final String USERNAME_PROPERTY = "sky.security.admin.username=" + USERNAME;
    public static final String PASSWORD_HASH_PROPERTY = "sky.security.admin.password-hash=" + PASSWORD_HASH;

    private AdminFixtures() {}
}
