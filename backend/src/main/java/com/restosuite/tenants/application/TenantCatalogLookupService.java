package com.restosuite.tenants.application;

import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantLookupPort;
import com.restosuite.shared.tenancy.TenantScope;
import com.restosuite.tenants.domain.model.TenantStatus;
import com.restosuite.tenants.infrastructure.persistence.MasterTenantSpringDataRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantCatalogLookupService implements TenantLookupPort {

    private final MasterTenantSpringDataRepository masterRepository;

    public TenantCatalogLookupService(MasterTenantSpringDataRepository masterRepository) {
        this.masterRepository = masterRepository;
    }

    @Override
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public Optional<TenantScope> findActiveBySlug(String slug) {
        return TenantContext.runInMaster(() -> masterRepository
                .findBySlugAndStatus(slug, TenantStatus.ACTIVE)
                .map(t -> new TenantScope(t.getId(), t.getSlug(), t.getSchemaName())));
    }

    @Override
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public List<TenantScope> findAllActiveTenants() {
        return TenantContext.runInMaster(() -> masterRepository
                .findAllByStatus(TenantStatus.ACTIVE)
                .stream()
                .map(t -> new TenantScope(t.getId(), t.getSlug(), t.getSchemaName()))
                .toList());
    }
}
