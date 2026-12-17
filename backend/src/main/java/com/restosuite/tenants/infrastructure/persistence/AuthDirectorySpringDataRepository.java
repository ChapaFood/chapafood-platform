package com.restosuite.tenants.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthDirectorySpringDataRepository extends JpaRepository<AuthDirectoryJpaEntity, UUID> {

    Optional<AuthDirectoryJpaEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<AuthDirectoryJpaEntity> findByUserId(UUID userId);
}
