package com.pereira_a.sky.externalproject.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.ExternalProjectFixtures;
import com.pereira_a.sky.fixtures.UserFixtures;
import com.pereira_a.sky.user.persistence.UserEntity;
import com.pereira_a.sky.user.persistence.UserRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class ExternalProjectRepositoryIntegrationTest {

    private final ExternalProjectRepository externalProjectRepository;
    private final UserRepository userRepository;
    private final TestEntityManager entityManager;

    ExternalProjectRepositoryIntegrationTest(
            @Autowired ExternalProjectRepository externalProjectRepository,
            @Autowired UserRepository userRepository,
            @Autowired TestEntityManager entityManager) {
        this.externalProjectRepository = externalProjectRepository;
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    @Test
    void saveAndFlush_withSameExternalIdForSameUser_isRejectedByUniqueConstraint() {
        UserEntity user = userRepository.saveAndFlush(UserFixtures.aUser().build());
        externalProjectRepository.saveAndFlush(ExternalProjectFixtures.anExternalProject()
                .withUserId(user.getId())
                .withExternalId("project-1")
                .build());

        assertThatThrownBy(() -> externalProjectRepository.saveAndFlush(
                        ExternalProjectFixtures.anExternalProject()
                                .withUserId(user.getId())
                                .withExternalId("project-1")
                                .build()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_tb_user_external_project_user_id_external_id");
    }

    @Test
    void saveAndFlush_withSameExternalIdForTwoUsers_savesBoth() {
        UserEntity userA = userRepository.saveAndFlush(UserFixtures.aUser().build());
        UserEntity userB = userRepository.saveAndFlush(UserFixtures.aUser()
                .withEmail("bob@example.com")
                .withUsername("bob")
                .build());

        ExternalProjectEntity projectA = externalProjectRepository.saveAndFlush(
                ExternalProjectFixtures.anExternalProject()
                        .withUserId(userA.getId())
                        .withExternalId("project-1")
                        .build());
        ExternalProjectEntity projectB = externalProjectRepository.saveAndFlush(
                ExternalProjectFixtures.anExternalProject()
                        .withUserId(userB.getId())
                        .withExternalId("project-1")
                        .build());

        assertThat(projectA.getId()).isNotNull();
        assertThat(projectB.getId()).isNotNull();
    }

    @Test
    void saveAndFlush_forMissingUser_isRejectedByForeignKey() {
        assertThatThrownBy(() -> externalProjectRepository.saveAndFlush(
                        ExternalProjectFixtures.anExternalProject()
                                .withUserId(Long.MAX_VALUE)
                                .build()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_tb_user_external_project_tb_user");
    }

    @Test
    void findByUserIdOrderByExternalIdAsc_returnsOnlyUserProjectsInExternalIdOrder() {
        UserEntity userA = userRepository.saveAndFlush(UserFixtures.aUser().build());
        UserEntity userB = userRepository.saveAndFlush(UserFixtures.aUser()
                .withEmail("bob@example.com")
                .withUsername("bob")
                .build());

        externalProjectRepository.saveAndFlush(ExternalProjectFixtures.anExternalProject()
                .withUserId(userA.getId())
                .withExternalId("b-project")
                .build());
        externalProjectRepository.saveAndFlush(ExternalProjectFixtures.anExternalProject()
                .withUserId(userA.getId())
                .withExternalId("c-project")
                .build());
        externalProjectRepository.saveAndFlush(ExternalProjectFixtures.anExternalProject()
                .withUserId(userA.getId())
                .withExternalId("a-project")
                .build());
        externalProjectRepository.saveAndFlush(ExternalProjectFixtures.anExternalProject()
                .withUserId(userB.getId())
                .withExternalId("a-other")
                .build());

        entityManager.clear();

        List<String> externalIds = externalProjectRepository
                .findByUserIdOrderByExternalIdAsc(userA.getId())
                .stream()
                .map(ExternalProjectEntity::getExternalId)
                .toList();

        assertThat(externalIds).containsExactly("a-project", "b-project", "c-project");
    }

    @Test
    void deleteUser_deletesUserExternalProjects() {
        UserEntity user = userRepository.saveAndFlush(UserFixtures.aUser().build());
        ExternalProjectEntity project1 = externalProjectRepository.saveAndFlush(
                ExternalProjectFixtures.anExternalProject()
                        .withUserId(user.getId())
                        .withExternalId("project-1")
                        .build());
        ExternalProjectEntity project2 = externalProjectRepository.saveAndFlush(
                ExternalProjectFixtures.anExternalProject()
                        .withUserId(user.getId())
                        .withExternalId("project-2")
                        .build());

        userRepository.delete(user);
        userRepository.flush();
        entityManager.clear();

        assertThat(externalProjectRepository.findById(project1.getId())).isEmpty();
        assertThat(externalProjectRepository.findById(project2.getId())).isEmpty();
    }
}
