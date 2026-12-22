package com.pereira_a.sky.externalproject.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.pereira_a.sky.common.error.ProblemDetailResponseWriter;
import com.pereira_a.sky.common.security.Caller;
import com.pereira_a.sky.common.security.CredentialsLookup;
import com.pereira_a.sky.common.security.SecurityConfiguration;
import com.pereira_a.sky.externalproject.service.ExternalProjectAlreadyExistsException;
import com.pereira_a.sky.externalproject.service.ExternalProjectResult;
import com.pereira_a.sky.externalproject.service.ExternalProjectService;
import com.pereira_a.sky.fixtures.AddExternalProjectRequestFixtures;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.user.service.UserNotFoundException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResultAssert;

@WebMvcTest(ExternalProjectController.class)
@Import({SecurityConfiguration.class, ProblemDetailResponseWriter.class})
@MockitoBean(types = CredentialsLookup.class)
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
@WithMockUser(username = "alice", roles = "USER")
class ExternalProjectControllerTest {

    private static final String PROJECTS_PATH = "/api/v1/users/alice/external-projects";
    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";

    @MockitoBean
    private ExternalProjectService externalProjectService;

    private final MockMvcTester mvc;

    ExternalProjectControllerTest(@Autowired MockMvcTester mvc) {
        this.mvc = mvc;
    }

    @Test
    void addExternalProject_asOwner_returns201WithLocationAndBodyWithoutIds() {
        when(externalProjectService.addExternalProject(any(), any(), any()))
                .thenReturn(new ExternalProjectResult("sky-project", "Sky project"));

        MvcTestResultAssert result = assertThat(postProject(
                PROJECTS_PATH,
                MediaType.APPLICATION_JSON,
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson()));

        result.hasStatus(HttpStatus.CREATED).hasContentType(MediaType.APPLICATION_JSON);
        result.hasHeader(HttpHeaders.LOCATION, "/api/v1/users/alice/external-projects/sky-project");
        result.bodyJson().extractingPath("$.externalId").asString().isEqualTo("sky-project");
        result.bodyJson().extractingPath("$.name").asString().isEqualTo("Sky project");
        result.bodyJson().extractingPath("$").asMap().containsOnlyKeys("externalId", "name");
    }

    @Test
    void addExternalProject_withReservedCharactersInExternalId_percentEncodesLocation() {
        when(externalProjectService.addExternalProject(any(), any(), any()))
                .thenReturn(new ExternalProjectResult("repo/a b", "Sky project"));

        MvcTestResultAssert result = assertThat(postProject(
                PROJECTS_PATH,
                MediaType.APPLICATION_JSON,
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                        .with("externalId", "repo/a b")
                        .toJson()));

        result.hasStatus(HttpStatus.CREATED);
        result.hasHeader(HttpHeaders.LOCATION, "/api/v1/users/alice/external-projects/repo%2Fa%20b");
    }

    @Test
    void addExternalProject_passesCallerPathUsernameAndCommandToService() {
        when(externalProjectService.addExternalProject(any(), any(), any()))
                .thenReturn(new ExternalProjectResult("sky-project", "Sky project"));

        MvcTestResultAssert result = assertThat(postProject(
                "/api/v1/users/ALICE/external-projects",
                MediaType.APPLICATION_JSON,
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson()));

        result.hasStatus(HttpStatus.CREATED);
        verify(externalProjectService)
                .addExternalProject(
                        new Caller("alice", false),
                        "ALICE",
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .toCommand());
    }

    @Test
    void addExternalProject_withPathUsernameInOtherCase_usesPathValueInLocation() {
        when(externalProjectService.addExternalProject(any(), any(), any()))
                .thenReturn(new ExternalProjectResult("sky-project", "Sky project"));

        MvcTestResultAssert result = assertThat(postProject(
                "/api/v1/users/ALICE/external-projects",
                MediaType.APPLICATION_JSON,
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson()));

        result.hasStatus(HttpStatus.CREATED);
        result.hasHeader(HttpHeaders.LOCATION, "/api/v1/users/ALICE/external-projects/sky-project");
    }

    @ParameterizedTest
    @MethodSource("invalidFields")
    void addExternalProject_withInvalidField_returns400WithOneErrorForThatField(String field, Object value) {
        AddExternalProjectRequestFixtures request = AddExternalProjectRequestFixtures.anAddExternalProjectRequest();
        if (value == null) {
            request.without(field);
        } else {
            request.with(field, value);
        }

        MvcTestResultAssert result =
                assertThat(postProject(PROJECTS_PATH, MediaType.APPLICATION_JSON, request.toJson()));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(PROJECTS_PATH);
        result.bodyJson().extractingPath("$.errors").asArray().hasSize(1);
        result.bodyJson().extractingPath("$.errors[0].field").asString().isEqualTo(field);
        verifyNoInteractions(externalProjectService);
    }

    @Test
    @WithAnonymousUser
    void addExternalProject_withoutCredentials_returns401() {
        MvcTestResultAssert result = assertThat(postProject(
                PROJECTS_PATH,
                MediaType.APPLICATION_JSON,
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson()));

        result.hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        verifyNoInteractions(externalProjectService);
    }

