package com.pereira_a.sky.user.service;

/**
 * The created user without the password hash.
 */
public record UserResult(String username, String email, String name) {}
