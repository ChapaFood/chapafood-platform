package com.restosuite.tenants.domain.port.out;

import java.time.Instant;
import java.util.UUID;

public interface InitialOwnerBootstrapPort {

    UUID createInitialOwner(CreateInitialOwnerCommand command);

    record CreateInitialOwnerCommand(
            UUID tenantId,
            String tenantSlug,
            String tenantSchema,
            String fullName,
            String email,
            String rawPassword,
            Instant privacyConsentAcceptedAt,
            String privacyPolicyVersion,
            String clientIp,
            String userAgent) {
    }
}
