package com.pereira_a.sky.externalproject.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.fixtures.ExternalProjectFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ExternalProjectEntityTest {

    @Test
    void equals_withSameId_isTrue() {
        ExternalProjectEntity project1 =
                ExternalProjectFixtures.anExternalProject().withId(1L).build();
        ExternalProjectEntity project2 =
                ExternalProjectFixtures.anExternalProject().withId(1L).build();

        assertThat(project1).isEqualTo(project2);
    }

    @Test
    void equals_withDifferentIds_isFalse() {
        ExternalProjectEntity project1 =
                ExternalProjectFixtures.anExternalProject().withId(1L).build();
        ExternalProjectEntity project2 =
                ExternalProjectFixtures.anExternalProject().withId(2L).build();

        assertThat(project1).isNotEqualTo(project2);
    }

    @Test
    void equals_withoutId_isFalseForOtherInstance() {
        ExternalProjectEntity project1 =
                ExternalProjectFixtures.anExternalProject().build();
        ExternalProjectEntity project2 =
                ExternalProjectFixtures.anExternalProject().build();

        assertThat(project1).isNotEqualTo(project2);
    }

    @Test
    void equals_withoutId_isTrueForSameInstance() {
        ExternalProjectEntity project =
                ExternalProjectFixtures.anExternalProject().build();

        assertThat(project.equals(project)).isTrue();
    }

    @Test
    void hashCode_afterIdAssigned_isUnchanged() {
        ExternalProjectEntity project =
                ExternalProjectFixtures.anExternalProject().build();
        int hashCodeBefore = project.hashCode();

        ReflectionTestUtils.setField(project, "id", 1L);

        assertThat(project.hashCode()).isEqualTo(hashCodeBefore);
    }
}
