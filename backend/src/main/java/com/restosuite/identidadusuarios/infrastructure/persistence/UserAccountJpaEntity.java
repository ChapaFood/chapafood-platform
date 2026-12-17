package com.restosuite.identidadusuarios.infrastructure.persistence;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "users")
public class UserAccountJpaEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "tenant_schema", nullable = false, length = 64)
    private String tenantSchema;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "password_hash", nullable = false, length = 120)
    private String passwordHash;

    @Column(name = "role_id", nullable = false)
    private UUID roleId;

    @Column(name = "role", nullable = false, length = 40)
    private String roleCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status;

    @Column(name = "token_version", nullable = false)
    private long tokenVersion;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "privacy_consent_accepted_at", nullable = false)
    private Instant privacyConsentAcceptedAt;

    @Column(name = "privacy_policy_version", nullable = false, length = 20)
    private String privacyPolicyVersion;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserAccountJpaEntity() {
    }

    public UserAccountJpaEntity(
            UUID id,
            UUID tenantId,
            String tenantSchema,
            String email,
            String fullName,
            String passwordHash,
            UUID roleId,
            String roleCode,
            UserStatus status,
            Instant privacyConsentAcceptedAt,
            String privacyPolicyVersion,
            Instant now) {
        this.id = id;
        this.tenantId = tenantId;
        this.tenantSchema = tenantSchema;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.roleId = roleId;
        this.roleCode = roleCode;
        this.status = status;
        this.tokenVersion = 1L;
        this.failedLoginAttempts = 0;
        this.privacyConsentAcceptedAt = privacyConsentAcceptedAt;
        this.privacyPolicyVersion = privacyPolicyVersion;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public String getTenantSchema() {
        return tenantSchema;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public UUID getRoleId() {
        return roleId;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public UserStatus getStatus() {
        return status;
    }

    public long getTokenVersion() {
        return tokenVersion;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public Instant getPrivacyConsentAcceptedAt() {
        return privacyConsentAcceptedAt;
    }

    public String getPrivacyPolicyVersion() {
        return privacyPolicyVersion;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public boolean recordFailedLogin(Instant now, int maxAttempts, long lockoutMinutes) {
        this.failedLoginAttempts++;
        this.updatedAt = now;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.lockedUntil = now.plus(lockoutMinutes, ChronoUnit.MINUTES);
            return true;
        }
        return false;
    }

    public void resetLoginFailures(Instant now) {
        if (this.failedLoginAttempts != 0 || this.lockedUntil != null) {
            this.failedLoginAttempts = 0;
            this.lockedUntil = null;
            this.updatedAt = now;
        }
    }

    public void updateStatus(UserStatus newStatus, Instant now) {
        this.status = newStatus;
        if (newStatus != UserStatus.ACTIVE) {
            this.tokenVersion++;
        } else {
            this.failedLoginAttempts = 0;
            this.lockedUntil = null;
        }
        this.updatedAt = now;
    }

    public void bumpTokenVersion(Instant now) {
        this.tokenVersion++;
        this.updatedAt = now;
    }
}
