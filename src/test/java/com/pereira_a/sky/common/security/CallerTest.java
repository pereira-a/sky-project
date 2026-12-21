package com.pereira_a.sky.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CallerTest {

    @Test
    void canAccess_asAdmin_returnsTrueForAnotherUser() {
        Caller caller = new Caller("admin", true);

        assertThat(caller.canAccess("alice")).isTrue();
    }

    @Test
    void canAccess_withSameUsernameInOtherCase_returnsTrue() {
        Caller caller = new Caller("alice", false);

        assertThat(caller.canAccess("ALICE")).isTrue();
    }

    @Test
    void canAccess_withAnotherUsername_returnsFalse() {
        Caller caller = new Caller("alice", false);

        assertThat(caller.canAccess("bob")).isFalse();
    }
}
