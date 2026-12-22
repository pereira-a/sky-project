package com.pereira_a.sky.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.fixtures.AdminFixtures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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

    @ParameterizedTest
    @ValueSource(strings = {"alice", "ALICE", "Alice"})
    void isSelf_withSameUsernameInAnyCase_returnsTrue(String username) {
        Caller caller = new Caller("alice", false);

        assertThat(caller.isSelf(username)).isTrue();
    }

    @Test
    void isSelf_withAnotherUsername_returnsFalse() {
        Caller caller = new Caller("alice", false);

        assertThat(caller.isSelf("bob")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {AdminFixtures.USERNAME, "alice"})
    void isSelf_asAdmin_returnsFalse(String username) {
        Caller caller = new Caller(AdminFixtures.USERNAME, true);

        assertThat(caller.isSelf(username)).isFalse();
    }
}
