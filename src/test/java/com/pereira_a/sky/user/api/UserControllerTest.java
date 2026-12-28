package com.pereira_a.sky.user.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.pereira_a.sky.common.error.ProblemDetailResponseWriter;
import com.pereira_a.sky.common.security.Caller;
import com.pereira_a.sky.common.security.CredentialsLookup;
import com.pereira_a.sky.common.security.SecurityConfiguration;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.CreateUserRequestFixtures;
import com.pereira_a.sky.fixtures.UpdateUserRequestFixtures;
import com.pereira_a.sky.user.service.CreateUserCommand;
import com.pereira_a.sky.user.service.EmailAlreadyRegisteredException;
import com.pereira_a.sky.user.service.UpdateUserCommand;
import com.pereira_a.sky.user.service.UserConcurrentUpdateException;
import com.pereira_a.sky.user.service.UserNotFoundException;
import com.pereira_a.sky.user.service.UserResult;
import com.pereira_a.sky.user.service.UserService;
import com.pereira_a.sky.user.service.UsernameAlreadyTakenException;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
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

@WebMvcTest(UserController.class)
@Import({SecurityConfiguration.class, ProblemDetailResponseWriter.class})
@MockitoBean(types = CredentialsLookup.class)
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
@WithMockUser(username = AdminFixtures.USERNAME, roles = "ADMIN")
class UserControllerTest {

    private static final String USERS_PATH = "/api/v1/users";
    private static final String BASE_URI = "https://github.com/pereira-a/sky-project/blob/main/docs/api/problems.md";

    @MockitoBean
    private UserService userService;

    private final MockMvcTester mvc;

    UserControllerTest(@Autowired MockMvcTester mvc) {
        this.mvc = mvc;
    }

    @Test
    void createUser_asAdmin_returns201WithLocationAndBodyWithoutPassword() {
        when(userService.createUser(any())).thenReturn(new UserResult("alice", "alice@example.com", "Alice"));

        MvcTestResultAssert result = assertThat(
                postUser(CreateUserRequestFixtures.aCreateUserRequest().toJson()));

        result.hasStatus(HttpStatus.CREATED).hasContentType(MediaType.APPLICATION_JSON);
        result.hasHeader(HttpHeaders.LOCATION, "/api/v1/users/alice");
        result.bodyJson().extractingPath("$.username").asString().isEqualTo("alice");
        result.bodyJson().extractingPath("$.email").asString().isEqualTo("alice@example.com");
        result.bodyJson().extractingPath("$.name").asString().isEqualTo("Alice");
        result.bodyText().doesNotContain("correct-horse-battery").doesNotContain("password");
    }

    @Test
    void createUser_withoutName_returnsNullName() {
        when(userService.createUser(any())).thenReturn(new UserResult("alice", "alice@example.com", null));

        MvcTestResultAssert result = assertThat(postUser(
                CreateUserRequestFixtures.aCreateUserRequest().without("name").toJson()));

        result.hasStatus(HttpStatus.CREATED).hasContentType(MediaType.APPLICATION_JSON);
        result.bodyJson().extractingPath("$.name").isNull();
    }

    @Test
    void createUser_passesRequestFieldsToService() {
        when(userService.createUser(any())).thenReturn(new UserResult("alice", "alice@example.com", "Alice"));
        ArgumentCaptor<CreateUserCommand> command = ArgumentCaptor.forClass(CreateUserCommand.class);

        MvcTestResultAssert result = assertThat(
                postUser(CreateUserRequestFixtures.aCreateUserRequest().toJson()));

        result.hasStatus(HttpStatus.CREATED).hasContentType(MediaType.APPLICATION_JSON);
        verify(userService).createUser(command.capture());
        assertThat(command.getValue())
                .isEqualTo(CreateUserRequestFixtures.aCreateUserRequest().toCommand());
    }

