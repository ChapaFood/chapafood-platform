package com.restosuite.identidadusuarios.application;

import com.restosuite.identidadusuarios.domain.port.in.ManageRolesUseCase;
import com.restosuite.identidadusuarios.infrastructure.persistence.RoleJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.RolePermissionJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.RolePermissionSpringDataRepository;
import com.restosuite.identidadusuarios.infrastructure.persistence.RoleSpringDataRepository;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserAccountJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserAccountSpringDataRepository;
import com.restosuite.shared.audit.AuditCommand;
import com.restosuite.shared.audit.AuditLogPort;
import com.restosuite.shared.security.AuthenticatedActor;
import com.restosuite.shared.security.CurrentActorResolver;
import com.restosuite.shared.security.Permission;
import com.restosuite.shared.security.SystemRoles;
import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantScope;
import com.restosuite.shared.web.DomainException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoleManagementService implements ManageRolesUseCase {

    private final RoleSpringDataRepository roleRepository;
    private final RolePermissionSpringDataRepository permissionRepository;
    private final UserAccountSpringDataRepository userRepository;
    private final CurrentActorResolver currentActorResolver;
    private final AuditLogPort auditLogPort;

    public RoleManagementService(
            RoleSpringDataRepository roleRepository,
            RolePermissionSpringDataRepository permissionRepository,
            UserAccountSpringDataRepository userRepository,
            CurrentActorResolver currentActorResolver,
            AuditLogPort auditLogPort) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.currentActorResolver = currentActorResolver;
        this.auditLogPort = auditLogPort;
    }

    @Override
    public List<PermissionCatalogItem> listCatalogPermissions() {
        return Arrays.stream(Permission.values())
                .map(p -> new PermissionCatalogItem(p.name(), p.description()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleSummary> listRoles() {
        TenantContext.requireTenant();
        return roleRepository.findAllByActiveTrueOrderBySystemRoleDescCodeAsc().stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    @Transactional
    public RoleSummary createRole(CreateRoleCommand command) {
        TenantScope scope = TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();

        String normalizedCode;
        try {
            normalizedCode = SystemRoles.normalizeCode(command.code());
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-role-code", ex.getMessage());
        }
        if (roleRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new DomainException(HttpStatus.CONFLICT, "role-already-exists",
                    "Role code already exists in this restaurant");
        }

        Set<Permission> validatedPermissions = validateAndCheckEscalation(command.permissions(), actor);
        Instant now = Instant.now();
        UUID roleId = UUID.randomUUID();
        RoleJpaEntity entity = new RoleJpaEntity(
                roleId,
                scope.tenantId(),
                scope.schemaName(),
                normalizedCode,
                command.displayName().trim(),
                command.description() != null ? command.description().trim() : null,
                command.administrative(),
                false,
                now);
        roleRepository.save(entity);

        List<RolePermissionJpaEntity> permEntities = validatedPermissions.stream()
                .map(perm -> new RolePermissionJpaEntity(roleId, perm.name(), scope.tenantId(), scope.schemaName()))
                .toList();
        permissionRepository.saveAll(permEntities);

        auditLogPort.record(new AuditCommand(
                actor.userId(),
                actor.roleCode(),
                "ROLE_CREATED",
                "ROLE",
                normalizedCode,
                actor.deviceFingerprint(),
                command.clientIp(),
                command.userAgent(),
                Map.of("permissions", validatedPermissions.stream().map(Enum::name).sorted().toList())));

        return toSummary(entity);
    }

    @Override
    @Transactional
    public RoleSummary updateRolePermissions(UpdateRolePermissionsCommand command) {
        TenantScope scope = TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();

        String normalizedCode;
        try {
            normalizedCode = SystemRoles.normalizeCode(command.roleCode());
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-role-code", ex.getMessage());
        }
        if (SystemRoles.GERENTE.equals(normalizedCode)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "protected-system-role",
                    "GERENTE permissions cannot be modified");
        }

        RoleJpaEntity role = roleRepository.findByCodeIgnoreCase(normalizedCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "role-not-found", "Role not found"));

        Set<Permission> validatedPermissions = validateAndCheckEscalation(command.permissions(), actor);
        permissionRepository.deleteAllByRoleId(role.getId());
        permissionRepository.flush();

        List<RolePermissionJpaEntity> permEntities = validatedPermissions.stream()
                .map(perm -> new RolePermissionJpaEntity(
                        role.getId(), perm.name(), scope.tenantId(), scope.schemaName()))
                .toList();
        permissionRepository.saveAll(permEntities);

        Instant now = Instant.now();
        role.touch(now);
        List<UserAccountJpaEntity> affectedUsers = userRepository.findAllByRoleId(role.getId());
        for (UserAccountJpaEntity user : affectedUsers) {
            user.bumpTokenVersion(now);
        }

        auditLogPort.record(new AuditCommand(
                actor.userId(),
                actor.roleCode(),
                "ROLE_PERMISSIONS_UPDATED",
                "ROLE",
                normalizedCode,
                actor.deviceFingerprint(),
                command.clientIp(),
                command.userAgent(),
                Map.of("permissions", validatedPermissions.stream().map(Enum::name).sorted().toList())));

        return toSummary(role);
    }

    private Set<Permission> validateAndCheckEscalation(Set<String> rawPermissions, AuthenticatedActor actor) {
        if (rawPermissions == null || rawPermissions.isEmpty()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "permissions-required",
                    "At least one permission is required");
        }
        Set<Permission> parsed;
        try {
            parsed = rawPermissions.stream()
                    .map(code -> Permission.valueOf(code.trim().toUpperCase()))
                    .collect(Collectors.toSet());
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-permission",
                    "Unknown permission code in request");
        }
        for (Permission perm : parsed) {
            if (!actor.hasPermission(perm)) {
                throw new DomainException(HttpStatus.FORBIDDEN, "forbidden-privilege-escalation",
                        "Cannot assign a permission you do not possess: " + perm.name());
            }
        }
        return parsed;
    }

    private RoleSummary toSummary(RoleJpaEntity role) {
        List<String> perms = permissionRepository.findAllByRoleId(role.getId()).stream()
                .map(RolePermissionJpaEntity::getPermissionCode)
                .sorted()
                .toList();
        return new RoleSummary(
                role.getId(),
                role.getCode(),
                role.getDisplayName(),
                role.getDescription(),
                role.isAdministrative(),
                role.isSystemRole(),
                perms);
    }
}
