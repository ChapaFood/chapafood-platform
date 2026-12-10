package com.restosuite.identidadusuarios.domain.port.in;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import com.restosuite.shared.security.DeviceType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ManageUsersUseCase {

    UserSummary createUser(CreateUserCommand command);

    List<UserSummary> listUsers();

    UserSummary getCurrentUser();

    UserSummary updateUserStatus(UpdateUserStatusCommand command);

    void revokeUserSessions(UUID userId, String clientIp, String userAgent);

    DeviceSummary authorizeDevice(AuthorizeDeviceCommand command);

    void revokeDevice(UUID userId, String deviceFingerprint, String clientIp, String userAgent);

    PersonalDataExport exportPersonalData();

    List<AuditLogSummary> listRecentAuditLogs();

    record CreateUserCommand(
            String fullName,
            String email,
            String rawPassword,
            String roleCode,
            DeviceType boundDeviceType,
            String boundDeviceFingerprint,
            boolean privacyConsentAccepted,
            String clientIp,
            String userAgent) {
    }

    record UpdateUserStatusCommand(
            UUID targetUserId,
            UserStatus status,
            String clientIp,
            String userAgent) {
    }

    record AuthorizeDeviceCommand(
            UUID targetUserId,
            DeviceType deviceType,
            String deviceFingerprint,
            String clientIp,
            String userAgent) {
    }

    record UserSummary(
            UUID id,
            String email,
            String fullName,
            String roleCode,
            String status,
            Instant createdAt) {
    }

    record DeviceSummary(
            UUID id,
            UUID userId,
            DeviceType deviceType,
            String deviceFingerprint,
            boolean active,
            Instant lastSeenAt) {
    }

    record PersonalDataExport(
            Instant exportedAt,
            String legalBasis,
            UserSummary user,
            Instant consentAcceptedAt,
            String privacyPolicyVersion) {
    }

    record AuditLogSummary(
            UUID id,
            UUID actorUserId,
            String actorRole,
            String action,
            String resourceType,
            String resourceId,
            String deviceId,
            String ipAddress,
            Instant occurredAt) {
    }
}
