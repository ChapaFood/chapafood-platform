package com.restosuite.identidadusuarios.domain.port.out;

import com.restosuite.shared.security.DeviceType;
import com.restosuite.shared.security.Role;
import java.util.UUID;

public interface TokenIssuerPort {

    IssuedToken issueToken(TokenIssueCommand command);

    record TokenIssueCommand(
            UUID userId,
            String email,
            String fullName,
            Role role,
            UUID tenantId,
            String tenantSlug,
            String tenantSchema,
            DeviceType deviceType,
            String deviceFingerprint) {
    }

    record IssuedToken(String accessToken, long expiresInSeconds) {
    }
}
