package com.pereira_a.sky.externalproject.api;

import com.pereira_a.sky.externalproject.service.ExternalProjectResult;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Response body of the external project endpoints. It never contains the internal id or the user id.
 */
@Schema(description = "An external project of a user.")
public record ExternalProjectResponse(
        @Schema(
                description = "Identifier of the project in the external system. It is unique per user.",
                example = "sky-project")
        String externalId,

        @Schema(description = "Name of the project.", example = "Sky project")
        String name) {

    public static ExternalProjectResponse from(ExternalProjectResult result) {
        return new ExternalProjectResponse(result.externalId(), result.name());
    }
}
