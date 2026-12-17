package com.restosuite.identidadusuarios.infrastructure.persistence;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import com.restosuite.shared.tenancy.AuthDirectoryPort;
import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantLookupPort;
import com.restosuite.shared.tenancy.TenantScope;
import java.util.List;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class AuthDirectoryBackfillRunner {

    private final TenantLookupPort tenantLookupPort;
    private final UserAccountSpringDataRepository userRepository;
    private final AuthDirectoryPort authDirectoryPort;
    private final TransactionTemplate readOnlyTx;

    public AuthDirectoryBackfillRunner(
            TenantLookupPort tenantLookupPort,
            UserAccountSpringDataRepository userRepository,
            AuthDirectoryPort authDirectoryPort,
            PlatformTransactionManager transactionManager) {
        this.tenantLookupPort = tenantLookupPort;
        this.userRepository = userRepository;
        this.authDirectoryPort = authDirectoryPort;
        this.readOnlyTx = new TransactionTemplate(transactionManager);
        this.readOnlyTx.setReadOnly(true);
    }

    @Order(2)
    @EventListener(ApplicationReadyEvent.class)
    public void backfillDirectory() {
        List<TenantScope> tenants = tenantLookupPort.findAllActiveTenants();
        for (TenantScope tenant : tenants) {
            List<UserAccountJpaEntity> users = TenantContext.runInTenant(
                    tenant, () -> readOnlyTx.execute(status -> userRepository.findAll()));
            if (users == null) {
                continue;
            }
            for (UserAccountJpaEntity user : users) {
                authDirectoryPort.ensureUserRegistered(
                        tenant.tenantId(),
                        tenant.slug(),
                        tenant.schemaName(),
                        user.getId(),
                        user.getEmail(),
                        user.getStatus() == UserStatus.ACTIVE);
            }
        }
    }
}
