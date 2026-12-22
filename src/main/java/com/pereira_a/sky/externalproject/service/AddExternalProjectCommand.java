package com.pereira_a.sky.externalproject.service;

/**
 * Input for {@link ExternalProjectService#addExternalProject}.
 */
public record AddExternalProjectCommand(String externalId, String name) {}
