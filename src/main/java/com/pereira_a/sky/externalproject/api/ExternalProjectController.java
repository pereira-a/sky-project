package com.pereira_a.sky.externalproject.api;

import com.pereira_a.sky.common.security.Caller;
import com.pereira_a.sky.externalproject.service.ExternalProjectResult;
import com.pereira_a.sky.externalproject.service.ExternalProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/users/{username}/external-projects")
@RequiredArgsConstructor
@Tag(
        name = "External projects",
        description = "External projects of a user. A user adds external projects to their own user. The"
                + " externalId identifies a project of a user.")
public class ExternalProjectController {

    private final ExternalProjectService externalProjectService;

    @Operation(operationId = "addExternalProject", summary = "Add an external project", description = """
                    Only a user can call this operation, and only for their own user. The admin gets 403 for any
                    username. The username lookup ignores letter case. The externalId is unique per user and is
                    compared with letter case. Another user, an unknown username and the admin username give 404
                    with type #user-not-found. An externalId that the user already has gives 409 with type
                    #external-project-already-exists.
                    """)
    @ApiResponse(
            responseCode = "201",
            description = "The external project was added.",
            headers = @Header(name = "Location", description = "URL of the added external project."),
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ExternalProjectResponse.class)))
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "406", ref = "#/components/responses/NotAcceptable")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "415", ref = "#/components/responses/UnsupportedMediaType")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    @PostMapping
    public ResponseEntity<ExternalProjectResponse> addExternalProject(
            @Parameter(hidden = true) Caller caller,
            @PathVariable
                    @Parameter(
                            description = "Username of the user, ignoring letter case. It must be the username of"
                                    + " the caller.",
                            example = "alice")
                    String username,
            @Valid @RequestBody AddExternalProjectRequest request) {
        ExternalProjectResult result = externalProjectService.addExternalProject(caller, username, request.toCommand());
        URI location = UriComponentsBuilder.fromPath("/api/v1/users/{username}/external-projects/{externalId}")
                .encode()
                .buildAndExpand(username, result.externalId())
                .toUri();
        return ResponseEntity.created(location).body(ExternalProjectResponse.from(result));
    }
}
