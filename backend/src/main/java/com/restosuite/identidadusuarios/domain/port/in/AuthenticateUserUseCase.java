package com.restosuite.identidadusuarios.domain.port.in;

import com.restosuite.shared.security.DeviceType;
import java.util.List;
import java.util.UUID;

public interface AuthenticateUserUseCase {

    LoginResult login(LoginCommand command);

    record LoginCommand(
            String tenantSlugFromRequest,
            String tenantSlugFromBody,
            String email,
            String rawPassword,
            DeviceType deviceType,
            String deviceFingerprint,
            String clientIp,
            String userAgent) {
    }

    record LoginResult(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            UUID tenantId,
            String tenantSlug,
            String roleCode,
            List<String> permissions) {
    }
}
