package com.pereira_a.sky.fixtures;

import com.pereira_a.sky.user.persistence.UserEntity;
import org.springframework.test.util.ReflectionTestUtils;

public final class UserFixtures {

    private Long id;
    private String email = "alice@example.com";
    private String username = "alice";
    private String passwordHash = "{bcrypt}fixture-password-hash";
    private String name = "Alice";

    private UserFixtures() {}

    public static UserFixtures aUser() {
        return new UserFixtures();
    }

    public UserFixtures withId(Long id) {
        this.id = id;
        return this;
    }

    public UserFixtures withEmail(String email) {
        this.email = email;
        return this;
    }

    public UserFixtures withUsername(String username) {
        this.username = username;
        return this;
    }

    public UserFixtures withPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
        return this;
    }

    public UserFixtures withName(String name) {
        this.name = name;
        return this;
    }

    public UserEntity build() {
        UserEntity entity = new UserEntity(email, username, passwordHash);
        entity.setName(name);
        if (id != null) {
            ReflectionTestUtils.setField(entity, "id", id);
        }
        return entity;
    }
}
