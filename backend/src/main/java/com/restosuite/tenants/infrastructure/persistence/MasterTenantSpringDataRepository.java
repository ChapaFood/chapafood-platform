package com.restosuite.tenants.infrastructure.persistence;

import com.restosuite.tenants.domain.model.TenantStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MasterTenantSpringDataRepository extends JpaRepository<MasterTenantJpaEntity, UUID> {

    boolean existsBySlug(String slug);

    boolean existsByRuc(String ruc);

    Optional<MasterTenantJpaEntity> findBySlugAndStatus(String slug, TenantStatus status);

    List<MasterTenantJpaEntity> findAllByStatus(TenantStatus status);
}
