package com.restosuite.shared.audit;

import java.util.Map;
import java.util.UUID;

public record AuditCommand(
        UUID actorUserId,
        String actorRole,
        String action,
        String resourceType,
        String resourceId,
        String deviceId,
        String ipAddress,
        String userAgent,
        Map<String, Object> metadata) {
}
