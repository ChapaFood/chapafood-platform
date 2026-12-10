package com.restosuite.tenants.domain.port.in;

import java.util.UUID;

public interface GetCurrentTenantUseCase {

    TenantSummary getCurrentTenant();

    record TenantSummary(
            UUID tenantId,
            String slug,
            String businessName,
            String ruc,
            String plan,
            String status,
            String schemaName) {
    }
}
