package com.restosuite.identidadusuarios.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserDeviceSpringDataRepository extends JpaRepository<UserDeviceJpaEntity, UUID> {

    List<UserDeviceJpaEntity> findAllByUserId(UUID userId);

    Optional<UserDeviceJpaEntity> findByUserIdAndDeviceFingerprint(UUID userId, String deviceFingerprint);

    boolean existsByUserIdAndDeviceFingerprintAndActiveTrue(UUID userId, String deviceFingerprint);
}
