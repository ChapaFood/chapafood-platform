package com.restosuite.identidadusuarios.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@IdClass(RolePermissionId.class)
@Table(name = "role_permissions")
public class RolePermissionJpaEntity {

    @Id
    @Column(name = "role_id", nullable = false)
    private UUID roleId;

    @Id
    @Column(name = "permission_code", nullable = false, length = 60)
    private String permissionCode;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "tenant_schema", nullable = false, length = 64)
    private String tenantSchema;

    protected RolePermissionJpaEntity() {
    }

    public RolePermissionJpaEntity(UUID roleId, String permissionCode, UUID tenantId, String tenantSchema) {
        this.roleId = roleId;
        this.permissionCode = permissionCode;
        this.tenantId = tenantId;
        this.tenantSchema = tenantSchema;
    }

    public UUID getRoleId() {
        return roleId;
    }

    public String getPermissionCode() {
        return permissionCode;
    }
}
