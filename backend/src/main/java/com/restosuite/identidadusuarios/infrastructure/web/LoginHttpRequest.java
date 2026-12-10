package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.shared.security.DeviceType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginHttpRequest(
        String tenantSlug,

        @NotBlank
        @Email
        String email,

        @NotBlank
        String password,

        DeviceType deviceType,

        @Size(max = 128)
        String deviceFingerprint) {
}
