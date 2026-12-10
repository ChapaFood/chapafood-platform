package com.restosuite.tenants.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tenant_profiles")
public class TenantProfileJpaEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "tenant_schema", nullable = false, length = 64)
    private String tenantSchema;

    @Column(nullable = false, length = 45)
    private String slug;

    @Column(name = "business_name", nullable = false, length = 150)
    private String businessName;

    @Column(nullable = false, length = 11)
    private String ruc;

    @Column(nullable = false, length = 30)
    private String plan;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected TenantProfileJpaEntity() {
    }

    public TenantProfileJpaEntity(
            UUID id,
            UUID tenantId,
            String tenantSchema,
            String slug,
            String businessName,
            String ruc,
            String plan,
            Instant createdAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.tenantSchema = tenantSchema;
        this.slug = slug;
        this.businessName = businessName;
        this.ruc = ruc;
        this.plan = plan;
        this.createdAt = createdAt;
    }

    public UUID getTenantId() {
        return tenantId;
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

    public String getPlan() {
        return plan;
    }
}
