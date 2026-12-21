package com.pereira_a.sky.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.pereira_a.sky.common.security.CredentialsLookup;
import com.pereira_a.sky.fixtures.UserFixtures;
import com.pereira_a.sky.user.persistence.UserEntity;
import com.pereira_a.sky.user.persistence.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserCredentialsServiceTest {

    @Mock
    private UserRepository userRepository;

    private UserCredentialsService userCredentialsService;

    @BeforeEach
    void setUp() {
        userCredentialsService = new UserCredentialsService(userRepository);
    }

    @Test
    void findByUsername_withStoredUser_returnsStoredHash() {
        UserEntity user = UserFixtures.aUser()
                .withUsername("alice")
                .withPasswordHash("{bcrypt}stored-hash")
                .build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        Optional<CredentialsLookup.Credentials> credentials = userCredentialsService.findByUsername("alice");

        assertThat(credentials).contains(new CredentialsLookup.Credentials("alice", "{bcrypt}stored-hash"));
    }

    @Test
    void findByUsername_withUnknownUsername_returnsEmpty() {
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        Optional<CredentialsLookup.Credentials> credentials = userCredentialsService.findByUsername("nobody");

        assertThat(credentials).isEmpty();
    }
}
