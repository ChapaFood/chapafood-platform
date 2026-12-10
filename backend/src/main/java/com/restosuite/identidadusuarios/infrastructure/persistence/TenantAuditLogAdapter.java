package com.restosuite.identidadusuarios.infrastructure.persistence;

import com.restosuite.shared.audit.AuditCommand;
import com.restosuite.shared.audit.AuditLogPort;
import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantScope;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TenantAuditLogAdapter implements AuditLogPort {

    private final AuditLogSpringDataRepository repository;

    public TenantAuditLogAdapter(AuditLogSpringDataRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuditCommand command) {
        TenantScope scope = TenantContext.requireTenant();
        String userAgent = command.userAgent();
        if (userAgent != null && userAgent.length() > 255) {
            userAgent = userAgent.substring(0, 255);
        }
        AuditLogJpaEntity entry = new AuditLogJpaEntity(
                UUID.randomUUID(),
                scope.tenantId(),
                scope.schemaName(),
                command.actorUserId(),
                command.actorRole() != null ? command.actorRole().name() : null,
                command.action(),
                command.resourceType(),
                command.resourceId(),
                command.deviceId(),
                command.ipAddress(),
                userAgent,
                command.metadata(),
                Instant.now());
        repository.save(entry);
    }
}
