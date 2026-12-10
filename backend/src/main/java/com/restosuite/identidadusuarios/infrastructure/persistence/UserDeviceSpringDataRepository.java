package com.restosuite.identidadusuarios.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserDeviceSpringDataRepository extends JpaRepository<UserDeviceJpaEntity, UUID> {

    List<UserDeviceJpaEntity> findAllByUserId(UUID userId);
}
