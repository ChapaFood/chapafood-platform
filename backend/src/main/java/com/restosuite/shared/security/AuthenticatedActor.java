package com.restosuite.shared.security;

import java.util.UUID;

public record AuthenticatedActor(
        UUID userId,
        String email,
        Role role,
        UUID tenantId,
        String tenantSlug,
        String tenantSchema,
        DeviceType deviceType,
        String deviceFingerprint) {
}
