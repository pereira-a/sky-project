package com.pereira_a.sky.externalproject.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExternalProjectRepository extends JpaRepository<ExternalProjectEntity, Long> {

    List<ExternalProjectEntity> findByUserIdOrderByExternalIdAsc(Long userId);

    Optional<ExternalProjectEntity> findByUserIdAndExternalId(Long userId, String externalId);
}
