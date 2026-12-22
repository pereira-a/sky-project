package com.pereira_a.sky.user.service;

/**
 * A user without the password hash.
 */
public record UserResult(String username, String email, String name) {}
