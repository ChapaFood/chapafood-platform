package com.restosuite.tenants.application;

import com.restosuite.shared.tenancy.AuthDirectoryPort;
import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.web.DomainException;
import com.restosuite.tenants.domain.model.TenantStatus;
import com.restosuite.tenants.infrastructure.persistence.AuthDirectoryJpaEntity;
import com.restosuite.tenants.infrastructure.persistence.AuthDirectorySpringDataRepository;
import com.restosuite.tenants.infrastructure.persistence.MasterTenantJpaEntity;
import com.restosuite.tenants.infrastructure.persistence.MasterTenantSpringDataRepository;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthDirectoryService implements AuthDirectoryPort {

    private final AuthDirectorySpringDataRepository directoryRepository;
    private final MasterTenantSpringDataRepository tenantRepository;

    public AuthDirectoryService(
            AuthDirectorySpringDataRepository directoryRepository,
            MasterTenantSpringDataRepository tenantRepository) {
        this.directoryRepository = directoryRepository;
        this.tenantRepository = tenantRepository;
    }

    @Override
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public Optional<DirectoryEntry> findActiveByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        return TenantContext.runInMaster(
                () -> resolveActiveEntry(directoryRepository.findByEmailIgnoreCase(normalized)));
    }

    @Override
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public Optional<DirectoryEntry> findActiveByUserId(UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return TenantContext.runInMaster(() -> resolveActiveEntry(directoryRepository.findByUserId(userId)));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registerUser(UUID tenantId, String tenantSlug, String schemaName, UUID userId, String email) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        TenantContext.runInMaster(() -> {
            if (directoryRepository.existsByEmailIgnoreCase(normalized)) {
                throw new DomainException(HttpStatus.CONFLICT, "user-email-exists",
                        "Email is already registered in the platform");
            }
            directoryRepository.save(new AuthDirectoryJpaEntity(
                    UUID.randomUUID(),
                    normalized,
                    tenantId,
                    tenantSlug,
                    schemaName,
                    userId,
                    true,
                    Instant.now()));
        });
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateUserActive(UUID userId, boolean active) {
        TenantContext.runInMaster(() -> directoryRepository.findByUserId(userId)
                .ifPresent(entry -> entry.setActive(active, Instant.now())));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void ensureUserRegistered(
            UUID tenantId, String tenantSlug, String schemaName, UUID userId, String email, boolean active) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        TenantContext.runInMaster(() -> {
            if (directoryRepository.findByUserId(userId).isPresent()
                    || directoryRepository.existsByEmailIgnoreCase(normalized)) {
                return;
            }
            directoryRepository.save(new AuthDirectoryJpaEntity(
                    UUID.randomUUID(),
                    normalized,
                    tenantId,
                    tenantSlug,
                    schemaName,
                    userId,
                    active,
                    Instant.now()));
        });
    }

    private Optional<DirectoryEntry> resolveActiveEntry(Optional<AuthDirectoryJpaEntity> entryOpt) {
        return entryOpt
                .filter(AuthDirectoryJpaEntity::isActive)
                .flatMap(entry -> tenantRepository
                        .findBySlugAndStatus(entry.getTenantSlug(), TenantStatus.ACTIVE)
                        .map(tenant -> toDirectoryEntry(entry, tenant)));
    }

    private DirectoryEntry toDirectoryEntry(AuthDirectoryJpaEntity entry, MasterTenantJpaEntity tenant) {
        return new DirectoryEntry(
                entry.getTenantId(),
                entry.getTenantSlug(),
                entry.getTenantSchema(),
                tenant.getBusinessName(),
                entry.getUserId(),
                entry.getEmail());
    }
}
