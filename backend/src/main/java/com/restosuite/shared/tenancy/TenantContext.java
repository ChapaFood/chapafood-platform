package com.restosuite.shared.tenancy;

import java.util.Optional;
import java.util.function.Supplier;

public final class TenantContext {

    private static final ThreadLocal<TenantScope> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(TenantScope scope) {
        if (scope == null) {
            CURRENT.remove();
            return;
        }
        CURRENT.set(scope);
    }

    public static Optional<TenantScope> get() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static TenantScope requireTenant() {
        TenantScope scope = CURRENT.get();
        if (scope == null || scope.isMaster()) {
            throw new IllegalStateException("Tenant context is missing or master-only for tenant-scoped operation");
        }
        return scope;
    }

    public static String getCurrentSchemaOrMaster() {
        TenantScope scope = CURRENT.get();
        return scope != null ? scope.schemaName() : SchemaNameValidator.MASTER_SCHEMA;
    }

    public static void clear() {
        CURRENT.remove();
    }

    public static <T> T runInTenant(TenantScope scope, Supplier<T> action) {
        TenantScope previous = CURRENT.get();
        try {
            CURRENT.set(scope);
            return action.get();
        } finally {
            restore(previous);
        }
    }

    public static void runInTenant(TenantScope scope, Runnable action) {
        runInTenant(scope, () -> {
            action.run();
            return null;
        });
    }

    public static <T> T runInMaster(Supplier<T> action) {
        return runInTenant(TenantScope.master(), action);
    }

    public static void runInMaster(Runnable action) {
        runInTenant(TenantScope.master(), action);
    }

    private static void restore(TenantScope previous) {
        if (previous == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(previous);
        }
    }
}
