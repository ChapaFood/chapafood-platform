package com.restosuite.tenants.application;

import com.restosuite.shared.persistence.TenantFlywayMigrator;
import com.restosuite.shared.tenancy.SchemaNameValidator;
import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantScope;
import com.restosuite.shared.web.DomainException;
import com.restosuite.tenants.domain.model.Ruc;
import com.restosuite.tenants.domain.model.TenantPlan;
import com.restosuite.tenants.domain.model.TenantStatus;
import com.restosuite.tenants.domain.port.in.RegisterTenantUseCase;
import com.restosuite.tenants.domain.port.out.InitialOwnerBootstrapPort;
import com.restosuite.tenants.infrastructure.persistence.MasterTenantJpaEntity;
import com.restosuite.tenants.infrastructure.persistence.MasterTenantSpringDataRepository;
import com.restosuite.tenants.infrastructure.persistence.TenantProfileJpaEntity;
import com.restosuite.tenants.infrastructure.persistence.TenantProfileSpringDataRepository;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class TenantRegistrationService implements RegisterTenantUseCase {

    private static final Logger log = LoggerFactory.getLogger(TenantRegistrationService.class);
    private static final String PRIVACY_POLICY_VERSION = "2026.1-pe";

    private final MasterTenantSpringDataRepository masterRepository;
    private final TenantProfileSpringDataRepository profileRepository;
    private final TenantFlywayMigrator flywayMigrator;
    private final InitialOwnerBootstrapPort ownerBootstrapPort;
    private final DataSource dataSource;
    private final TransactionTemplate requiresNewTx;

    public TenantRegistrationService(
            MasterTenantSpringDataRepository masterRepository,
            TenantProfileSpringDataRepository profileRepository,
            TenantFlywayMigrator flywayMigrator,
            InitialOwnerBootstrapPort ownerBootstrapPort,
            DataSource dataSource,
            PlatformTransactionManager transactionManager) {
        this.masterRepository = masterRepository;
        this.profileRepository = profileRepository;
        this.flywayMigrator = flywayMigrator;
        this.ownerBootstrapPort = ownerBootstrapPort;
        this.dataSource = dataSource;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public RegisterTenantResult register(RegisterTenantCommand command) {
        if (!command.privacyConsentAccepted()) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "privacy-consent-required",
                    "Explicit privacy consent under Ley N° 29733 is required");
        }

        String slug = normalizeSlug(command.slug());
        String schemaName = SchemaNameValidator.toSchemaName(slug);
        Ruc ruc = new Ruc(command.ruc());
        String businessName = command.businessName().trim();
        String ownerEmail = command.ownerEmail().trim().toLowerCase(Locale.ROOT);
        Instant now = Instant.now();
        UUID tenantId = UUID.randomUUID();

        TenantContext.runInMaster(() -> requiresNewTx.executeWithoutResult(status -> {
            if (masterRepository.existsBySlug(slug)) {
                throw new DomainException(HttpStatus.CONFLICT, "tenant-slug-exists",
                        "Tenant slug already exists");
            }
            if (masterRepository.existsByRuc(ruc.value())) {
                throw new DomainException(HttpStatus.CONFLICT, "tenant-ruc-exists",
                        "Tenant RUC is already registered");
            }
            MasterTenantJpaEntity masterEntity = new MasterTenantJpaEntity(
                    tenantId,
                    slug,
                    businessName,
                    ruc.value(),
                    TenantPlan.STARTER,
                    TenantStatus.ACTIVE,
                    schemaName,
                    PRIVACY_POLICY_VERSION,
                    now,
                    now);
            masterRepository.save(masterEntity);
        }));

        try {
            flywayMigrator.provisionAndMigrate(tenantId, schemaName);
            TenantScope scope = new TenantScope(tenantId, slug, schemaName);

            UUID ownerId = TenantContext.runInTenant(scope, () -> requiresNewTx.execute(status -> {
                TenantProfileJpaEntity profile = new TenantProfileJpaEntity(
                        UUID.randomUUID(),
                        tenantId,
                        schemaName,
                        slug,
                        businessName,
                        ruc.value(),
                        TenantPlan.STARTER.name(),
                        now);
                profileRepository.save(profile);

                return ownerBootstrapPort.createInitialOwner(new InitialOwnerBootstrapPort.CreateInitialOwnerCommand(
                        tenantId,
                        slug,
                        schemaName,
                        command.ownerFullName().trim(),
                        ownerEmail,
                        command.ownerPassword(),
                        now,
                        PRIVACY_POLICY_VERSION,
                        command.clientIp(),
                        command.userAgent()));
            }));

            log.info("Provisioned tenant {} with schema {}", slug, schemaName);
            return new RegisterTenantResult(tenantId, slug, businessName, schemaName, ownerId, ownerEmail);
        } catch (RuntimeException ex) {
            rollbackProvisioning(tenantId, schemaName);
            throw ex;
        }
    }

    private String normalizeSlug(String rawSlug) {
        try {
            return SchemaNameValidator.normalizeSlug(rawSlug);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-tenant-slug", ex.getMessage());
        }
    }

    private void rollbackProvisioning(UUID tenantId, String schemaName) {
        try {
            TenantContext.runInMaster(() -> requiresNewTx.executeWithoutResult(
                    status -> masterRepository.deleteById(tenantId)));
        } catch (RuntimeException cleanupEx) {
            log.error("Failed to rollback master tenant record {}", tenantId, cleanupEx);
        }
        try {
            String safeSchema = SchemaNameValidator.requireValidSchema(schemaName);
            try (Connection connection = dataSource.getConnection();
                    Statement stmt = connection.createStatement()) {
                stmt.execute("DROP SCHEMA IF EXISTS \"" + safeSchema + "\" CASCADE");
            }
        } catch (SQLException | RuntimeException cleanupEx) {
            log.error("Failed to drop half-provisioned schema {}", schemaName, cleanupEx);
        }
    }
}
