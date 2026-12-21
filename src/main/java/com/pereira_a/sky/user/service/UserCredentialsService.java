package com.pereira_a.sky.user.service;

import com.pereira_a.sky.common.security.CredentialsLookup;
import com.pereira_a.sky.user.persistence.UserRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Looks up stored user credentials in {@code tb_user}.
 */
@Service
@RequiredArgsConstructor
public class UserCredentialsService implements CredentialsLookup {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Credentials> findByUsername(String username) {
        return userRepository
                .findByUsername(username)
                .map(user -> new Credentials(user.getUsername(), user.getPasswordHash()));
    }
}