    @Test
    @WithMockUser(username = AdminFixtures.USERNAME, roles = "ADMIN")
    void addExternalProject_asAdmin_returns403() {
        MvcTestResultAssert result = assertThat(postProject(
                PROJECTS_PATH,
                MediaType.APPLICATION_JSON,
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson()));

        result.hasStatus(HttpStatus.FORBIDDEN).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(403);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(PROJECTS_PATH);
        verifyNoInteractions(externalProjectService);
    }

    @Test
    void addExternalProject_whenUserNotFound_returns404UserNotFound() {
        when(externalProjectService.addExternalProject(any(), any(), any())).thenThrow(new UserNotFoundException());

        MvcTestResultAssert result = assertThat(postProject(
                PROJECTS_PATH,
                MediaType.APPLICATION_JSON,
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson()));

        result.hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#user-not-found");
        result.bodyJson().extractingPath("$.title").asString().isEqualTo("User not found");
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("The user does not exist.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(PROJECTS_PATH);
    }

    @Test
    void addExternalProject_whenProjectExists_returns409ExternalProjectAlreadyExists() {
        when(externalProjectService.addExternalProject(any(), any(), any()))
                .thenThrow(new ExternalProjectAlreadyExistsException());

        MvcTestResultAssert result = assertThat(postProject(
                PROJECTS_PATH,
                MediaType.APPLICATION_JSON,
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toJson()));

        result.hasStatus(HttpStatus.CONFLICT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#external-project-already-exists");
        result.bodyJson().extractingPath("$.title").asString().isEqualTo("External project already exists");
        result.bodyJson()
                .extractingPath("$.detail")
                .asString()
                .isEqualTo("The user already has an external project with this external id.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(PROJECTS_PATH);
    }

    @Test
    void listExternalProjects_returns200WithItemsWithoutIds() {
        when(externalProjectService.listExternalProjects(any(), any()))
                .thenReturn(List.of(
                        new ExternalProjectResult("a-project", "A project"),
                        new ExternalProjectResult("b-project", "B project")));

        MvcTestResultAssert result = assertThat(getProjects(PROJECTS_PATH));

        result.hasStatus(HttpStatus.OK).hasContentType(MediaType.APPLICATION_JSON);
        result.bodyJson().extractingPath("$").asMap().containsOnlyKeys("items");
        result.bodyJson().extractingPath("$.items").asArray().hasSize(2);
        result.bodyJson().extractingPath("$.items[0]").asMap().containsOnlyKeys("externalId", "name");
        result.bodyJson().extractingPath("$.items[0].externalId").asString().isEqualTo("a-project");
        result.bodyJson().extractingPath("$.items[1].externalId").asString().isEqualTo("b-project");
    }

    @Test
    void listExternalProjects_withoutProjects_returns200WithEmptyItems() {
        when(externalProjectService.listExternalProjects(any(), any())).thenReturn(List.of());

        MvcTestResultAssert result = assertThat(getProjects(PROJECTS_PATH));

        result.hasStatus(HttpStatus.OK);
        result.bodyJson().extractingPath("$.items").asArray().isEmpty();
    }

    @Test
    void listExternalProjects_passesCallerAndPathUsernameToService() {
        when(externalProjectService.listExternalProjects(any(), any())).thenReturn(List.of());

        MvcTestResultAssert result = assertThat(getProjects("/api/v1/users/ALICE/external-projects"));

        result.hasStatus(HttpStatus.OK);
        verify(externalProjectService).listExternalProjects(new Caller("alice", false), "ALICE");
    }

    @Test
    void listExternalProjects_whenUserNotFound_returns404UserNotFound() {
        when(externalProjectService.listExternalProjects(any(), any())).thenThrow(new UserNotFoundException());

        MvcTestResultAssert result = assertThat(getProjects(PROJECTS_PATH));

        result.hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#user-not-found");
        result.bodyJson().extractingPath("$.title").asString().isEqualTo("User not found");
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("The user does not exist.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(PROJECTS_PATH);
    }

    @Test
    @WithAnonymousUser
    void listExternalProjects_withoutCredentials_returns401() {
        MvcTestResultAssert result = assertThat(getProjects(PROJECTS_PATH));

        result.hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        verifyNoInteractions(externalProjectService);
    }

    private MockMvcTester.MockMvcRequestBuilder postProject(String path, MediaType contentType, String body) {
        return mvc.post().uri(path).contentType(contentType).content(body);
    }

    private MockMvcTester.MockMvcRequestBuilder getProjects(String path) {
        return mvc.get().uri(path);
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(
                Arguments.of("externalId", null),
                Arguments.of("externalId", ""),
                Arguments.of("externalId", "   "),
                Arguments.of("externalId", "a".repeat(201)),
                Arguments.of("name", null),
                Arguments.of("name", ""),
                Arguments.of("name", "   "),
                Arguments.of("name", "a".repeat(121)));
    }
}
