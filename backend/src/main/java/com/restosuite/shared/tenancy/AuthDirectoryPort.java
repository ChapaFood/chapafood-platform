package com.restosuite.shared.tenancy;

import java.util.Optional;
import java.util.UUID;

public interface AuthDirectoryPort {

    Optional<DirectoryEntry> findActiveByEmail(String email);

    Optional<DirectoryEntry> findActiveByUserId(UUID userId);

    void registerUser(UUID tenantId, String tenantSlug, String schemaName, UUID userId, String email);

    void updateUserActive(UUID userId, boolean active);

    void ensureUserRegistered(
            UUID tenantId, String tenantSlug, String schemaName, UUID userId, String email, boolean active);

    record DirectoryEntry(
            UUID tenantId,
            String tenantSlug,
            String schemaName,
            String businessName,
            UUID userId,
            String email) {
    }
}
