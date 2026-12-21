package com.pereira_a.sky.common.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/**
 * Resolves the configured admin with {@code ROLE_ADMIN} and stored users with {@code ROLE_USER}.
 */
@RequiredArgsConstructor
public class SkyUserDetailsService implements UserDetailsService {

    private final AdminProperties adminProperties;
    private final CredentialsLookup credentialsLookup;

    /**
     * Returns the admin user for the configured admin username in any letter case, or the stored
     * user.
     *
     * @throws UsernameNotFoundException when no admin or stored user matches the username
     */
    @Override
    public UserDetails loadUserByUsername(String username) {
        if (adminProperties.username().equalsIgnoreCase(username)) {
            return User.withUsername(adminProperties.username())
                    .password(adminProperties.passwordHash())
                    .roles("ADMIN")
                    .build();
        }
        return credentialsLookup
                .findByUsername(username)
                .map(credentials -> User.withUsername(credentials.username())
                        .password(credentials.passwordHash())
                        .roles("USER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Bad credentials"));
    }
}
