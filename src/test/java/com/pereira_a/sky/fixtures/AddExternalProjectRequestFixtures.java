package com.pereira_a.sky.fixtures;

import com.pereira_a.sky.externalproject.service.AddExternalProjectCommand;
import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

public final class AddExternalProjectRequestFixtures {

    private final Map<String, Object> fields = new LinkedHashMap<>();

    private AddExternalProjectRequestFixtures() {
        fields.put("externalId", "sky-project");
        fields.put("name", "Sky project");
    }

    public static AddExternalProjectRequestFixtures anAddExternalProjectRequest() {
        return new AddExternalProjectRequestFixtures();
    }

    public AddExternalProjectRequestFixtures with(String field, Object value) {
        fields.put(field, value);
        return this;
    }

    public AddExternalProjectRequestFixtures without(String field) {
        fields.remove(field);
        return this;
    }

    public String toJson() {
        return JsonMapper.shared().writeValueAsString(fields);
    }

    public AddExternalProjectCommand toCommand() {
        return new AddExternalProjectCommand((String) fields.get("externalId"), (String) fields.get("name"));
    }
}
