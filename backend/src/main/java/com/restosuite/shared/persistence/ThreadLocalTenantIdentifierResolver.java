package com.restosuite.shared.persistence;

import com.restosuite.shared.tenancy.TenantContext;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;

@Component
public class ThreadLocalTenantIdentifierResolver implements CurrentTenantIdentifierResolver<String> {

    @Override
    public String resolveCurrentTenantIdentifier() {
        return TenantContext.getCurrentSchemaOrMaster();
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }
}
