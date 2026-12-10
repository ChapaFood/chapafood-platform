package com.restosuite.shared.security;

import java.util.Optional;
import java.util.UUID;

public interface SessionValidationPort {

    Optional<ActiveSessionState> findSessionState(UUID userId, String deviceFingerprint);

    record ActiveSessionState(
            boolean userActive,
            String currentRoleCode,
            long tokenVersion,
            boolean deviceAuthorized) {
    }
}
