package com.pereira_a.sky.fixtures;

import com.pereira_a.sky.externalproject.persistence.ExternalProjectEntity;
import org.springframework.test.util.ReflectionTestUtils;

public final class ExternalProjectFixtures {

    private Long id;
    private Long userId = 1L;
    private String externalId = "project-1";
    private String name = "Project One";

    private ExternalProjectFixtures() {}

    public static ExternalProjectFixtures anExternalProject() {
        return new ExternalProjectFixtures();
    }

    public ExternalProjectFixtures withId(Long id) {
        this.id = id;
        return this;
    }

    public ExternalProjectFixtures withUserId(Long userId) {
        this.userId = userId;
        return this;
    }

    public ExternalProjectFixtures withExternalId(String externalId) {
        this.externalId = externalId;
        return this;
    }

    public ExternalProjectFixtures withName(String name) {
        this.name = name;
        return this;
    }

    public ExternalProjectEntity build() {
        ExternalProjectEntity entity = new ExternalProjectEntity(userId, externalId, name);
        if (id != null) {
            ReflectionTestUtils.setField(entity, "id", id);
        }
        return entity;
    }
}
