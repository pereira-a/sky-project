package com.pereira_a.sky.user.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.fixtures.UserFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class UserEntityTest {

    @Test
    void equals_withSameId_isTrue() {
        UserEntity user1 = UserFixtures.aUser().withId(1L).build();
        UserEntity user2 = UserFixtures.aUser().withId(1L).build();

        assertThat(user1).isEqualTo(user2);
    }

    @Test
    void equals_withDifferentIds_isFalse() {
        UserEntity user1 = UserFixtures.aUser().withId(1L).build();
        UserEntity user2 = UserFixtures.aUser().withId(2L).build();

        assertThat(user1).isNotEqualTo(user2);
    }

    @Test
    void equals_withoutId_isFalseForOtherInstance() {
        UserEntity user1 = UserFixtures.aUser().build();
        UserEntity user2 = UserFixtures.aUser().build();

        assertThat(user1).isNotEqualTo(user2);
    }

    @Test
    void equals_withoutId_isTrueForSameInstance() {
        UserEntity user = UserFixtures.aUser().build();

        assertThat(user.equals(user)).isTrue();
    }

    @Test
    void hashCode_afterIdAssigned_isUnchanged() {
        UserEntity user = UserFixtures.aUser().build();
        int hashCodeBefore = user.hashCode();

        ReflectionTestUtils.setField(user, "id", 1L);

        assertThat(user.hashCode()).isEqualTo(hashCodeBefore);
    }

    @Test
    void toString_excludesPasswordHash() {
        String result = UserFixtures.aUser()
                .withPasswordHash("{bcrypt}secret-hash")
                .build()
                .toString();

        assertThat(result).doesNotContain("secret-hash");
    }

    @Test
    void toString_excludesEmail() {
        String result = UserFixtures.aUser()
                .withEmail("alice@example.com")
                .build()
                .toString();

        assertThat(result).doesNotContain("alice@example.com");
    }
}
