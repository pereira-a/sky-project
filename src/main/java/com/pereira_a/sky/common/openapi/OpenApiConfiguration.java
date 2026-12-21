package com.pereira_a.sky.common.openapi;

import com.pereira_a.sky.common.error.ProblemProperties;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the OpenAPI document metadata, the HTTP Basic security scheme, the problem schemas and
 * the reusable error responses.
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    private static final String PROBLEM_JSON = "application/problem+json";
    private static final String PROBLEM_DETAIL = "ProblemDetail";
    private static final String VALIDATION_PROBLEM = "ValidationProblem";

    @Bean
    OpenAPI skyOpenApi(ProblemProperties problemProperties) {
        return new OpenAPI()
                .info(new Info()
                        .title("Sky project API")
                        .version("v1")
                        .description("REST API for users and their external projects. Every operation needs HTTP Basic"
                                + " authentication. Errors are RFC 9457 problem details. The problem catalogue lists"
                                + " the problem types: " + problemProperties.baseUri()))
                .servers(List.of(new Server().url("/").description("This server")))
                .components(new Components()
                        .addSecuritySchemes(
                                "basicAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("basic")
                                        .description("HTTP Basic authentication with the username and password."))
                        .addSchemas(PROBLEM_DETAIL, problemDetailSchema())
                        .addSchemas(VALIDATION_PROBLEM, validationProblemSchema())
                        .addResponses(
                                "BadRequest",
                                problemResponse(
                                        "The request is malformed, has unknown fields or fails validation. The `errors`"
                                                + " member lists each invalid field.",
                                        VALIDATION_PROBLEM))
                        .addResponses(
                                "Unauthorized",
                                problemResponse(
                                        "Credentials are missing or wrong. The response has the"
                                                + " `WWW-Authenticate` header.",
                                        PROBLEM_DETAIL))
                        .addResponses(
                                "Forbidden",
                                problemResponse(
                                        "The caller does not have the role that the operation needs.", PROBLEM_DETAIL))
                        .addResponses(
                                "NotFound",
                                problemResponse(
                                        "The resource or route does not exist, or belongs to a different user.",
                                        PROBLEM_DETAIL))
                        .addResponses(
                                "NotAcceptable",
                                problemResponse("The client does not accept `application/json`.", PROBLEM_DETAIL))
                        .addResponses(
                                "Conflict",
                                problemResponse(
                                        "The request conflicts with stored data. The `type` member identifies the"
                                                + " problem in the problem catalogue.",
                                        PROBLEM_DETAIL))
                        .addResponses(
                                "UnsupportedMediaType",
                                problemResponse("The request body is not `application/json`.", PROBLEM_DETAIL))
                        .addResponses(
                                "InternalServerError",
                                problemResponse("An unexpected error occurred.", PROBLEM_DETAIL)))
                .addSecurityItem(new SecurityRequirement().addList("basicAuth"));
    }

    private static Schema<Object> problemDetailSchema() {
        Schema<Object> schema = new ObjectSchema();
        addProblemProperties(schema);
        schema.required(List.of("type", "title", "status"));
        return schema;
    }

    private static Schema<Object> validationProblemSchema() {
        Schema<Object> errorSchema = new ObjectSchema();
        errorSchema.description("One invalid field and its message.");
        errorSchema.addProperty("field", new StringSchema().description("Name of the invalid field."));
        errorSchema.addProperty("message", new StringSchema().description("Validation message for the field."));
        errorSchema.required(List.of("field", "message"));

        ArraySchema errorsSchema = new ArraySchema();
        errorsSchema.description("Each invalid field and its message.");
        errorsSchema.items(errorSchema);

        Schema<Object> schema = new ObjectSchema();
        addProblemProperties(schema);
        schema.addProperty("errors", errorsSchema);
        schema.required(List.of("type", "title", "status"));
        return schema;
    }

    private static void addProblemProperties(Schema<Object> schema) {
        schema.addProperty(
                "type", new StringSchema().format("uri").description("URI that identifies the problem type."));
        schema.addProperty(
                "title", new StringSchema().description("Short, human-readable summary of the problem type."));
        schema.addProperty("status", new IntegerSchema().format("int32").description("HTTP status code."));
        schema.addProperty("detail", new StringSchema().description("Human-readable explanation for this occurrence."));
        schema.addProperty(
                "instance",
                new StringSchema().format("uri-reference").description("Request path that caused the error."));
    }

    private static ApiResponse problemResponse(String description, String schemaName) {
        return new ApiResponse()
                .description(description)
                .content(new Content()
                        .addMediaType(
                                PROBLEM_JSON,
                                new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + schemaName))));
    }
}
