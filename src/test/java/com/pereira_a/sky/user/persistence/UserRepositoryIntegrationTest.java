package com.pereira_a.sky.user.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pereira_a.sky.TestcontainersConfiguration;
import com.pereira_a.sky.fixtures.UserFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class UserRepositoryIntegrationTest {

    private final UserRepository userRepository;
    private final TestEntityManager entityManager;

    UserRepositoryIntegrationTest(
            @Autowired UserRepository userRepository, @Autowired TestEntityManager entityManager) {
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    @Test
    void findByUsername_withDifferentCase_returnsUser() {
        UserEntity saved =
                userRepository.saveAndFlush(UserFixtures.aUser().withUsername("alice").build());
        entityManager.clear();

        UserEntity found = userRepository.findByUsername("ALICE").orElseThrow();

        assertThat(found.getId()).isEqualTo(saved.getId());
    }

    @Test
    void findByEmail_withDifferentCase_returnsUser() {
        UserEntity saved = userRepository.saveAndFlush(
                UserFixtures.aUser().withEmail("alice@example.com").build());
        entityManager.clear();

        UserEntity found = userRepository.findByEmail("Alice@Example.COM").orElseThrow();

        assertThat(found.getId()).isEqualTo(saved.getId());
    }

    @Test
    void saveAndFlush_withEmailDifferingOnlyInCase_isRejectedByUniqueEmailIndex() {
        userRepository.saveAndFlush(UserFixtures.aUser().build());

        assertThatThrownBy(() -> userRepository.saveAndFlush(
                        UserFixtures.aUser()
                                .withEmail("ALICE@example.com")
                                .withUsername("bob")
                                .build()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_tb_user_email");
    }

    @Test
    void saveAndFlush_withUsernameDifferingOnlyInCase_isRejectedByUniqueUsernameIndex() {
        userRepository.saveAndFlush(UserFixtures.aUser().build());

        assertThatThrownBy(() -> userRepository.saveAndFlush(
                        UserFixtures.aUser()
                                .withEmail("bob@example.com")
                                .withUsername("ALICE")
                                .build()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_tb_user_username");
    }

    @Test
    void saveAndFlush_newUser_startsVersionAtZero() {
        UserEntity saved = userRepository.saveAndFlush(UserFixtures.aUser().build());

        assertThat(saved.getVersion()).isEqualTo(0L);
    }

    @Test
    void saveAndFlush_afterChange_incrementsVersion() {
        UserEntity saved = userRepository.saveAndFlush(UserFixtures.aUser().build());
        saved.setName("Changed");

        UserEntity updated = userRepository.saveAndFlush(saved);

        assertThat(updated.getVersion()).isEqualTo(1L);
    }

    @Test
    void saveAndFlush_withStaleVersion_throwsOptimisticLockingFailure() {
        UserEntity saved = userRepository.saveAndFlush(UserFixtures.aUser().build());
        Long id = saved.getId();

        entityManager.clear();

        UserEntity stale = userRepository.findById(id).orElseThrow();
        entityManager.detach(stale);

        UserEntity current = userRepository.findById(id).orElseThrow();
        current.setName("Current");
        userRepository.saveAndFlush(current);

        stale.setName("Stale");

        assertThatThrownBy(() -> userRepository.saveAndFlush(stale))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }
}
