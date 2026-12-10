package com.restosuite.tenants.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantProfileSpringDataRepository extends JpaRepository<TenantProfileJpaEntity, UUID> {

    Optional<TenantProfileJpaEntity> findByTenantId(UUID tenantId);
}
