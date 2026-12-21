package com.pereira_a.sky.common.openapi;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.core.util.Yaml31;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OpenApiConventionsTest {

    private static final Path SPEC_FILE = Path.of("docs/api/openapi.yaml");
    private static final String RESPONSE_REF_PREFIX = "#/components/responses/";
    private static final String SCHEMA_REF_PREFIX = "#/components/schemas/";

    private OpenAPI spec;
    private List<Operation> operations;

    @BeforeEach
    void setUp() throws IOException {
        spec = Yaml31.mapper().readValue(Files.readString(SPEC_FILE, StandardCharsets.UTF_8), OpenAPI.class);
        operations = spec.getPaths().values().stream()
                .flatMap(pathItem -> pathItem.readOperations().stream())
                .toList();
    }

    @Test
    void spec_containsCreateUserOperation() {
        assertThat(operations).extracting(Operation::getOperationId).contains("createUser");
    }

    @Test
    void everyOperation_hasOperationIdTagSummaryAndDescription() {
        assertThat(operations).allSatisfy(operation -> {
            assertThat(operation.getOperationId()).isNotBlank();
            assertThat(operation.getTags()).isNotEmpty();
            assertThat(operation.getTags()).allSatisfy(tag -> assertThat(tag).isNotBlank());
            assertThat(operation.getSummary()).isNotBlank();
            assertThat(operation.getDescription()).isNotBlank();
        });
    }

    @Test
    void everyOperation_documents401() {
        assertThat(operations)
                .allSatisfy(operation -> assertThat(operation.getResponses()).containsKey("401"));
    }

    @Test
    void everyErrorResponse_usesProblemJson() {
        List<ApiResponse> errorResponses = operations.stream()
                .flatMap(operation -> operation.getResponses().entrySet().stream())
                .filter(entry ->
                        entry.getKey().startsWith("4") || entry.getKey().startsWith("5"))
                .map(entry -> resolveResponse(entry.getValue()))
                .toList();

        assertThat(errorResponses)
                .isNotEmpty()
                .allSatisfy(response ->
                        assertThat(response.getContent().keySet()).containsExactly("application/problem+json"));
    }

    @Test
    void everyBodyField_hasDescription() {
        assertThat(bodySchemas()).isNotEmpty().allSatisfy(schema -> {
            assertThat(schema.getProperties()).isNotNull().isNotEmpty();
            assertThat(schema.getProperties().values())
                    .allSatisfy(
                            property -> assertThat(property.getDescription()).isNotBlank());
        });
    }

    private List<Schema<?>> bodySchemas() {
        Stream<Schema<?>> requestSchemas = operations.stream()
                .map(Operation::getRequestBody)
                .filter(Objects::nonNull)
                .flatMap(requestBody -> requestBody.getContent().values().stream())
                .map(MediaType::getSchema)
                .map(this::resolveSchema);
        Stream<Schema<?>> responseSchemas = operations.stream()
                .flatMap(operation -> operation.getResponses().values().stream())
                .map(this::resolveResponse)
                .filter(response -> response.getContent() != null)
                .flatMap(response -> response.getContent().values().stream())
                .map(MediaType::getSchema)
                .map(this::resolveSchema);
        return Stream.concat(requestSchemas, responseSchemas).toList();
    }

    private ApiResponse resolveResponse(ApiResponse response) {
        if (response.get$ref() == null) {
            return response;
        }
        String name = response.get$ref().substring(RESPONSE_REF_PREFIX.length());
        return spec.getComponents().getResponses().get(name);
    }

    private Schema<?> resolveSchema(Schema<?> schema) {
        if (schema.get$ref() == null) {
            return schema;
        }
        String name = schema.get$ref().substring(SCHEMA_REF_PREFIX.length());
        return spec.getComponents().getSchemas().get(name);
    }
}