    @ParameterizedTest
    @MethodSource("invalidFields")
    void createUser_withInvalidField_returns400WithOneErrorForThatField(String field, Object value) {
        CreateUserRequestFixtures request = CreateUserRequestFixtures.aCreateUserRequest();
        if (value == null) {
            request.without(field);
        } else {
            request.with(field, value);
        }
        String password = "password".equals(field) ? (String) value : "correct-horse-battery";

        MvcTestResultAssert result = assertThat(postUser(request.toJson()));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(400);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH);
        result.bodyJson().extractingPath("$.errors").asArray().hasSize(1);
        result.bodyJson().extractingPath("$.errors[0].field").asString().isEqualTo(field);
        if (password != null) {
            result.bodyText().doesNotContain(password);
        }
    }

    @Test
    @WithAnonymousUser
    void createUser_withoutCredentials_returns401() {
        MvcTestResultAssert result = assertThat(
                postUser(CreateUserRequestFixtures.aCreateUserRequest().toJson()));

        result.hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(401);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH);
    }

    @Test
    @WithMockUser(username = "bob", roles = "USER")
    void createUser_asRegularUser_returns403() {
        MvcTestResultAssert result = assertThat(
                postUser(CreateUserRequestFixtures.aCreateUserRequest().toJson()));

        result.hasStatus(HttpStatus.FORBIDDEN).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(403);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH);
    }

    @Test
    void createUser_withTakenUsername_returns409UsernameAlreadyTaken() {
        when(userService.createUser(any())).thenThrow(new UsernameAlreadyTakenException());

        MvcTestResultAssert result = assertThat(
                postUser(CreateUserRequestFixtures.aCreateUserRequest().toJson()));

        result.hasStatus(HttpStatus.CONFLICT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#username-already-taken");
        result.bodyJson().extractingPath("$.status").isEqualTo(409);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH);
    }

    @Test
    void createUser_withRegisteredEmail_returns409EmailAlreadyRegistered() {
        when(userService.createUser(any())).thenThrow(new EmailAlreadyRegisteredException());

        MvcTestResultAssert result = assertThat(
                postUser(CreateUserRequestFixtures.aCreateUserRequest().toJson()));

        result.hasStatus(HttpStatus.CONFLICT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#email-already-registered");
        result.bodyJson().extractingPath("$.status").isEqualTo(409);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH);
    }

    @Test
    void getUser_returns200WithUserResponseWithoutPassword() {
        when(userService.getUser(any(), eq("alice"))).thenReturn(new UserResult("alice", "alice@example.com", "Alice"));

        MvcTestResultAssert result = assertThat(getUser("alice"));

        result.hasStatus(HttpStatus.OK).hasContentType(MediaType.APPLICATION_JSON);
        result.bodyJson().extractingPath("$.username").asString().isEqualTo("alice");
        result.bodyJson().extractingPath("$.email").asString().isEqualTo("alice@example.com");
        result.bodyJson().extractingPath("$.name").asString().isEqualTo("Alice");
        result.bodyText().doesNotContain("password");
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void getUser_asRegularUser_passesCallerAndPathUsernameToService() {
        when(userService.getUser(new Caller("alice", false), "ALICE"))
                .thenReturn(new UserResult("alice", "alice@example.com", "Alice"));

        MvcTestResultAssert result = assertThat(getUser("ALICE"));

        result.hasStatus(HttpStatus.OK);
        verify(userService).getUser(new Caller("alice", false), "ALICE");
    }

    @Test
    void getUser_whenUserNotFound_returns404UserNotFound() {
        when(userService.getUser(any(), any())).thenThrow(new UserNotFoundException());

        MvcTestResultAssert result = assertThat(getUser("alice"));

        result.hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#user-not-found");
        result.bodyJson().extractingPath("$.title").asString().isEqualTo("User not found");
        result.bodyJson().extractingPath("$.status").isEqualTo(404);
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("The user does not exist.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
    }

    @Test
    @WithAnonymousUser
    void getUser_withoutCredentials_returns401() {
        MvcTestResultAssert result = assertThat(getUser("alice"));

        result.hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        verifyNoInteractions(userService);
    }

    @Test
    void deleteUser_asAdmin_returns204WithEmptyBody() {
        MvcTestResultAssert result = assertThat(deleteUser("alice"));

        result.hasStatus(HttpStatus.NO_CONTENT);
        result.bodyText().isEmpty();
    }

    @Test
    void deleteUser_passesPathUsernameToService() {
        MvcTestResultAssert result = assertThat(deleteUser("ALICE"));

        result.hasStatus(HttpStatus.NO_CONTENT);
        verify(userService).deleteUser("ALICE");
    }

    @Test
    void deleteUser_whenUserNotFound_returns404UserNotFound() {
        doThrow(new UserNotFoundException()).when(userService).deleteUser(any());

        MvcTestResultAssert result = assertThat(deleteUser("alice"));

        result.hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#user-not-found");
        result.bodyJson().extractingPath("$.title").asString().isEqualTo("User not found");
        result.bodyJson().extractingPath("$.status").isEqualTo(404);
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("The user does not exist.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
    }

    @Test
    void updateUser_returns200WithUserResponseWithoutPassword() {
        when(userService.updateUser(any(), eq("alice"), any()))
                .thenReturn(new UserResult("alice", "alice.new@example.com", "Alice Smith"));

        MvcTestResultAssert result = assertThat(putUser(
                "alice", UpdateUserRequestFixtures.anUpdateUserRequest().toJson()));

        result.hasStatus(HttpStatus.OK).hasContentType(MediaType.APPLICATION_JSON);
        result.bodyJson().extractingPath("$.username").asString().isEqualTo("alice");
        result.bodyJson().extractingPath("$.email").asString().isEqualTo("alice.new@example.com");
        result.bodyJson().extractingPath("$.name").asString().isEqualTo("Alice Smith");
        result.bodyText().doesNotContain("password");
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void updateUser_asRegularUser_passesCallerPathUsernameAndFieldsToService() {
        when(userService.updateUser(any(), eq("ALICE"), any()))
                .thenReturn(new UserResult("alice", "alice.new@example.com", "Alice Smith"));

        MvcTestResultAssert result = assertThat(putUser(
                "ALICE", UpdateUserRequestFixtures.anUpdateUserRequest().toJson()));

        result.hasStatus(HttpStatus.OK);
        verify(userService)
                .updateUser(
                        eq(new Caller("alice", false)),
                        eq("ALICE"),
                        eq(UpdateUserRequestFixtures.anUpdateUserRequest().toCommand()));
    }

    @Test
    void updateUser_withoutPassword_passesNullPasswordToService() {
        when(userService.updateUser(any(), eq("alice"), any()))
                .thenReturn(new UserResult("alice", "alice.new@example.com", "Alice Smith"));
        ArgumentCaptor<UpdateUserCommand> command = ArgumentCaptor.forClass(UpdateUserCommand.class);

        MvcTestResultAssert result = assertThat(putUser(
                "alice", UpdateUserRequestFixtures.anUpdateUserRequest().without("password").toJson()));

        result.hasStatus(HttpStatus.OK);
        verify(userService).updateUser(any(), eq("alice"), command.capture());
        assertThat(command.getValue().password()).isNull();
    }

    @Test
    void updateUser_withNullName_passesNullNameToService() {
        when(userService.updateUser(any(), eq("alice"), any()))
                .thenReturn(new UserResult("alice", "alice.new@example.com", null));
        ArgumentCaptor<UpdateUserCommand> command = ArgumentCaptor.forClass(UpdateUserCommand.class);

        MvcTestResultAssert result = assertThat(putUser(
                "alice", UpdateUserRequestFixtures.anUpdateUserRequest().with("name", null).toJson()));

        result.hasStatus(HttpStatus.OK);
        verify(userService).updateUser(any(), eq("alice"), command.capture());
        assertThat(command.getValue().name()).isNull();
    }

    @ParameterizedTest
    @MethodSource("invalidUpdateRequests")
    void updateUser_withInvalidField_returns400WithOneErrorForThatField(
            String field, UpdateUserRequestFixtures request) {
        MvcTestResultAssert result = assertThat(putUser("alice", request.toJson()));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(400);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
        result.bodyJson().extractingPath("$.errors").asArray().hasSize(1);
        result.bodyJson().extractingPath("$.errors[0].field").asString().isEqualTo(field);
        verifyNoInteractions(userService);
    }

    @Test
    void updateUser_withSeveralInvalidFields_returns400WithOneErrorPerField() {
        MvcTestResultAssert result = assertThat(putUser(
                "alice",
                UpdateUserRequestFixtures.anUpdateUserRequest()
                        .with("email", "not-an-email")
                        .with("name", "a".repeat(121))
                        .with("password", "a".repeat(14))
                        .toJson()));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(400);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
        result.bodyJson().extractingPath("$.errors").asArray().hasSize(3);
        result.bodyJson()
                .extractingPath("$.errors")
                .asArray()
                .extracting(error -> (Object) ((Map<?, ?>) error).get("field"))
                .containsExactlyInAnyOrder("email", "name", "password");
        verifyNoInteractions(userService);
    }

    @Test
    void updateUser_withUsernameInBody_returns400() {
        MvcTestResultAssert result = assertThat(putUser(
                "alice",
                UpdateUserRequestFixtures.anUpdateUserRequest()
                        .with("username", "alice")
                        .toJson()));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(400);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
        verifyNoInteractions(userService);
    }

    @Test
    void updateUser_withUnknownField_returns400() {
        MvcTestResultAssert result = assertThat(putUser(
                "alice",
                UpdateUserRequestFixtures.anUpdateUserRequest()
                        .with("role", "ADMIN")
                        .toJson()));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(400);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
        verifyNoInteractions(userService);
    }

    @Test
    void updateUser_withMalformedJson_returns400() {
        MvcTestResultAssert result = assertThat(putUser("alice", "{\"email\":"));

        result.hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(400);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
        verifyNoInteractions(userService);
    }

    @Test
    @WithAnonymousUser
    void updateUser_withoutCredentials_returns401() {
        MvcTestResultAssert result = assertThat(putUser(
                "alice", UpdateUserRequestFixtures.anUpdateUserRequest().toJson()));

        result.hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(401);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
        verifyNoInteractions(userService);
    }

    @Test
    void updateUser_whenUserNotFound_returns404UserNotFound() {
        when(userService.updateUser(any(), any(), any())).thenThrow(new UserNotFoundException());

        MvcTestResultAssert result = assertThat(putUser(
                "alice", UpdateUserRequestFixtures.anUpdateUserRequest().toJson()));

        result.hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#user-not-found");
        result.bodyJson().extractingPath("$.title").asString().isEqualTo("User not found");
        result.bodyJson().extractingPath("$.status").isEqualTo(404);
        result.bodyJson().extractingPath("$.detail").asString().isEqualTo("The user does not exist.");
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
    }

    @Test
    void updateUser_withRegisteredEmail_returns409EmailAlreadyRegistered() {
        when(userService.updateUser(any(), any(), any())).thenThrow(new EmailAlreadyRegisteredException());

        MvcTestResultAssert result = assertThat(putUser(
                "alice", UpdateUserRequestFixtures.anUpdateUserRequest().toJson()));

        result.hasStatus(HttpStatus.CONFLICT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#email-already-registered");
        result.bodyJson().extractingPath("$.status").isEqualTo(409);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
    }

    @Test
    void updateUser_whenChangedByAnotherRequest_returns409UserConcurrentUpdate() {
        when(userService.updateUser(any(), any(), any())).thenThrow(new UserConcurrentUpdateException());

        MvcTestResultAssert result = assertThat(putUser(
                "alice", UpdateUserRequestFixtures.anUpdateUserRequest().toJson()));

        result.hasStatus(HttpStatus.CONFLICT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo(BASE_URI + "#user-concurrent-update");
        result.bodyJson().extractingPath("$.title").asString().isEqualTo("User concurrent update");
        result.bodyJson()
                .extractingPath("$.detail")
                .asString()
                .isEqualTo("Another request changed the user during this update. Get the user and try again.");
        result.bodyJson().extractingPath("$.status").isEqualTo(409);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
    }

    @Test
    void updateUser_withBodyThatIsNotJson_returns415() {
        MvcTestResultAssert result = assertThat(mvc.put()
                .uri(USERS_PATH + "/alice")
                .contentType(MediaType.TEXT_PLAIN)
                .content("email=alice@example.com"));

        result.hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(415);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
        verifyNoInteractions(userService);
    }

    @Test
    @WithAnonymousUser
    void deleteUser_withoutCredentials_returns401() {
        MvcTestResultAssert result = assertThat(deleteUser("alice"));

        result.hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(username = "bob", roles = "USER")
    void deleteUser_asRegularUser_returns403() {
        MvcTestResultAssert result = assertThat(deleteUser("alice"));

        result.hasStatus(HttpStatus.FORBIDDEN).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        result.bodyJson().extractingPath("$.type").asString().isEqualTo("about:blank");
        result.bodyJson().extractingPath("$.status").isEqualTo(403);
        result.bodyJson().extractingPath("$.instance").asString().isEqualTo(USERS_PATH + "/alice");
        verifyNoInteractions(userService);
    }

    private MockMvcTester.MockMvcRequestBuilder postUser(String json) {
        return mvc.post()
                .uri(USERS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }

    private MockMvcTester.MockMvcRequestBuilder getUser(String username) {
        return mvc.get().uri(USERS_PATH + "/" + username);
    }

    private MockMvcTester.MockMvcRequestBuilder putUser(String username, String json) {
        return mvc.put()
                .uri(USERS_PATH + "/" + username)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }

    private MockMvcTester.MockMvcRequestBuilder deleteUser(String username) {
        return mvc.delete().uri(USERS_PATH + "/" + username);
    }

    static Stream<Arguments> invalidUpdateRequests() {
        return Stream.of(
                Arguments.of(
                        "email",
                        UpdateUserRequestFixtures.anUpdateUserRequest().without("email")),
                Arguments.of(
                        "email",
                        UpdateUserRequestFixtures.anUpdateUserRequest().with("email", "not-an-email")),
                Arguments.of(
                        "email",
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .with(
                                        "email",
                                        "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63)
                                                + ".dddd.com")),
                Arguments.of(
                        "name",
                        UpdateUserRequestFixtures.anUpdateUserRequest().with("name", "a".repeat(121))),
                Arguments.of(
                        "password",
                        UpdateUserRequestFixtures.anUpdateUserRequest().with("password", null)),
                Arguments.of(
                        "password",
                        UpdateUserRequestFixtures.anUpdateUserRequest().with("password", "")),
                Arguments.of(
                        "password",
                        UpdateUserRequestFixtures.anUpdateUserRequest().with("password", "a".repeat(14))),
                Arguments.of(
                        "password",
                        UpdateUserRequestFixtures.anUpdateUserRequest().with("password", "a".repeat(65))),
                Arguments.of(
                        "password",
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .with("password", "é".repeat(37))));
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(
                Arguments.of("username", null),
                Arguments.of("username", "ab"),
                Arguments.of("username", "a".repeat(51)),
                Arguments.of("username", "ali$ce"),
                Arguments.of("username", "-alice"),
                Arguments.of("email", null),
                Arguments.of("email", "not-an-email"),
                Arguments.of("email", "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + ".dddd.com"),
                Arguments.of("password", null),
                Arguments.of("password", "a".repeat(14)),
                Arguments.of("password", "a".repeat(65)),
                Arguments.of("password", "é".repeat(37)),
                Arguments.of("name", "a".repeat(121)));
    }
}
