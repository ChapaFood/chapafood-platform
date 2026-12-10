package com.restosuite.identidadusuarios.domain.port.out;

import com.restosuite.shared.security.DeviceType;
import java.util.List;
import java.util.UUID;

public interface TokenIssuerPort {

    IssuedToken issueToken(TokenIssueCommand command);

    record TokenIssueCommand(
            UUID userId,
            String email,
            String fullName,
            String roleCode,
            List<String> permissions,
            boolean administrativeRole,
            long tokenVersion,
            UUID tenantId,
            String tenantSlug,
            String tenantSchema,
            DeviceType deviceType,
            String deviceFingerprint) {
    }

    record IssuedToken(String accessToken, long expiresInSeconds) {
    }
}
