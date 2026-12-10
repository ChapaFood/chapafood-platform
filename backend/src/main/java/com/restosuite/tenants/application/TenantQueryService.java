package com.restosuite.tenants.application;

import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantScope;
import com.restosuite.shared.web.DomainException;
import com.restosuite.tenants.domain.port.in.GetCurrentTenantUseCase;
import com.restosuite.tenants.infrastructure.persistence.TenantProfileJpaEntity;
import com.restosuite.tenants.infrastructure.persistence.TenantProfileSpringDataRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantQueryService implements GetCurrentTenantUseCase {

    private final TenantProfileSpringDataRepository profileRepository;

    public TenantQueryService(TenantProfileSpringDataRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public TenantSummary getCurrentTenant() {
        TenantScope scope = TenantContext.requireTenant();
        TenantProfileJpaEntity profile = profileRepository.findByTenantId(scope.tenantId())
                .orElseThrow(() -> new DomainException(
                        HttpStatus.NOT_FOUND,
                        "tenant-profile-not-found",
                        "Tenant profile not found in isolated schema"));
        return new TenantSummary(
                profile.getTenantId(),
                profile.getSlug(),
                profile.getBusinessName(),
                profile.getRuc(),
                profile.getPlan(),
                "ACTIVE",
                scope.schemaName());
    }
}
