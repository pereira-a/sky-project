package com.pereira_a.sky.externalproject.api;

import com.pereira_a.sky.externalproject.service.AddExternalProjectCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body of {@code POST /api/v1/users/{username}/external-projects}.
 */
@Schema(description = "Data for a new external project.")
public record AddExternalProjectRequest(
        @Schema(
                description = "Identifier of the project in the external system, 1 to 200 characters and not"
                        + " blank. It is unique per user and compared with letter case.",
                example = "sky-project")
        @NotBlank
        @Size(max = 200)
        String externalId,

        @Schema(description = "Name of the project, 1 to 120 characters and not blank.", example = "Sky project")
        @NotBlank
        @Size(max = 120)
        String name) {

    public AddExternalProjectCommand toCommand() {
        return new AddExternalProjectCommand(externalId, name);
    }
}
