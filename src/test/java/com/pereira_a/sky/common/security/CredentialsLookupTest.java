package com.pereira_a.sky.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CredentialsLookupTest {

    @Test
    void credentialsToString_doesNotContainPasswordHash() {
        CredentialsLookup.Credentials credentials = new CredentialsLookup.Credentials("alice", "{bcrypt}secret-hash");

        assertThat(credentials.toString()).doesNotContain("{bcrypt}secret-hash");
    }
}
