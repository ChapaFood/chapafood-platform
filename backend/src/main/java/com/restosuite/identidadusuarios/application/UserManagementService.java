package com.restosuite.identidadusuarios.application;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import com.restosuite.identidadusuarios.domain.port.in.ManageUsersUseCase;
import com.restosuite.identidadusuarios.infrastructure.persistence.AuditLogJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.AuditLogSpringDataRepository;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserAccountJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserAccountSpringDataRepository;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserDeviceJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.UserDeviceSpringDataRepository;
import com.restosuite.shared.audit.AuditCommand;
import com.restosuite.shared.audit.AuditLogPort;
import com.restosuite.shared.security.AuthenticatedActor;
import com.restosuite.shared.security.CurrentActorResolver;
import com.restosuite.shared.security.DeviceType;
import com.restosuite.shared.security.Role;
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
    private final UserDeviceSpringDataRepository deviceRepository;
    private final AuditLogSpringDataRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogPort auditLogPort;
    private final CurrentActorResolver currentActorResolver;

    public UserManagementService(
            UserAccountSpringDataRepository userRepository,
            UserDeviceSpringDataRepository deviceRepository,
            AuditLogSpringDataRepository auditLogRepository,
            PasswordEncoder passwordEncoder,
            AuditLogPort auditLogPort,
            CurrentActorResolver currentActorResolver) {
        this.userRepository = userRepository;
        this.deviceRepository = deviceRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogPort = auditLogPort;
        this.currentActorResolver = currentActorResolver;
    }

    @Override
    @Transactional
    public UUID createInitialOwner(CreateInitialOwnerCommand command) {
        UUID ownerId = UUID.randomUUID();
        Instant now = Instant.now();
        UserAccountJpaEntity owner = new UserAccountJpaEntity(
                ownerId,
                command.tenantId(),
                command.tenantSchema(),
                command.email().trim().toLowerCase(Locale.ROOT),
                command.fullName().trim(),
                passwordEncoder.encode(command.rawPassword()),
                Role.OWNER,
                UserStatus.ACTIVE,
                command.privacyConsentAcceptedAt(),
                command.privacyPolicyVersion(),
                now);
        userRepository.save(owner);

        auditLogPort.record(new AuditCommand(
                ownerId,
                Role.OWNER,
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

        if (!actor.role().isAdministrative()) {
            throw new DomainException(HttpStatus.FORBIDDEN, "forbidden", "Only OWNER or MANAGER can create users");
        }
        if (actor.role() == Role.MANAGER && command.role() == Role.OWNER) {
            throw new DomainException(HttpStatus.FORBIDDEN, "forbidden-role-escalation",
                    "MANAGER cannot provision an OWNER account");
        }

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
                command.role(),
                UserStatus.ACTIVE,
                now,
                PRIVACY_POLICY_VERSION,
                now);
        userRepository.save(entity);

        if (command.boundDeviceFingerprint() != null && !command.boundDeviceFingerprint().isBlank()) {
            DeviceType targetDeviceType = command.role() == Role.CASHIER
                    ? DeviceType.FIXED_CASHIER
                    : DeviceType.FIXED_KDS;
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
                actor.role(),
                "USER_CREATED",
                "USER",
                userId.toString(),
                actor.deviceFingerprint(),
                command.clientIp(),
                command.userAgent(),
                Map.of("createdRole", command.role().name())));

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
    @Transactional(readOnly = true)
    public PersonalDataExport exportPersonalData() {
        TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();
        UserAccountJpaEntity user = userRepository.findById(actor.userId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "user-not-found", "User not found"));

        auditLogPort.record(new AuditCommand(
                actor.userId(),
                actor.role(),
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

    private UserSummary toSummary(UserAccountJpaEntity entity) {
        return new UserSummary(
                entity.getId(),
                entity.getEmail(),
                entity.getFullName(),
                entity.getRole(),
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
