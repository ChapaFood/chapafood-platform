package com.restosuite.identidadusuarios.domain.port.in;

import com.restosuite.shared.security.DeviceType;
import java.util.List;
import java.util.UUID;

public interface AuthenticateUserUseCase {

    ChallengeResult initiateLogin(LoginCommand command);

    VerifyLoginResult verifyCode(VerifyCodeCommand command);

    void logout(String clientIp, String userAgent);

    record LoginCommand(
            String tenantSlugHeader,
            String email,
            String rawPassword,
            DeviceType deviceType,
            String deviceFingerprint,
            String clientIp,
            String userAgent) {
    }

    record ChallengeResult(
            boolean verificationRequired,
            UUID challengeId,
            String maskedEmail,
            long expiresInSeconds) {
    }

    record VerifyCodeCommand(
            UUID challengeId,
            String code,
            String clientIp,
            String userAgent) {
    }

    record VerifyLoginResult(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            UUID tenantId,
            String tenantSlug,
            String businessName,
            String roleCode,
            List<String> permissions,
            String landingPath) {
    }
}
