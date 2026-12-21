package com.pereira_a.sky.fixtures;

import com.pereira_a.sky.user.service.CreateUserCommand;
import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

public final class CreateUserRequestFixtures {

    private final Map<String, Object> fields = new LinkedHashMap<>();

    private CreateUserRequestFixtures() {
        fields.put("username", "alice");
        fields.put("email", "alice@example.com");
        fields.put("password", "correct-horse-battery");
        fields.put("name", "Alice");
    }

    public static CreateUserRequestFixtures aCreateUserRequest() {
        return new CreateUserRequestFixtures();
    }

    public CreateUserRequestFixtures with(String field, Object value) {
        fields.put(field, value);
        return this;
    }

    public CreateUserRequestFixtures without(String field) {
        fields.remove(field);
        return this;
    }

    public String toJson() {
        return JsonMapper.shared().writeValueAsString(fields);
    }

    public CreateUserCommand toCommand() {
        return new CreateUserCommand(
                (String) fields.get("username"), (String) fields.get("email"), (String) fields.get("password"), (String)
                        fields.get("name"));
    }
}
