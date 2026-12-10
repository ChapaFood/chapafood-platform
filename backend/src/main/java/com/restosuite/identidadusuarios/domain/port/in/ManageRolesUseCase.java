package com.restosuite.identidadusuarios.domain.port.in;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ManageRolesUseCase {

    List<PermissionCatalogItem> listCatalogPermissions();

    List<RoleSummary> listRoles();

    RoleSummary createRole(CreateRoleCommand command);

    RoleSummary updateRolePermissions(UpdateRolePermissionsCommand command);

    record PermissionCatalogItem(String code, String description) {
    }

    record RoleSummary(
            UUID id,
            String code,
            String displayName,
            String description,
            boolean administrative,
            boolean systemRole,
            List<String> permissions) {
    }

    record CreateRoleCommand(
            String code,
            String displayName,
            String description,
            boolean administrative,
            Set<String> permissions,
            String clientIp,
            String userAgent) {
    }

    record UpdateRolePermissionsCommand(
            String roleCode,
            Set<String> permissions,
            String clientIp,
            String userAgent) {
    }
}
