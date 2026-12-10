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
@Table(name = "user_devices")
public class UserDeviceJpaEntity {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "tenant_schema", nullable = false, length = 64)
    private String tenantSchema;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "device_type", nullable = false, length = 30)
    private DeviceType deviceType;

    @Column(name = "device_fingerprint", nullable = false, length = 128)
    private String deviceFingerprint;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserDeviceJpaEntity() {
    }

    public UserDeviceJpaEntity(
            UUID id,
            UUID tenantId,
            String tenantSchema,
            UUID userId,
            DeviceType deviceType,
            String deviceFingerprint,
            Instant now) {
        this.id = id;
        this.tenantId = tenantId;
        this.tenantSchema = tenantSchema;
        this.userId = userId;
        this.deviceType = deviceType;
        this.deviceFingerprint = deviceFingerprint;
        this.active = true;
        this.lastSeenAt = now;
        this.createdAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public DeviceType getDeviceType() {
        return deviceType;
    }

    public String getDeviceFingerprint() {
        return deviceFingerprint;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void touch(Instant now) {
        this.lastSeenAt = now;
    }

    public void activate(DeviceType type, Instant now) {
        this.deviceType = type;
        this.active = true;
        this.lastSeenAt = now;
    }

    public void deactivate() {
        this.active = false;
    }
}
