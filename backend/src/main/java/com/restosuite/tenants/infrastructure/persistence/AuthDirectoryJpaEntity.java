package com.restosuite.tenants.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "master", name = "auth_directory")
public class AuthDirectoryJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "tenant_slug", nullable = false, length = 45)
    private String tenantSlug;

    @Column(name = "tenant_schema", nullable = false, length = 64)
    private String tenantSchema;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AuthDirectoryJpaEntity() {
    }

    public AuthDirectoryJpaEntity(
            UUID id,
            String email,
            UUID tenantId,
            String tenantSlug,
            String tenantSchema,
            UUID userId,
            boolean active,
            Instant now) {
        this.id = id;
        this.email = email;
        this.tenantId = tenantId;
        this.tenantSlug = tenantSlug;
        this.tenantSchema = tenantSchema;
        this.userId = userId;
        this.active = active;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public String getTenantSlug() {
        return tenantSlug;
    }

    public String getTenantSchema() {
        return tenantSchema;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active, Instant now) {
        this.active = active;
        this.updatedAt = now;
    }
}
