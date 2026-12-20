package com.pereira_a.sky.externalproject.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tb_user_external_project")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExternalProjectEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "external_id", nullable = false, length = 200)
    private String externalId;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    public ExternalProjectEntity(Long userId, String externalId, String name) {
        this.userId = userId;
        this.externalId = externalId;
        this.name = name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ExternalProjectEntity other)) {
            return false;
        }
        return id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return ExternalProjectEntity.class.hashCode();
    }

    @Override
    public String toString() {
        return "ExternalProjectEntity{id=" + id + ", userId=" + userId + ", externalId=" + externalId + ", name=" + name
                + "}";
    }
}
