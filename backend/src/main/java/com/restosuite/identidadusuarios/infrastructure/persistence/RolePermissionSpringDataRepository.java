package com.restosuite.identidadusuarios.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolePermissionSpringDataRepository
        extends JpaRepository<RolePermissionJpaEntity, RolePermissionId> {

    List<RolePermissionJpaEntity> findAllByRoleId(UUID roleId);

    void deleteAllByRoleId(UUID roleId);
}
