package com.restosuite.shared.tenancy;

import java.util.Locale;
import java.util.regex.Pattern;

public final class SchemaNameValidator {

    public static final String MASTER_SCHEMA = "master";
    private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{2,40}$");
    private static final Pattern SCHEMA_PATTERN = Pattern.compile("^(master|tenant_[a-z0-9_]{3,50})$");

    private SchemaNameValidator() {
    }

    public static String toSchemaName(String slug) {
        if (slug == null) {
            throw new IllegalArgumentException("Tenant slug must not be null");
        }
        String normalized = slug.trim().toLowerCase(Locale.ROOT);
        if (!SLUG_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Invalid tenant slug format: " + slug);
        }
        String candidate = "tenant_" + normalized.replace('-', '_');
        return requireValidSchema(candidate);
    }

    public static String requireValidSchema(String schemaName) {
        if (schemaName == null || !SCHEMA_PATTERN.matcher(schemaName).matches()) {
            throw new IllegalArgumentException("Unsafe or invalid PostgreSQL schema name: " + schemaName);
        }
        return schemaName;
    }

    public static String normalizeSlug(String slug) {
        if (slug == null) {
            throw new IllegalArgumentException("Tenant slug must not be null");
        }
        String normalized = slug.trim().toLowerCase(Locale.ROOT);
        if (!SLUG_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Invalid tenant slug format: " + slug);
        }
        return normalized;
    }
}
