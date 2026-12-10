package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.identidadusuarios.domain.port.in.ManageRolesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Roles & Permissions", description = "Roles adaptables y permisos granulares por restaurante")
@SecurityRequirement(name = "bearerAuth")
public class RoleController {

    private final ManageRolesUseCase manageRolesUseCase;

    public RoleController(ManageRolesUseCase manageRolesUseCase) {
        this.manageRolesUseCase = manageRolesUseCase;
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('PERM_ROLES_READ')")
    @Operation(summary = "Listar catálogo de permisos disponibles para asignar a roles")
    public List<ManageRolesUseCase.PermissionCatalogItem> listPermissions() {
        return manageRolesUseCase.listCatalogPermissions();
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('PERM_ROLES_READ')")
    @Operation(summary = "Listar roles configurados en el restaurante actual")
    public List<ManageRolesUseCase.RoleSummary> listRoles() {
        return manageRolesUseCase.listRoles();
    }

    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_ROLES_MANAGE')")
    @Operation(summary = "Crear un nuevo rol personalizado para el restaurante")
    public ManageRolesUseCase.RoleSummary createRole(
            @Valid @RequestBody CreateRoleHttpRequest request,
            HttpServletRequest httpRequest) {
        return manageRolesUseCase.createRole(new ManageRolesUseCase.CreateRoleCommand(
                request.code(),
                request.displayName(),
                request.description(),
                request.administrative(),
                request.permissions(),
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")));
    }

    @PutMapping("/roles/{roleCode}/permissions")
    @PreAuthorize("hasAuthority('PERM_ROLES_MANAGE')")
    @Operation(summary = "Actualizar los permisos de un rol del restaurante")
    public ManageRolesUseCase.RoleSummary updatePermissions(
            @PathVariable String roleCode,
            @Valid @RequestBody UpdateRolePermissionsHttpRequest request,
            HttpServletRequest httpRequest) {
        return manageRolesUseCase.updateRolePermissions(new ManageRolesUseCase.UpdateRolePermissionsCommand(
                roleCode,
                request.permissions(),
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")));
    }
}
