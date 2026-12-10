package com.restosuite.shared.tenancy;

import java.util.List;
import java.util.Optional;

public interface TenantLookupPort {

    Optional<TenantScope> findActiveBySlug(String slug);

    List<TenantScope> findAllActiveTenants();
}
