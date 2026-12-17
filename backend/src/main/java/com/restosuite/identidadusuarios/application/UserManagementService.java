package com.restosuite.identidadusuarios.application;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import com.restosuite.identidadusuarios.domain.port.in.ManageUsersUseCase;
import com.restosuite.identidadusuarios.infrastructure.persistence.AuditLogJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.AuditLogSpringDataRepository;
import com.restosuite.identidadusuarios.infrastructure.persistence.RoleJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.RolePermissionJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.RolePermissionSpringDataRepository;
import com.restosuite.identidadusuarios.infrastructure.persistence.RoleSpringDataRepository;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserAccountJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserAccountSpringDataRepository;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserDeviceJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserDeviceSpringDataRepository;
import com.restosuite.shared.audit.AuditCommand;
import com.restosuite.shared.audit.AuditLogPort;
import com.restosuite.shared.security.AuthenticatedActor;
import com.restosuite.shared.security.CurrentActorResolver;
import com.restosuite.shared.security.DeviceType;
import com.restosuite.shared.security.Permission;
import com.restosuite.shared.security.SystemRoles;
import com.restosuite.shared.tenancy.AuthDirectoryPort;
import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantScope;
import com.restosuite.shared.web.DomainException;
import com.restosuite.tenants.domain.port.out.InitialOwnerBootstrapPort;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserManagementService implements InitialOwnerBootstrapPort, ManageUsersUseCase {

    private static final String PRIVACY_POLICY_VERSION = "2026.1-pe";

    private final UserAccountSpringDataRepository userRepository;
    private final RoleSpringDataRepository roleRepository;
    private final RolePermissionSpringDataRepository rolePermissionRepository;
    private final UserDeviceSpringDataRepository deviceRepository;
    private final AuditLogSpringDataRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogPort auditLogPort;
    private final CurrentActorResolver currentActorResolver;
    private final AuthDirectoryPort authDirectoryPort;

    public UserManagementService(
            UserAccountSpringDataRepository userRepository,
            RoleSpringDataRepository roleRepository,
            RolePermissionSpringDataRepository rolePermissionRepository,
            UserDeviceSpringDataRepository deviceRepository,
            AuditLogSpringDataRepository auditLogRepository,
            PasswordEncoder passwordEncoder,
            AuditLogPort auditLogPort,
            CurrentActorResolver currentActorResolver,
            AuthDirectoryPort authDirectoryPort) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.deviceRepository = deviceRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogPort = auditLogPort;
        this.currentActorResolver = currentActorResolver;
        this.authDirectoryPort = authDirectoryPort;
    }

    @Override
    @Transactional
    public UUID createInitialOwner(CreateInitialOwnerCommand command) {
        RoleJpaEntity gerenteRole = roleRepository.findByCodeIgnoreCase(SystemRoles.GERENTE)
                .orElseThrow(() -> new IllegalStateException("Base GERENTE role missing in provisioned schema"));
        UUID ownerId = UUID.randomUUID();
        Instant now = Instant.now();
        UserAccountJpaEntity owner = new UserAccountJpaEntity(
                ownerId,
                command.tenantId(),
                command.tenantSchema(),
                command.email().trim().toLowerCase(Locale.ROOT),
                command.fullName().trim(),
                passwordEncoder.encode(command.rawPassword()),
                gerenteRole.getId(),
                gerenteRole.getCode(),
                UserStatus.ACTIVE,
                command.privacyConsentAcceptedAt(),
                command.privacyPolicyVersion(),
                now);
        userRepository.save(owner);
        authDirectoryPort.registerUser(
                command.tenantId(),
                command.tenantSlug(),
                command.tenantSchema(),
                ownerId,
                owner.getEmail());

        auditLogPort.record(new AuditCommand(
                ownerId,
                gerenteRole.getCode(),
                "TENANT_REGISTERED",
                "TENANT",
                command.tenantId().toString(),
                null,
                command.clientIp(),
                command.userAgent(),
                Map.of("schema", command.tenantSchema(), "ley29733Consent", true)));
        return ownerId;
    }

    @Override
    @Transactional
    public UserSummary createUser(CreateUserCommand command) {
        if (!command.privacyConsentAccepted()) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "privacy-consent-required",
                    "Explicit privacy consent under Ley N° 29733 is required");
        }
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();
        TenantScope scope = TenantContext.requireTenant();

        String normalizedRoleCode;
        try {
            normalizedRoleCode = SystemRoles.normalizeCode(command.roleCode());
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-role-code", ex.getMessage());
        }

        RoleJpaEntity targetRole = roleRepository.findByCodeIgnoreCase(normalizedRoleCode)
                .filter(RoleJpaEntity::isActive)
                .orElseThrow(() -> new DomainException(
                        HttpStatus.BAD_REQUEST,
                        "role-not-found",
                        "Role does not exist or is inactive in this restaurant: " + normalizedRoleCode));

        enforceRoleAssignmentPolicy(actor, targetRole);

        String normalizedEmail = command.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DomainException(HttpStatus.CONFLICT, "user-email-exists",
                    "A user with that email already exists in this tenant");
        }

        UUID userId = UUID.randomUUID();
        Instant now = Instant.now();
        UserAccountJpaEntity entity = new UserAccountJpaEntity(
                userId,
                scope.tenantId(),
                scope.schemaName(),
                normalizedEmail,
                command.fullName().trim(),
                passwordEncoder.encode(command.rawPassword()),
                targetRole.getId(),
                targetRole.getCode(),
                UserStatus.ACTIVE,
                now,
                PRIVACY_POLICY_VERSION,
                now);
        userRepository.save(entity);
        authDirectoryPort.registerUser(
                scope.tenantId(),
                scope.slug(),
                scope.schemaName(),
                userId,
                normalizedEmail);

        if (command.boundDeviceFingerprint() != null && !command.boundDeviceFingerprint().isBlank()) {
            DeviceType targetDeviceType = resolveBoundDeviceType(command.boundDeviceType(), targetRole.getCode());
            deviceRepository.save(new UserDeviceJpaEntity(
                    UUID.randomUUID(),
                    scope.tenantId(),
                    scope.schemaName(),
                    userId,
                    targetDeviceType,
                    command.boundDeviceFingerprint().trim(),
                    now));
        }

        auditLogPort.record(new AuditCommand(
                actor.userId(),
                actor.roleCode(),
                "USER_CREATED",
                "USER",
                userId.toString(),
                actor.deviceFingerprint(),
                command.clientIp(),
                command.userAgent(),
                Map.of("createdRole", targetRole.getCode())));

        return toSummary(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserSummary> listUsers() {
        TenantContext.requireTenant();
        return userRepository.findAll().stream().map(this::toSummary).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserSummary getCurrentUser() {
        TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();
        UserAccountJpaEntity user = userRepository.findById(actor.userId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "user-not-found", "User not found"));
        return toSummary(user);
    }

    @Override
    @Transactional
    public UserSummary updateUserStatus(UpdateUserStatusCommand command) {
        TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();
        if (actor.userId().equals(command.targetUserId()) && command.status() != UserStatus.ACTIVE) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "cannot-disable-self",
                    "You cannot disable or lock your own active account");
        }
        UserAccountJpaEntity target = userRepository.findById(command.targetUserId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "user-not-found", "User not found"));

        if (SystemRoles.GERENTE.equals(target.getRoleCode())) {
            if (!SystemRoles.GERENTE.equals(actor.roleCode())) {
                throw new DomainException(HttpStatus.FORBIDDEN, "forbidden-role-hierarchy",
                        "Only GERENTE can modify another GERENTE account");
            }
            if (command.status() != UserStatus.ACTIVE
                    && userRepository.countByRoleCodeAndStatus(SystemRoles.GERENTE, UserStatus.ACTIVE) <= 1) {
                throw new DomainException(HttpStatus.CONFLICT, "last-gerente-protected",
                        "Cannot deactivate the last active GERENTE of the restaurant");
            }
        }

        target.updateStatus(command.status(), Instant.now());
        authDirectoryPort.updateUserActive(target.getId(), command.status() == UserStatus.ACTIVE);
        auditLogPort.record(new AuditCommand(
                actor.userId(),
                actor.roleCode(),
                "USER_STATUS_CHANGED",
                "USER",
                target.getId().toString(),
                actor.deviceFingerprint(),
                command.clientIp(),
                command.userAgent(),
                Map.of("newStatus", command.status().name())));
        return toSummary(target);
    }

    @Override
    @Transactional
    public void revokeUserSessions(UUID userId, String clientIp, String userAgent) {
        TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();
        UserAccountJpaEntity target = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "user-not-found", "User not found"));
        if (SystemRoles.GERENTE.equals(target.getRoleCode()) && !SystemRoles.GERENTE.equals(actor.roleCode())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "forbidden-role-hierarchy",
                    "Only GERENTE can revoke another GERENTE's sessions");
        }
        target.bumpTokenVersion(Instant.now());
        auditLogPort.record(new AuditCommand(
                actor.userId(),
                actor.roleCode(),
                "USER_SESSIONS_REVOKED",
                "USER",
                target.getId().toString(),
                actor.deviceFingerprint(),
                clientIp,
                userAgent,
                Map.of("tokenVersion", target.getTokenVersion())));
    }

    @Override
    @Transactional
    public DeviceSummary authorizeDevice(AuthorizeDeviceCommand command) {
        TenantScope scope = TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();
        if (command.deviceType() == null || !command.deviceType().isFixedTerminal()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-fixed-device-type",
                    "Only FIXED_CASHIER or FIXED_KDS devices can be bound");
        }
        userRepository.findById(command.targetUserId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "user-not-found", "User not found"));

        String fingerprint = command.deviceFingerprint().trim();
        Instant now = Instant.now();
        UserDeviceJpaEntity device = deviceRepository
                .findByUserIdAndDeviceFingerprint(command.targetUserId(), fingerprint)
                .orElseGet(() -> new UserDeviceJpaEntity(
                        UUID.randomUUID(),
                        scope.tenantId(),
                        scope.schemaName(),
                        command.targetUserId(),
                        command.deviceType(),
                        fingerprint,
                        now));
        device.activate(command.deviceType(), now);
        deviceRepository.save(device);

        auditLogPort.record(new AuditCommand(
                actor.userId(),
                actor.roleCode(),
                "DEVICE_AUTHORIZED",
                "USER_DEVICE",
                device.getId().toString(),
                fingerprint,
                command.clientIp(),
                command.userAgent(),
                Map.of("targetUserId", command.targetUserId().toString(),
                        "deviceType", command.deviceType().name())));

        return new DeviceSummary(
                device.getId(),
                device.getUserId(),
                device.getDeviceType(),
                device.getDeviceFingerprint(),
                device.isActive(),
                device.getLastSeenAt());
    }

    @Override
    @Transactional
    public void revokeDevice(UUID userId, String deviceFingerprint, String clientIp, String userAgent) {
        TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();
        UserDeviceJpaEntity device = deviceRepository
                .findByUserIdAndDeviceFingerprint(userId, deviceFingerprint.trim())
                .orElseThrow(() -> new DomainException(
                        HttpStatus.NOT_FOUND, "device-not-found", "Authorized device not found"));
        device.deactivate();

        auditLogPort.record(new AuditCommand(
                actor.userId(),
                actor.roleCode(),
                "DEVICE_REVOKED",
                "USER_DEVICE",
                device.getId().toString(),
                device.getDeviceFingerprint(),
                clientIp,
                userAgent,
                Map.of("targetUserId", userId.toString())));
    }

    @Override
    @Transactional(readOnly = true)
    public PersonalDataExport exportPersonalData() {
        TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();
        UserAccountJpaEntity user = userRepository.findById(actor.userId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "user-not-found", "User not found"));

        auditLogPort.record(new AuditCommand(
                actor.userId(),
                actor.roleCode(),
                "PERSONAL_DATA_EXPORTED",
                "USER",
                actor.userId().toString(),
                actor.deviceFingerprint(),
                null,
                null,
                Map.of("legalBasis", "Ley 29733")));

        return new PersonalDataExport(
                Instant.now(),
                "Ley N° 29733 - Derecho de Acceso y Portabilidad",
                toSummary(user),
                user.getPrivacyConsentAcceptedAt(),
                user.getPrivacyPolicyVersion());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogSummary> listRecentAuditLogs() {
        TenantContext.requireTenant();
        return auditLogRepository.findTop100ByOrderByOccurredAtDesc().stream()
                .map(this::toAuditSummary)
                .toList();
    }

    private void enforceRoleAssignmentPolicy(AuthenticatedActor actor, RoleJpaEntity targetRole) {
        if (SystemRoles.GERENTE.equals(targetRole.getCode()) && !SystemRoles.GERENTE.equals(actor.roleCode())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "forbidden-role-escalation",
                    "Only GERENTE can provision another GERENTE account");
        }
        List<RolePermissionJpaEntity> targetPermissions = rolePermissionRepository.findAllByRoleId(targetRole.getId());
        for (RolePermissionJpaEntity rp : targetPermissions) {
            Permission perm = Permission.valueOf(rp.getPermissionCode());
            if (!actor.hasPermission(perm)) {
                throw new DomainException(HttpStatus.FORBIDDEN, "forbidden-role-escalation",
                        "Cannot assign role containing permissions you do not possess: " + perm.name());
            }
        }
    }

    private DeviceType resolveBoundDeviceType(DeviceType requestedType, String roleCode) {
        if (requestedType != null) {
            if (!requestedType.isFixedTerminal()) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-fixed-device-type",
                        "Bound device type must be FIXED_CASHIER or FIXED_KDS");
            }
            return requestedType;
        }
        return SystemRoles.CAJERO.equals(roleCode) ? DeviceType.FIXED_CASHIER : DeviceType.FIXED_KDS;
    }

    private UserSummary toSummary(UserAccountJpaEntity entity) {
        return new UserSummary(
                entity.getId(),
                entity.getEmail(),
                entity.getFullName(),
                entity.getRoleCode(),
                entity.getStatus().name(),
                entity.getCreatedAt());
    }

    private AuditLogSummary toAuditSummary(AuditLogJpaEntity entity) {
        return new AuditLogSummary(
                entity.getId(),
                entity.getActorUserId(),
                entity.getActorRole(),
                entity.getAction(),
                entity.getResourceType(),
                entity.getResourceId(),
                entity.getDeviceId(),
                entity.getIpAddress(),
                entity.getOccurredAt());
    }
}
