package com.restosuite.shared.security;

import java.util.Set;
import java.util.UUID;

public record AuthenticatedActor(
        UUID userId,
        String email,
        String roleCode,
        Set<String> permissions,
        UUID tenantId,
        String tenantSlug,
        String tenantSchema,
        DeviceType deviceType,
        String deviceFingerprint,
        long tokenVersion) {

    public boolean hasPermission(Permission permission) {
        return permissions != null && permissions.contains(permission.name());
    }
}
