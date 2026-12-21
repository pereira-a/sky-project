package com.pereira_a.sky.common.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@RequiredArgsConstructor
public class SkyUserDetailsService implements UserDetailsService {

    private final AdminProperties adminProperties;
    private final CredentialsLookup credentialsLookup;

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
