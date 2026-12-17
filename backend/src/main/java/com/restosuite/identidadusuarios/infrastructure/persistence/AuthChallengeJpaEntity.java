package com.restosuite.identidadusuarios.infrastructure.persistence;

import com.restosuite.shared.security.DeviceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "master", name = "auth_challenges")
public class AuthChallengeJpaEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "tenant_slug", nullable = false, length = 45)
    private String tenantSlug;

    @Column(name = "tenant_schema", nullable = false, length = 64)
    private String tenantSchema;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(name = "code_hash", nullable = false, length = 128)
    private String codeHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "device_type", nullable = false, length = 30)
    private DeviceType deviceType;

    @Column(name = "device_fingerprint", length = 128)
    private String deviceFingerprint;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AuthChallengeJpaEntity() {
    }

    public AuthChallengeJpaEntity(
            UUID id,
            UUID tenantId,
            String tenantSlug,
            String tenantSchema,
            UUID userId,
            String email,
            String codeHash,
            DeviceType deviceType,
            String deviceFingerprint,
            int maxAttempts,
            Instant expiresAt,
            Instant createdAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.tenantSlug = tenantSlug;
        this.tenantSchema = tenantSchema;
        this.userId = userId;
        this.email = email;
        this.codeHash = codeHash;
        this.deviceType = deviceType;
        this.deviceFingerprint = deviceFingerprint;
        this.attempts = 0;
        this.maxAttempts = maxAttempts;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public String getTenantSlug() {
        return tenantSlug;
    }

    public String getTenantSchema() {
        return tenantSchema;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public DeviceType getDeviceType() {
        return deviceType;
    }

    public String getDeviceFingerprint() {
        return deviceFingerprint;
    }

    public int getAttempts() {
        return attempts;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getConsumedAt() {
        return consumedAt;
    }

    public int incrementAttempts() {
        this.attempts++;
        return this.attempts;
    }

    public void consume(Instant now) {
        this.consumedAt = now;
    }
}
