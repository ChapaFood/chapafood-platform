package com.restosuite.shared.audit;

import com.restosuite.shared.security.Role;
import java.util.Map;
import java.util.UUID;

public record AuditCommand(
        UUID actorUserId,
        Role actorRole,
        String action,
        String resourceType,
        String resourceId,
        String deviceId,
        String ipAddress,
        String userAgent,
        Map<String, Object> metadata) {
}
