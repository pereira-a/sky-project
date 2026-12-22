package com.pereira_a.sky.user.api;

import com.pereira_a.sky.common.security.Caller;
import com.pereira_a.sky.user.service.UserResult;
import com.pereira_a.sky.user.service.UserService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Users of the API. The admin creates users. Each user owns their external projects.")
public class UserController {

    private final UserService userService;

    @Operation(operationId = "createUser", summary = "Create a user", description = """
                    Only the admin can call this operation. It creates a user with a username, email password and
                    optional name. Username and email are unique, ignoring letter case. A taken username gives 409 with
                    type #username-already-taken. A registered email gives 409 with type #email-already-registered.
                    """)
    @ApiResponse(
            responseCode = "201",
            description = "The user was created.",
            headers = @Header(name = "Location", description = "URL of the created user."),
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class)))
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "406", ref = "#/components/responses/NotAcceptable")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "415", ref = "#/components/responses/UnsupportedMediaType")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResult result = userService.createUser(request.toCommand());
        URI location = UriComponentsBuilder.fromPath("/api/v1/users/{username}")
                .buildAndExpand(result.username())
                .toUri();
        return ResponseEntity.created(location).body(UserResponse.from(result));
    }

    @Operation(operationId = "getUser", summary = "Get a user", description = """
                    The admin can get any user. A user can get only their own user. The username lookup ignores
                    letter case. An unknown username, the user of a different caller and the admin username give
                    404 with type #user-not-found.
                    """)
    @ApiResponse(
            responseCode = "200",
            description = "The user.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class)))
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "406", ref = "#/components/responses/NotAcceptable")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    @GetMapping("/{username}")
    public UserResponse getUser(
            @Parameter(hidden = true) Caller caller,
            @PathVariable @Parameter(description = "Username of the user, ignoring letter case.", example = "alice")
                    String username) {
        return UserResponse.from(userService.getUser(caller, username));
    }

    @Operation(operationId = "deleteUser", summary = "Delete a user", description = """
                    Only the admin can call this operation. A regular user gets 403, also for their own user and for an
                    unknown username. The operation deletes the user and all external projects of the user. The username
                    lookup ignores letter case. An unknown username, a deleted user and the admin username give 404 with
                    type #user-not-found.
                    """)
    @ApiResponse(
            responseCode = "204",
            description = "The user and the external projects of the user were deleted.",
            content = @Content)
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    @DeleteMapping("/{username}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable @Parameter(description = "Username of the user, ignoring letter case.", example = "alice")
                    String username) {
        userService.deleteUser(username);
        return ResponseEntity.noContent().build();
    }
}
