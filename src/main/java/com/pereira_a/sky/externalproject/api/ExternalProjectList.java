package com.pereira_a.sky.externalproject.api;

import com.pereira_a.sky.externalproject.service.ExternalProjectResult;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Response body of the list external projects endpoint. ADR-007 wraps collections in an object.
 */
@Schema(description = "The external projects of a user.")
public record ExternalProjectList(
        @ArraySchema(
                arraySchema =
                        @Schema(
                                description = "External projects of the user, ordered by externalId, ascending."
                                        + " The array is empty when the user has no external projects.",
                                examples = "[{\"externalId\": \"sky-project\", \"name\": \"Sky project\"}]"))
        List<ExternalProjectResponse> items) {

    public static ExternalProjectList from(List<ExternalProjectResult> results) {
        return new ExternalProjectList(
                results.stream().map(ExternalProjectResponse::from).toList());
    }
}
