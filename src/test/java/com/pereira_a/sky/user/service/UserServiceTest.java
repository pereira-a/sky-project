package com.pereira_a.sky.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.pereira_a.sky.common.security.AdminProperties;
import com.pereira_a.sky.common.security.Caller;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.CreateUserRequestFixtures;
import com.pereira_a.sky.fixtures.UpdateUserRequestFixtures;
import com.pereira_a.sky.fixtures.UserFixtures;
import com.pereira_a.sky.user.persistence.UserEntity;
import com.pereira_a.sky.user.persistence.UserRepository;
import java.sql.SQLException;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String BCRYPT_HASH = "{bcrypt}encoded";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(
                userRepository,
                passwordEncoder,
                new AdminProperties(AdminFixtures.USERNAME, AdminFixtures.PASSWORD_HASH));
    }

    @Test
    void createUser_hashesPasswordBeforeSaving() {
        when(passwordEncoder.encode("correct-horse-battery")).thenReturn(BCRYPT_HASH);
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);

        userService.createUser(CreateUserRequestFixtures.aCreateUserRequest().toCommand());

        verify(userRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isEqualTo(BCRYPT_HASH);
    }

    @Test
    void createUser_returnsResultWithoutPasswordHash() {
        when(passwordEncoder.encode("correct-horse-battery")).thenReturn(BCRYPT_HASH);
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResult result = userService.createUser(
                CreateUserRequestFixtures.aCreateUserRequest().toCommand());

        assertThat(result).isEqualTo(new UserResult("alice", "alice@example.com", "Alice"));
        assertThat(result.toString()).doesNotContain(BCRYPT_HASH);
    }

    @ParameterizedTest
    @ValueSource(strings = {"test-admin", "TEST-ADMIN", "Test-Admin"})
    void createUser_withAdminUsernameInAnyCase_throwsUsernameAlreadyTakenAndSavesNothing(String username) {
        CreateUserCommand command = CreateUserRequestFixtures.aCreateUserRequest()
                .with("username", username)
                .toCommand();

        assertThatThrownBy(() -> userService.createUser(command)).isInstanceOf(UsernameAlreadyTakenException.class);
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void createUser_withUsernameIndexViolation_throwsUsernameAlreadyTakenException() {
        DataIntegrityViolationException violation = violation("uk_tb_user_username");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenThrow(violation);

        assertThatThrownBy(() -> userService.createUser(
                        CreateUserRequestFixtures.aCreateUserRequest().toCommand()))
                .isInstanceOfSatisfying(
                        UsernameAlreadyTakenException.class,
                        exception -> assertThat(exception.getCause()).isSameAs(violation));
    }

    @Test
    void createUser_withEmailIndexViolation_throwsEmailAlreadyRegisteredException() {
        DataIntegrityViolationException violation = violation("uk_tb_user_email");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenThrow(violation);

        assertThatThrownBy(() -> userService.createUser(
                        CreateUserRequestFixtures.aCreateUserRequest().toCommand()))
                .isInstanceOfSatisfying(
                        EmailAlreadyRegisteredException.class,
                        exception -> assertThat(exception.getCause()).isSameAs(violation));
    }

    @Test
    void createUser_withOtherConstraintViolation_rethrowsSameException() {
        DataIntegrityViolationException violation = violation("other_constraint");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenThrow(violation);

        assertThatThrownBy(() -> userService.createUser(
                        CreateUserRequestFixtures.aCreateUserRequest().toCommand()))
                .isSameAs(violation);
    }

    @Test
    void createUser_withViolationWithoutConstraintName_rethrowsSameException() {
        DataIntegrityViolationException violation = new DataIntegrityViolationException("other");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenThrow(violation);

        assertThatThrownBy(() -> userService.createUser(
                        CreateUserRequestFixtures.aCreateUserRequest().toCommand()))
                .isSameAs(violation);
    }

    @ParameterizedTest
    @ValueSource(strings = {"alice", "ALICE", "Alice"})
    void getUser_asOwner_withUsernameInAnyCase_returnsUser(String username) {
        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(UserFixtures.aUser().build()));

        UserResult result = userService.getUser(new Caller("alice", false), username);

        assertThat(result).isEqualTo(new UserResult("alice", "alice@example.com", "Alice"));
    }

    @Test
    void getUser_asAdmin_returnsAnyUser() {
        when(userRepository.findByUsername("alice"))
                .thenReturn(Optional.of(UserFixtures.aUser().build()));

        UserResult result = userService.getUser(new Caller(AdminFixtures.USERNAME, true), "alice");

        assertThat(result).isEqualTo(new UserResult("alice", "alice@example.com", "Alice"));
    }

    @Test
    void getUser_asOtherUser_throwsUserNotFoundAndDoesNotReadRepository() {
        Caller caller = new Caller("bob", false);

        assertThatThrownBy(() -> userService.getUser(caller, "alice")).isExactlyInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(userRepository);
    }

    @Test
    void getUser_withUnknownUsername_throwsUserNotFoundException() {
        Caller caller = new Caller(AdminFixtures.USERNAME, true);
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUser(caller, "nobody"))
                .isExactlyInstanceOf(UserNotFoundException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"alice", "ALICE", "Alice"})
    void updateUser_asOwner_withUsernameInAnyCase_savesNewEmailAndName(String username) {
        UserEntity user = UserFixtures.aUser().build();
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResult result = userService.updateUser(
                new Caller("alice", false),
                username,
                UpdateUserRequestFixtures.anUpdateUserRequest()
                        .without("password")
                        .toCommand());

        assertThat(user.getEmail()).isEqualTo("alice.new@example.com");
        assertThat(user.getName()).isEqualTo("Alice Smith");
        assertThat(result).isEqualTo(new UserResult("alice", "alice.new@example.com", "Alice Smith"));
    }

    @Test
    void updateUser_asAdmin_updatesAnyUser() {
        UserEntity user = UserFixtures.aUser().build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResult result = userService.updateUser(
                new Caller(AdminFixtures.USERNAME, true),
                "alice",
                UpdateUserRequestFixtures.anUpdateUserRequest()
                        .without("password")
                        .toCommand());

        assertThat(result).isEqualTo(new UserResult("alice", "alice.new@example.com", "Alice Smith"));
    }

    @Test
    void updateUser_asOtherUser_throwsUserNotFoundAndSavesNothing() {
        UpdateUserCommand command = UpdateUserRequestFixtures.anUpdateUserRequest()
                .without("password")
                .toCommand();

        assertThatThrownBy(() -> userService.updateUser(new Caller("bob", false), "alice", command))
                .isExactlyInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void updateUser_withUnknownUsername_throwsUserNotFoundAndSavesNothing() {
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());
        UpdateUserCommand command = UpdateUserRequestFixtures.anUpdateUserRequest()
                .without("password")
                .toCommand();

        assertThatThrownBy(() -> userService.updateUser(new Caller(AdminFixtures.USERNAME, true), "nobody", command))
                .isExactlyInstanceOf(UserNotFoundException.class);
        verify(userRepository, never()).saveAndFlush(any(UserEntity.class));
    }

    @Test
    void updateUser_withPassword_savesHashedPassword() {
        UserEntity user = UserFixtures.aUser().build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-correct-horse-battery")).thenReturn(BCRYPT_HASH);
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.updateUser(
                new Caller("alice", false),
                "alice",
                UpdateUserRequestFixtures.anUpdateUserRequest().toCommand());

        assertThat(user.getPasswordHash()).isEqualTo(BCRYPT_HASH);
    }

    @Test
    void updateUser_withoutPassword_keepsStoredHash() {
        UserEntity user = UserFixtures.aUser().build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.updateUser(
                new Caller("alice", false),
                "alice",
                UpdateUserRequestFixtures.anUpdateUserRequest()
                        .without("password")
                        .toCommand());

        assertThat(user.getPasswordHash()).isEqualTo("{bcrypt}fixture-password-hash");
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void updateUser_withoutName_clearsName() {
        UserEntity user = UserFixtures.aUser().build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResult result = userService.updateUser(
                new Caller("alice", false),
                "alice",
                UpdateUserRequestFixtures.anUpdateUserRequest()
                        .without("password")
                        .without("name")
                        .toCommand());

        assertThat(user.getName()).isNull();
        assertThat(result.name()).isNull();
    }

    @Test
    void updateUser_withEmailIndexViolation_throwsEmailAlreadyRegisteredException() {
        when(userRepository.findByUsername("alice"))
                .thenReturn(Optional.of(UserFixtures.aUser().build()));
        DataIntegrityViolationException violation = violation("uk_tb_user_email");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenThrow(violation);

        assertThatThrownBy(() -> userService.updateUser(
                        new Caller("alice", false),
                        "alice",
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .without("password")
                                .toCommand()))
                .isInstanceOfSatisfying(
                        EmailAlreadyRegisteredException.class,
                        exception -> assertThat(exception.getCause()).isSameAs(violation));
    }

    @Test
    void updateUser_withOptimisticLockingFailure_throwsUserConcurrentUpdateException() {
        when(userRepository.findByUsername("alice"))
                .thenReturn(Optional.of(UserFixtures.aUser().build()));
        OptimisticLockingFailureException failure = new OptimisticLockingFailureException("stale");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenThrow(failure);

        assertThatThrownBy(() -> userService.updateUser(
                        new Caller("alice", false),
                        "alice",
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .without("password")
                                .toCommand()))
                .isInstanceOfSatisfying(
                        UserConcurrentUpdateException.class,
                        exception -> assertThat(exception.getCause()).isSameAs(failure));
    }

    @Test
    void updateUser_withOtherConstraintViolation_rethrowsSameException() {
        when(userRepository.findByUsername("alice"))
                .thenReturn(Optional.of(UserFixtures.aUser().build()));
        DataIntegrityViolationException violation = violation("other_constraint");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenThrow(violation);

        assertThatThrownBy(() -> userService.updateUser(
                        new Caller("alice", false),
                        "alice",
                        UpdateUserRequestFixtures.anUpdateUserRequest()
                                .without("password")
                                .toCommand()))
                .isSameAs(violation);
    }

    @ParameterizedTest
    @ValueSource(strings = {"alice", "ALICE", "Alice"})
    void deleteUser_withUsernameInAnyCase_deletesUser(String username) {
        UserEntity user = UserFixtures.aUser().build();
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));

        userService.deleteUser(username);

        verify(userRepository).delete(user);
    }

    @Test
    void deleteUser_withUnknownUsername_throwsUserNotFoundAndDeletesNothing() {
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.deleteUser("nobody")).isExactlyInstanceOf(UserNotFoundException.class);
        verify(userRepository, never()).delete(any(UserEntity.class));
    }

    @Test
    void getUser_returnsResultWithoutPasswordHash() {
        when(userRepository.findByUsername("alice"))
                .thenReturn(Optional.of(UserFixtures.aUser().build()));

        UserResult result = userService.getUser(new Caller("alice", false), "alice");

        assertThat(result.toString()).doesNotContain("{bcrypt}fixture-password-hash");
    }

    @ParameterizedTest
    @ValueSource(strings = {"alice", "ALICE", "Alice"})
    void getUserId_withUsernameInAnyCase_returnsId(String username) {
        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(UserFixtures.aUser().withId(7L).build()));

        long id = userService.getUserId(username);

        assertThat(id).isEqualTo(7L);
    }

    @Test
    void getUserId_withUnknownUsername_throwsUserNotFoundException() {
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserId("nobody")).isExactlyInstanceOf(UserNotFoundException.class);
    }

    private static DataIntegrityViolationException violation(String constraintName) {
        return new DataIntegrityViolationException(
                "duplicate", new ConstraintViolationException("duplicate", new SQLException(), constraintName));
    }
}
