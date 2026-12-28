package com.pereira_a.sky.fixtures;

import com.pereira_a.sky.user.service.UpdateUserCommand;
import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

public final class UpdateUserRequestFixtures {

    private final Map<String, Object> fields = new LinkedHashMap<>();

    private UpdateUserRequestFixtures() {
        fields.put("email", "alice.new@example.com");
        fields.put("name", "Alice Smith");
        fields.put("password", "new-correct-horse-battery");
    }

    public static UpdateUserRequestFixtures anUpdateUserRequest() {
        return new UpdateUserRequestFixtures();
    }

    public UpdateUserRequestFixtures with(String field, Object value) {
        fields.put(field, value);
        return this;
    }

    public UpdateUserRequestFixtures without(String field) {
        fields.remove(field);
        return this;
    }

    public String toJson() {
        return JsonMapper.shared().writeValueAsString(fields);
    }

    public UpdateUserCommand toCommand() {
        return new UpdateUserCommand(
                (String) fields.get("email"), (String) fields.get("name"), (String) fields.get("password"));
    }
}
