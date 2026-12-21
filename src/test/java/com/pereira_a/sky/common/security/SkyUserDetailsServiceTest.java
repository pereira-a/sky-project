package com.pereira_a.sky.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@ExtendWith(MockitoExtension.class)
class SkyUserDetailsServiceTest {

    private static final String ADMIN_USERNAME = "test-admin";
    private static final String ADMIN_PASSWORD_HASH = "{bcrypt}admin-hash";

    @Mock
    private CredentialsLookup credentialsLookup;

    private SkyUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        AdminProperties adminProperties = new AdminProperties(ADMIN_USERNAME, ADMIN_PASSWORD_HASH);
        userDetailsService = new SkyUserDetailsService(adminProperties, credentialsLookup);
    }

    @Test
    void loadUserByUsername_withAdminUsername_returnsAdminWithRoleAdmin() {
        UserDetails userDetails = userDetailsService.loadUserByUsername(ADMIN_USERNAME);

        assertThat(userDetails.getUsername()).isEqualTo(ADMIN_USERNAME);
        assertThat(userDetails.getPassword()).isEqualTo(ADMIN_PASSWORD_HASH);
        assertThat(userDetails.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void loadUserByUsername_withAdminUsernameInOtherCase_returnsAdmin() {
        UserDetails userDetails = userDetailsService.loadUserByUsername("TEST-ADMIN");

        assertThat(userDetails.getUsername()).isEqualTo(ADMIN_USERNAME);
        assertThat(userDetails.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void loadUserByUsername_withStoredUsername_returnsUserWithRoleUser() {
        when(credentialsLookup.findByUsername("alice"))
                .thenReturn(Optional.of(new CredentialsLookup.Credentials("alice", "{bcrypt}stored-hash")));

        UserDetails userDetails = userDetailsService.loadUserByUsername("alice");

        assertThat(userDetails.getUsername()).isEqualTo("alice");
        assertThat(userDetails.getPassword()).isEqualTo("{bcrypt}stored-hash");
        assertThat(userDetails.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_USER");
    }

    @Test
    void loadUserByUsername_withUnknownUsername_throwsUsernameNotFoundException() {
        when(credentialsLookup.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("nobody"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
