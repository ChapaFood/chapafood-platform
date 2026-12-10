package com.restosuite.tenants.domain.port.in;

import java.util.UUID;

public interface RegisterTenantUseCase {

    RegisterTenantResult register(RegisterTenantCommand command);

    record RegisterTenantCommand(
            String slug,
            String businessName,
            String ruc,
            String ownerFullName,
            String ownerEmail,
            String ownerPassword,
            boolean privacyConsentAccepted,
            String clientIp,
            String userAgent) {
    }

    record RegisterTenantResult(
            UUID tenantId,
            String slug,
            String businessName,
            String schemaName,
            UUID ownerUserId,
            String ownerEmail) {
    }
}
