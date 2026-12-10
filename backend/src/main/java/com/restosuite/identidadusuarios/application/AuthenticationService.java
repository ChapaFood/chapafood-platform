package com.restosuite.identidadusuarios.application;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import com.restosuite.identidadusuarios.domain.port.in.AuthenticateUserUseCase;
import com.restosuite.identidadusuarios.domain.port.out.TokenIssuerPort;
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
import com.restosuite.shared.security.DeviceType;
import com.restosuite.shared.tenancy.SchemaNameValidator;
import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantLookupPort;
import com.restosuite.shared.tenancy.TenantScope;
import com.restosuite.shared.web.DomainException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class AuthenticationService implements AuthenticateUserUseCase {

    private final TenantLookupPort tenantLookupPort;
    private final UserAccountSpringDataRepository userRepository;
    private final RoleSpringDataRepository roleRepository;
    private final RolePermissionSpringDataRepository rolePermissionRepository;
    private final UserDeviceSpringDataRepository deviceRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenIssuerPort tokenIssuerPort;
    private final AuditLogPort auditLogPort;
    private final TransactionTemplate txTemplate;

    public AuthenticationService(
            TenantLookupPort tenantLookupPort,
            UserAccountSpringDataRepository userRepository,
            RoleSpringDataRepository roleRepository,
            RolePermissionSpringDataRepository rolePermissionRepository,
            UserDeviceSpringDataRepository deviceRepository,
            PasswordEncoder passwordEncoder,
            TokenIssuerPort tokenIssuerPort,
            AuditLogPort auditLogPort,
            PlatformTransactionManager transactionManager) {
        this.tenantLookupPort = tenantLookupPort;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.deviceRepository = deviceRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenIssuerPort = tokenIssuerPort;
        this.auditLogPort = auditLogPort;
        this.txTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public LoginResult login(LoginCommand command) {
        if (command.deviceType() == null) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "device-type-required",
                    "deviceType is required");
        }
        String slug = resolveSlug(command.tenantSlugFromRequest(), command.tenantSlugFromBody());
        TenantScope scope = tenantLookupPort.findActiveBySlug(slug)
                .orElseThrow(() -> new DomainException(
                        HttpStatus.UNAUTHORIZED, "invalid-credentials", "Invalid credentials"));

        DeviceType deviceType = command.deviceType();
        String fingerprint = normalizeFingerprint(command.deviceFingerprint());
        if (deviceType.isFixedTerminal() && fingerprint == null) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "device-fingerprint-required",
                    "Fixed terminal login requires a pre-authorized deviceFingerprint");
        }
        String effectiveFingerprint = deviceType.isFixedTerminal() ? fingerprint : null;

        String normalizedEmail = command.email().trim().toLowerCase(Locale.ROOT);
        return TenantContext.runInTenant(scope, () -> txTemplate.execute(status -> {
            UserAccountJpaEntity user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                    .orElseThrow(() -> invalidCredentialsException(command, null));

            if (user.getStatus() != UserStatus.ACTIVE
                    || !passwordEncoder.matches(command.rawPassword(), user.getPasswordHash())) {
                throw invalidCredentialsException(command, user);
            }

            RoleJpaEntity role = roleRepository.findById(user.getRoleId())
                    .filter(RoleJpaEntity::isActive)
                    .orElseThrow(() -> invalidCredentialsException(command, user));

            if (deviceType.isFixedTerminal()) {
                verifyPreAuthorizedDevice(command, user, deviceType, effectiveFingerprint);
            }

            List<String> permissions = rolePermissionRepository.findAllByRoleId(role.getId()).stream()
                    .map(RolePermissionJpaEntity::getPermissionCode)
                    .sorted()
                    .toList();

            TokenIssuerPort.IssuedToken issued = tokenIssuerPort.issueToken(
                    new TokenIssuerPort.TokenIssueCommand(
                            user.getId(),
                            user.getEmail(),
                            user.getFullName(),
                            role.getCode(),
                            permissions,
                            role.isAdministrative(),
                            user.getTokenVersion(),
                            scope.tenantId(),
                            scope.slug(),
                            scope.schemaName(),
                            deviceType,
                            effectiveFingerprint));

            auditLogPort.record(new AuditCommand(
                    user.getId(),
                    role.getCode(),
                    "LOGIN_SUCCESS",
                    "SESSION",
                    user.getId().toString(),
                    effectiveFingerprint,
                    command.clientIp(),
                    command.userAgent(),
                    Map.of("deviceType", deviceType.name(), "tokenVersion", user.getTokenVersion())));

            return new LoginResult(
                    issued.accessToken(),
                    "Bearer",
                    issued.expiresInSeconds(),
                    scope.tenantId(),
                    scope.slug(),
                    role.getCode(),
                    permissions);
        }));
    }

    private void verifyPreAuthorizedDevice(
            LoginCommand command,
            UserAccountJpaEntity user,
            DeviceType deviceType,
            String fingerprint) {
        UserDeviceJpaEntity matched = deviceRepository
                .findByUserIdAndDeviceFingerprint(user.getId(), fingerprint)
                .filter(d -> d.isActive() && d.getDeviceType() == deviceType)
                .orElseThrow(() -> {
                    auditLogPort.record(new AuditCommand(
                            user.getId(),
                            user.getRoleCode(),
                            "LOGIN_FAILED",
                            "SESSION",
                            user.getId().toString(),
                            fingerprint,
                            command.clientIp(),
                            command.userAgent(),
                            Map.of("reason", "unrecognized_device_fingerprint", "deviceType", deviceType.name())));
                    return new DomainException(
                            HttpStatus.FORBIDDEN,
                            "unrecognized-device-fingerprint",
                            "Device fingerprint is not authorized for this fixed terminal");
                });
        matched.touch(Instant.now());
    }

    private DomainException invalidCredentialsException(LoginCommand command, UserAccountJpaEntity user) {
        auditLogPort.record(new AuditCommand(
                user != null ? user.getId() : null,
                user != null ? user.getRoleCode() : null,
                "LOGIN_FAILED",
                "SESSION",
                user != null ? user.getId().toString() : "unknown",
                normalizeFingerprint(command.deviceFingerprint()),
                command.clientIp(),
                command.userAgent(),
                Map.of("reason", "invalid_credentials")));
        return new DomainException(HttpStatus.UNAUTHORIZED, "invalid-credentials", "Invalid credentials");
    }

    private String resolveSlug(String fromRequest, String fromBody) {
        String normalizedRequest = fromRequest != null && !fromRequest.isBlank()
                ? normalizeSafe(fromRequest) : null;
        String normalizedBody = fromBody != null && !fromBody.isBlank()
                ? normalizeSafe(fromBody) : null;

        if (normalizedRequest != null && normalizedBody != null && !normalizedRequest.equals(normalizedBody)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "tenant-mismatch",
                    "Tenant slug in request does not match host/header");
        }
        String resolved = normalizedRequest != null ? normalizedRequest : normalizedBody;
        if (resolved == null) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "tenant-required",
                    "Tenant slug, X-Tenant-Slug header, or subdomain is required");
        }
        return resolved;
    }

    private String normalizeSafe(String rawSlug) {
        try {
            return SchemaNameValidator.normalizeSlug(rawSlug);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-tenant-slug", ex.getMessage());
        }
    }

    private String normalizeFingerprint(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }
}
