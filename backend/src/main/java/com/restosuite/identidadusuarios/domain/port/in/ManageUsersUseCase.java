package com.restosuite.identidadusuarios.domain.port.in;

import com.restosuite.shared.security.Role;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ManageUsersUseCase {

    UserSummary createUser(CreateUserCommand command);

    List<UserSummary> listUsers();

    UserSummary getCurrentUser();

    PersonalDataExport exportPersonalData();

    List<AuditLogSummary> listRecentAuditLogs();

    record CreateUserCommand(
            String fullName,
            String email,
            String rawPassword,
            Role role,
            String boundDeviceFingerprint,
            boolean privacyConsentAccepted,
            String clientIp,
            String userAgent) {
    }

    record UserSummary(
            UUID id,
            String email,
            String fullName,
            Role role,
            String status,
            Instant createdAt) {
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
