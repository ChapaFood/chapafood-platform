package com.restosuite.shared.tenancy;

import java.util.UUID;

public record TenantScope(UUID tenantId, String slug, String schemaName) {

    public TenantScope {
        SchemaNameValidator.requireValidSchema(schemaName);
    }

    public static TenantScope master() {
        return new TenantScope(null, SchemaNameValidator.MASTER_SCHEMA, SchemaNameValidator.MASTER_SCHEMA);
    }

    public boolean isMaster() {
        return SchemaNameValidator.MASTER_SCHEMA.equals(schemaName);
    }
}
