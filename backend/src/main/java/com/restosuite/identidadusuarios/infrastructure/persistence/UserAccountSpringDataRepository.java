package com.restosuite.identidadusuarios.infrastructure.persistence;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountSpringDataRepository extends JpaRepository<UserAccountJpaEntity, UUID> {

    Optional<UserAccountJpaEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRoleCodeAndStatus(String roleCode, UserStatus status);

    List<UserAccountJpaEntity> findAllByRoleId(UUID roleId);
}
