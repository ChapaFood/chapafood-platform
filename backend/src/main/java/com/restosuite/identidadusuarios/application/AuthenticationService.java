package com.restosuite.identidadusuarios.application;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import com.restosuite.identidadusuarios.domain.port.in.AuthenticateUserUseCase;
import com.restosuite.identidadusuarios.domain.port.out.EmailSenderPort;
import com.restosuite.identidadusuarios.domain.port.out.TokenIssuerPort;
import com.restosuite.identidadusuarios.infrastructure.persistence.AuthChallengeJpaEntity;
import com.restosuite.identidadusuarios.infrastructure.persistence.AuthChallengeSpringDataRepository;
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
import com.restosuite.shared.security.OtpProperties;
import com.restosuite.shared.security.SystemRoles;
import com.restosuite.shared.tenancy.AuthDirectoryPort;
import com.restosuite.shared.tenancy.SchemaNameValidator;
import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantScope;
import com.restosuite.shared.web.DomainException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class AuthenticationService implements AuthenticateUserUseCase {

    private final AuthDirectoryPort authDirectoryPort;
    private final AuthChallengeSpringDataRepository challengeRepository;
    private final UserAccountSpringDataRepository userRepository;
    private final RoleSpringDataRepository roleRepository;
    private final RolePermissionSpringDataRepository rolePermissionRepository;
    private final UserDeviceSpringDataRepository deviceRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenIssuerPort tokenIssuerPort;
    private final EmailSenderPort emailSenderPort;
    private final OtpCryptoService otpCryptoService;
    private final OtpProperties otpProperties;
    private final AuditLogPort auditLogPort;
    private final CurrentActorResolver currentActorResolver;
    private final TransactionTemplate txTemplate;
    private final TransactionTemplate masterRequiresNewTx;
    private final String dummyBcryptHash;

    public AuthenticationService(
            AuthDirectoryPort authDirectoryPort,
            AuthChallengeSpringDataRepository challengeRepository,
            UserAccountSpringDataRepository userRepository,
            RoleSpringDataRepository roleRepository,
            RolePermissionSpringDataRepository rolePermissionRepository,
            UserDeviceSpringDataRepository deviceRepository,
            PasswordEncoder passwordEncoder,
            TokenIssuerPort tokenIssuerPort,
            EmailSenderPort emailSenderPort,
            OtpCryptoService otpCryptoService,
            OtpProperties otpProperties,
            AuditLogPort auditLogPort,
            CurrentActorResolver currentActorResolver,
            PlatformTransactionManager transactionManager) {
        this.authDirectoryPort = authDirectoryPort;
        this.challengeRepository = challengeRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.deviceRepository = deviceRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenIssuerPort = tokenIssuerPort;
        this.emailSenderPort = emailSenderPort;
        this.otpCryptoService = otpCryptoService;
        this.otpProperties = otpProperties;
        this.auditLogPort = auditLogPort;
        this.currentActorResolver = currentActorResolver;
        this.txTemplate = new TransactionTemplate(transactionManager);
        this.masterRequiresNewTx = new TransactionTemplate(transactionManager);
        this.masterRequiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.dummyBcryptHash = passwordEncoder.encode("ChapaFood-Constant-Time-Dummy-Secret!");
    }

    @Override
    public ChallengeResult initiateLogin(LoginCommand command) {
        String normalizedEmail = command.email().trim().toLowerCase(Locale.ROOT);
        DeviceType deviceType = command.deviceType() != null ? command.deviceType() : DeviceType.WEB_ADMIN;
        String fingerprint = normalizeFingerprint(command.deviceFingerprint());

        Optional<AuthDirectoryPort.DirectoryEntry> directoryOpt = authDirectoryPort.findActiveByEmail(normalizedEmail);
        if (directoryOpt.isEmpty()) {
            passwordEncoder.matches(command.rawPassword(), dummyBcryptHash);
            throw invalidCredentials();
        }

        AuthDirectoryPort.DirectoryEntry directory = directoryOpt.get();
        if (command.tenantSlugHeader() != null && !command.tenantSlugHeader().isBlank()) {
            String requestedSlug = normalizeSlugSafe(command.tenantSlugHeader());
            if (!requestedSlug.equals(directory.tenantSlug())) {
                passwordEncoder.matches(command.rawPassword(), dummyBcryptHash);
                throw invalidCredentials();
            }
        }

        if (deviceType.isFixedTerminal() && fingerprint == null) {
            passwordEncoder.matches(command.rawPassword(), dummyBcryptHash);
            throw invalidCredentials();
        }
        String effectiveFingerprint = deviceType.isFixedTerminal() ? fingerprint : null;
        TenantScope scope = new TenantScope(directory.tenantId(), directory.tenantSlug(), directory.schemaName());

        UserAccountJpaEntity authenticatedUser = TenantContext.runInTenant(scope, () -> txTemplate.execute(status -> {
            Instant now = Instant.now();
            Optional<UserAccountJpaEntity> userOpt = userRepository.findById(directory.userId());
            if (userOpt.isEmpty()) {
                passwordEncoder.matches(command.rawPassword(), dummyBcryptHash);
                return null;
            }
            UserAccountJpaEntity user = userOpt.get();
            if (user.getStatus() != UserStatus.ACTIVE || user.isLocked(now)) {
                passwordEncoder.matches(command.rawPassword(), dummyBcryptHash);
                if (user.isLocked(now)) {
                    recordAudit(user, "LOGIN_BLOCKED_LOCKOUT", effectiveFingerprint, command,
                            Map.of("lockedUntil", user.getLockedUntil().toString()));
                }
                return null;
            }

            if (!passwordEncoder.matches(command.rawPassword(), user.getPasswordHash())) {
                boolean lockedNow = user.recordFailedLogin(
                        now, otpProperties.maxFailedLoginAttempts(), otpProperties.lockoutMinutes());
                userRepository.save(user);
                recordAudit(user, lockedNow ? "ACCOUNT_LOCKED" : "LOGIN_FAILED", effectiveFingerprint, command,
                        Map.of("failedAttempts", user.getFailedLoginAttempts()));
                return null;
            }

            if (deviceType.isFixedTerminal() && !isDeviceAuthorized(user, deviceType, effectiveFingerprint, now)) {
                recordAudit(user, "LOGIN_FAILED", effectiveFingerprint, command,
                        Map.of("reason", "unrecognized_device_fingerprint", "deviceType", deviceType.name()));
                return null;
            }

            user.resetLoginFailures(now);
            userRepository.save(user);
            return user;
        }));
        if (authenticatedUser == null) {
            throw invalidCredentials();
        }

        UUID challengeId = UUID.randomUUID();
        String code = otpCryptoService.generateSixDigitCode();
        String codeHash = otpCryptoService.hashCode(challengeId, code);
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(otpProperties.ttlSeconds());

        TenantContext.runInMaster(() -> masterRequiresNewTx.executeWithoutResult(status -> {
            challengeRepository.invalidateOpenChallengesForUser(authenticatedUser.getId(), now);
            challengeRepository.save(new AuthChallengeJpaEntity(
                    challengeId,
                    scope.tenantId(),
                    scope.slug(),
                    scope.schemaName(),
                    authenticatedUser.getId(),
                    authenticatedUser.getEmail(),
                    codeHash,
                    deviceType,
                    effectiveFingerprint,
                    otpProperties.maxAttempts(),
                    expiresAt,
                    now));
        }));

        emailSenderPort.sendLoginVerificationCode(
                authenticatedUser.getEmail(),
                authenticatedUser.getFullName(),
                directory.businessName(),
                code,
                Math.max(1L, otpProperties.ttlSeconds() / 60L));

        TenantContext.runInTenant(scope, () -> recordAudit(
                authenticatedUser, "LOGIN_CHALLENGE_ISSUED", effectiveFingerprint, command,
                Map.of("deviceType", deviceType.name())));

        return new ChallengeResult(
                true,
                challengeId,
                otpCryptoService.maskEmail(authenticatedUser.getEmail()),
                otpProperties.ttlSeconds());
    }

    @Override
    public VerifyLoginResult verifyCode(VerifyCodeCommand command) {
        if (command.challengeId() == null || command.code() == null || command.code().isBlank()) {
            throw invalidVerificationCode();
        }
        Instant now = Instant.now();

        AuthChallengeJpaEntity challenge = TenantContext.runInMaster(() -> masterRequiresNewTx.execute(status -> {
            Optional<AuthChallengeJpaEntity> entityOpt =
                    challengeRepository.findByIdAndConsumedAtIsNull(command.challengeId());
            if (entityOpt.isEmpty()) {
                return null;
            }
            AuthChallengeJpaEntity entity = entityOpt.get();

            if (!entity.getExpiresAt().isAfter(now)) {
                entity.consume(now);
                challengeRepository.save(entity);
                return null;
            }

            int attempts = entity.incrementAttempts();
            if (attempts > entity.getMaxAttempts()) {
                entity.consume(now);
                challengeRepository.save(entity);
                return null;
            }

            boolean valid = otpCryptoService.verifyCode(entity.getId(), command.code(), entity.getCodeHash());
            if (!valid) {
                if (attempts >= entity.getMaxAttempts()) {
                    entity.consume(now);
                }
                challengeRepository.save(entity);
                return null;
            }

            entity.consume(now);
            return challengeRepository.save(entity);
        }));
        if (challenge == null) {
            throw invalidVerificationCode();
        }

        Optional<AuthDirectoryPort.DirectoryEntry> dirOpt =
                authDirectoryPort.findActiveByUserId(challenge.getUserId());
        if (dirOpt.isEmpty()) {
            throw invalidVerificationCode();
        }
        AuthDirectoryPort.DirectoryEntry directory = dirOpt.get();
        TenantScope scope = new TenantScope(challenge.getTenantId(), challenge.getTenantSlug(),
                challenge.getTenantSchema());

        return TenantContext.runInTenant(scope, () -> txTemplate.execute(status -> {
            UserAccountJpaEntity user = userRepository.findById(challenge.getUserId())
                    .orElseThrow(this::invalidVerificationCode);
            if (user.getStatus() != UserStatus.ACTIVE || user.isLocked(now)) {
                throw invalidVerificationCode();
            }

            RoleJpaEntity role = roleRepository.findById(user.getRoleId())
                    .filter(RoleJpaEntity::isActive)
                    .orElseThrow(this::invalidVerificationCode);

            if (challenge.getDeviceType().isFixedTerminal() && !isDeviceAuthorized(
                    user, challenge.getDeviceType(), challenge.getDeviceFingerprint(), now)) {
                throw invalidVerificationCode();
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
                            challenge.getDeviceType(),
                            challenge.getDeviceFingerprint()));

            auditLogPort.record(new AuditCommand(
                    user.getId(),
                    role.getCode(),
                    "LOGIN_SUCCESS",
                    "SESSION",
                    user.getId().toString(),
                    challenge.getDeviceFingerprint(),
                    command.clientIp(),
                    command.userAgent(),
                    Map.of("deviceType", challenge.getDeviceType().name(),
                            "tokenVersion", user.getTokenVersion(),
                            "mfa", "EMAIL_OTP")));

            return new VerifyLoginResult(
                    issued.accessToken(),
                    "Bearer",
                    issued.expiresInSeconds(),
                    scope.tenantId(),
                    scope.slug(),
                    directory.businessName(),
                    role.getCode(),
                    permissions,
                    resolveLandingPath(scope.slug(), role.getCode()));
        }));
    }

    @Override
    public void logout(String clientIp, String userAgent) {
        TenantScope scope = TenantContext.requireTenant();
        AuthenticatedActor actor = currentActorResolver.requireCurrentActor();
        TenantContext.runInTenant(scope, () -> txTemplate.executeWithoutResult(status -> {
            userRepository.findById(actor.userId()).ifPresent(user -> {
                user.bumpTokenVersion(Instant.now());
                userRepository.save(user);
                auditLogPort.record(new AuditCommand(
                        user.getId(),
                        user.getRoleCode(),
                        "LOGOUT",
                        "SESSION",
                        user.getId().toString(),
                        actor.deviceFingerprint(),
                        clientIp,
                        userAgent,
                        Map.of("tokenVersion", user.getTokenVersion())));
            });
        }));
    }

    private boolean isDeviceAuthorized(
            UserAccountJpaEntity user,
            DeviceType deviceType,
            String fingerprint,
            Instant now) {
        if (fingerprint == null) {
            return false;
        }
        Optional<UserDeviceJpaEntity> matchedOpt = deviceRepository
                .findByUserIdAndDeviceFingerprint(user.getId(), fingerprint)
                .filter(d -> d.isActive() && d.getDeviceType() == deviceType);
        if (matchedOpt.isEmpty()) {
            return false;
        }
        matchedOpt.get().touch(now);
        return true;
    }

    private void recordAudit(
            UserAccountJpaEntity user,
            String action,
            String fingerprint,
            LoginCommand command,
            Map<String, Object> metadata) {
        auditLogPort.record(new AuditCommand(
                user.getId(),
                user.getRoleCode(),
                action,
                "SESSION",
                user.getId().toString(),
                fingerprint,
                command.clientIp(),
                command.userAgent(),
                metadata));
    }

    private String resolveLandingPath(String tenantSlug, String roleCode) {
        return switch (roleCode) {
            case SystemRoles.GERENTE -> "/r/" + tenantSlug + "/gerencia";
            case SystemRoles.ADMINISTRADOR -> "/r/" + tenantSlug + "/admin";
            case SystemRoles.CAJERO -> "/r/" + tenantSlug + "/caja";
            case SystemRoles.MOZO -> "/r/" + tenantSlug + "/salon";
            default -> "/r/" + tenantSlug + "/panel";
        };
    }

    private DomainException invalidCredentials() {
        return new DomainException(HttpStatus.UNAUTHORIZED, "invalid-credentials", "Invalid credentials");
    }

    private DomainException invalidVerificationCode() {
        return new DomainException(
                HttpStatus.UNAUTHORIZED,
                "invalid-verification-code",
                "Verification code is invalid or expired");
    }

    private String normalizeSlugSafe(String rawSlug) {
        try {
            return SchemaNameValidator.normalizeSlug(rawSlug);
        } catch (IllegalArgumentException ex) {
            throw invalidCredentials();
        }
    }

    private String normalizeFingerprint(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }
}
