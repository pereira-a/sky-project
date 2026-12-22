package com.pereira_a.sky.externalproject.service;

/**
 * An external project of a user, without the internal id and the user id.
 */
public record ExternalProjectResult(String externalId, String name) {}
