package com.restosuite.identidadusuarios.infrastructure.persistence;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import com.restosuite.shared.security.SessionValidationPort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TenantSessionValidationAdapter implements SessionValidationPort {

    private final UserAccountSpringDataRepository userRepository;
    private final UserDeviceSpringDataRepository deviceRepository;

    public TenantSessionValidationAdapter(
            UserAccountSpringDataRepository userRepository,
            UserDeviceSpringDataRepository deviceRepository) {
        this.userRepository = userRepository;
        this.deviceRepository = deviceRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ActiveSessionState> findSessionState(UUID userId, String deviceFingerprint) {
        return userRepository.findById(userId).map(user -> {
            boolean deviceAuthorized = deviceFingerprint == null
                    || deviceRepository.existsByUserIdAndDeviceFingerprintAndActiveTrue(userId, deviceFingerprint);
            return new ActiveSessionState(
                    user.getStatus() == UserStatus.ACTIVE,
                    user.getRoleCode(),
                    user.getTokenVersion(),
                    deviceAuthorized);
        });
    }
}
