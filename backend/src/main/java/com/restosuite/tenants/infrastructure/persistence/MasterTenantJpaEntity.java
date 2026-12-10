package com.restosuite.tenants.infrastructure.persistence;

import com.restosuite.tenants.domain.model.TenantPlan;
import com.restosuite.tenants.domain.model.TenantStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "master", name = "tenants")
public class MasterTenantJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 45)
    private String slug;

    @Column(name = "business_name", nullable = false, length = 150)
    private String businessName;

    @Column(nullable = false, unique = true, length = 11)
    private String ruc;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TenantPlan plan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TenantStatus status;

    @Column(name = "schema_name", nullable = false, unique = true, length = 64)
    private String schemaName;

    @Column(name = "privacy_policy_version", nullable = false, length = 20)
    private String privacyPolicyVersion;

    @Column(name = "privacy_consent_accepted_at", nullable = false)
    private Instant privacyConsentAcceptedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MasterTenantJpaEntity() {
    }

    public MasterTenantJpaEntity(
            UUID id,
            String slug,
            String businessName,
            String ruc,
            TenantPlan plan,
            TenantStatus status,
            String schemaName,
            String privacyPolicyVersion,
            Instant privacyConsentAcceptedAt,
            Instant now) {
        this.id = id;
        this.slug = slug;
        this.businessName = businessName;
        this.ruc = ruc;
        this.plan = plan;
        this.status = status;
        this.schemaName = schemaName;
        this.privacyPolicyVersion = privacyPolicyVersion;
        this.privacyConsentAcceptedAt = privacyConsentAcceptedAt;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getBusinessName() {
        return businessName;
    }

    public String getRuc() {
        return ruc;
    }

    public TenantPlan getPlan() {
        return plan;
    }

    public TenantStatus getStatus() {
        return status;
    }

    public String getSchemaName() {
        return schemaName;
    }
}
