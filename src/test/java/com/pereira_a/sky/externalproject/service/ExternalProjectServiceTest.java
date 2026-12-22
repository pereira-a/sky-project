package com.pereira_a.sky.externalproject.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.pereira_a.sky.common.security.Caller;
import com.pereira_a.sky.externalproject.persistence.ExternalProjectEntity;
import com.pereira_a.sky.externalproject.persistence.ExternalProjectRepository;
import com.pereira_a.sky.fixtures.AddExternalProjectRequestFixtures;
import com.pereira_a.sky.fixtures.AdminFixtures;
import com.pereira_a.sky.fixtures.ExternalProjectFixtures;
import com.pereira_a.sky.user.service.UserNotFoundException;
import com.pereira_a.sky.user.service.UserService;
import java.sql.SQLException;
import java.util.List;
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

@ExtendWith(MockitoExtension.class)
class ExternalProjectServiceTest {

    private static final String USER_EXTERNAL_ID_CONSTRAINT = "uk_tb_user_external_project_user_id_external_id";
    private static final String USER_FOREIGN_KEY = "fk_tb_user_external_project_tb_user";

    @Mock
    private ExternalProjectRepository externalProjectRepository;

    @Mock
    private UserService userService;

    private ExternalProjectService externalProjectService;

    @BeforeEach
    void setUp() {
        externalProjectService = new ExternalProjectService(externalProjectRepository, userService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"alice", "ALICE", "Alice"})
    void addExternalProject_asOwner_withUsernameInAnyCase_savesAndReturnsProject(String username) {
        when(userService.getUserId(username)).thenReturn(7L);
        when(externalProjectRepository.saveAndFlush(any(ExternalProjectEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<ExternalProjectEntity> saved = ArgumentCaptor.forClass(ExternalProjectEntity.class);

        ExternalProjectResult result = externalProjectService.addExternalProject(
                new Caller("alice", false),
                username,
                AddExternalProjectRequestFixtures.anAddExternalProjectRequest().toCommand());

        verify(externalProjectRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(7L);
        assertThat(saved.getValue().getExternalId()).isEqualTo("sky-project");
        assertThat(saved.getValue().getName()).isEqualTo("Sky project");
        assertThat(result).isEqualTo(new ExternalProjectResult("sky-project", "Sky project"));
    }

    @Test
    void addExternalProject_asOtherUser_throwsUserNotFoundAndSavesNothing() {
        Caller caller = new Caller("bob", false);

        assertThatThrownBy(() -> externalProjectService.addExternalProject(
                        caller,
                        "alice",
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .toCommand()))
                .isExactlyInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(userService, externalProjectRepository);
    }

    @Test
    void addExternalProject_withUnknownUsername_throwsUserNotFoundAndSavesNothing() {
        Caller caller = new Caller("nobody", false);
        when(userService.getUserId("nobody")).thenThrow(new UserNotFoundException());

        assertThatThrownBy(() -> externalProjectService.addExternalProject(
                        caller,
                        "nobody",
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .toCommand()))
                .isExactlyInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(externalProjectRepository);
    }

    @ParameterizedTest
    @ValueSource(strings = {AdminFixtures.USERNAME, "alice"})
    void addExternalProject_asAdmin_throwsUserNotFoundAndSavesNothing(String username) {
        Caller caller = new Caller(AdminFixtures.USERNAME, true);

        assertThatThrownBy(() -> externalProjectService.addExternalProject(
                        caller,
                        username,
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .toCommand()))
                .isExactlyInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(userService, externalProjectRepository);
    }

    @Test
    void addExternalProject_withUniqueConstraintViolation_throwsExternalProjectAlreadyExists() {
        DataIntegrityViolationException violation = violation(USER_EXTERNAL_ID_CONSTRAINT);
        when(userService.getUserId("alice")).thenReturn(7L);
        when(externalProjectRepository.saveAndFlush(any(ExternalProjectEntity.class)))
                .thenThrow(violation);

        assertThatThrownBy(() -> externalProjectService.addExternalProject(
                        new Caller("alice", false),
                        "alice",
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .toCommand()))
                .isInstanceOfSatisfying(
                        ExternalProjectAlreadyExistsException.class,
                        exception -> assertThat(exception.getCause()).isSameAs(violation));
    }

    @Test
    void addExternalProject_withForeignKeyViolation_throwsUserNotFound() {
        DataIntegrityViolationException violation = violation(USER_FOREIGN_KEY);
        when(userService.getUserId("alice")).thenReturn(7L);
        when(externalProjectRepository.saveAndFlush(any(ExternalProjectEntity.class)))
                .thenThrow(violation);

        assertThatThrownBy(() -> externalProjectService.addExternalProject(
                        new Caller("alice", false),
                        "alice",
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .toCommand()))
                .isInstanceOfSatisfying(
                        UserNotFoundException.class,
                        exception -> assertThat(exception.getCause()).isSameAs(violation));
    }

    @Test
    void addExternalProject_withOtherConstraintViolation_rethrowsSameException() {
        DataIntegrityViolationException violation = violation("other_constraint");
        when(userService.getUserId("alice")).thenReturn(7L);
        when(externalProjectRepository.saveAndFlush(any(ExternalProjectEntity.class)))
                .thenThrow(violation);

        assertThatThrownBy(() -> externalProjectService.addExternalProject(
                        new Caller("alice", false),
                        "alice",
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .toCommand()))
                .isSameAs(violation);
    }

    @Test
    void addExternalProject_withViolationWithoutConstraintName_rethrowsSameException() {
        DataIntegrityViolationException violation = new DataIntegrityViolationException("other");
        when(userService.getUserId("alice")).thenReturn(7L);
        when(externalProjectRepository.saveAndFlush(any(ExternalProjectEntity.class)))
                .thenThrow(violation);

        assertThatThrownBy(() -> externalProjectService.addExternalProject(
                        new Caller("alice", false),
                        "alice",
                        AddExternalProjectRequestFixtures.anAddExternalProjectRequest()
                                .toCommand()))
                .isSameAs(violation);
    }

    @ParameterizedTest
    @ValueSource(strings = {"alice", "ALICE", "Alice"})
    void listExternalProjects_asOwner_withUsernameInAnyCase_returnsProjectsInRepositoryOrder(String username) {
        when(userService.getUserId(username)).thenReturn(7L);
        when(externalProjectRepository.findByUserIdOrderByExternalIdAsc(7L))
                .thenReturn(List.of(
                        ExternalProjectFixtures.anExternalProject()
                                .withUserId(7L)
                                .withExternalId("a-project")
                                .withName("A project")
                                .build(),
                        ExternalProjectFixtures.anExternalProject()
                                .withUserId(7L)
                                .withExternalId("b-project")
                                .withName("B project")
                                .build()));

        List<ExternalProjectResult> result =
                externalProjectService.listExternalProjects(new Caller("alice", false), username);

        assertThat(result)
                .containsExactly(
                        new ExternalProjectResult("a-project", "A project"),
                        new ExternalProjectResult("b-project", "B project"));
    }

    @Test
    void listExternalProjects_asAdmin_returnsProjectsOfAnyUser() {
        when(userService.getUserId("alice")).thenReturn(7L);
        when(externalProjectRepository.findByUserIdOrderByExternalIdAsc(7L))
                .thenReturn(List.of(ExternalProjectFixtures.anExternalProject()
                        .withUserId(7L)
                        .withExternalId("a-project")
                        .withName("A project")
                        .build()));

        List<ExternalProjectResult> result = externalProjectService.listExternalProjects(
                new Caller(AdminFixtures.USERNAME, true), "alice");

        assertThat(result).containsExactly(new ExternalProjectResult("a-project", "A project"));
    }

    @Test
    void listExternalProjects_asOtherUser_throwsUserNotFoundAndReadsNothing() {
        Caller caller = new Caller("bob", false);

        assertThatThrownBy(() -> externalProjectService.listExternalProjects(caller, "alice"))
                .isExactlyInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(userService, externalProjectRepository);
    }

    @Test
    void listExternalProjects_withUnknownUsername_throwsUserNotFoundAndReadsNoProjects() {
        Caller caller = new Caller("nobody", false);
        when(userService.getUserId("nobody")).thenThrow(new UserNotFoundException());

        assertThatThrownBy(() -> externalProjectService.listExternalProjects(caller, "nobody"))
                .isExactlyInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(externalProjectRepository);
    }

    @Test
    void listExternalProjects_withoutProjects_returnsEmptyList() {
        when(userService.getUserId("alice")).thenReturn(7L);
        when(externalProjectRepository.findByUserIdOrderByExternalIdAsc(7L)).thenReturn(List.of());

        List<ExternalProjectResult> result =
                externalProjectService.listExternalProjects(new Caller("alice", false), "alice");

        assertThat(result).isEmpty();
    }

    private static DataIntegrityViolationException violation(String constraintName) {
        return new DataIntegrityViolationException(
                "duplicate", new ConstraintViolationException("duplicate", new SQLException(), constraintName));
    }
}
