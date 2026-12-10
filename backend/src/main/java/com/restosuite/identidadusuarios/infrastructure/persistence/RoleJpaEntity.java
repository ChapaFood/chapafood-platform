package com.restosuite.identidadusuarios.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "roles")
public class RoleJpaEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "tenant_schema", nullable = false, length = 64)
    private String tenantSchema;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(name = "display_name", nullable = false, length = 80)
    private String displayName;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private boolean administrative;

    @Column(name = "system_role", nullable = false)
    private boolean systemRole;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RoleJpaEntity() {
    }

    public RoleJpaEntity(
            UUID id,
            UUID tenantId,
            String tenantSchema,
            String code,
            String displayName,
            String description,
            boolean administrative,
            boolean systemRole,
            Instant now) {
        this.id = id;
        this.tenantId = tenantId;
        this.tenantSchema = tenantSchema;
        this.code = code;
        this.displayName = displayName;
        this.description = description;
        this.administrative = administrative;
        this.systemRole = systemRole;
        this.active = true;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isAdministrative() {
        return administrative;
    }

    public boolean isSystemRole() {
        return systemRole;
    }

    public boolean isActive() {
        return active;
    }

    public void touch(Instant now) {
        this.updatedAt = now;
    }
}
