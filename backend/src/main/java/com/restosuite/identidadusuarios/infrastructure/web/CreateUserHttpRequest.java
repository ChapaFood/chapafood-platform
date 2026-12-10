package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.shared.security.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserHttpRequest(
        @NotBlank
        @Size(min = 3, max = 120)
        String fullName,

        @NotBlank
        @Email
        @Size(max = 160)
        String email,

        @NotBlank
        @Size(min = 12, max = 72)
        String password,

        @NotNull
        Role role,

        @Size(max = 128)
        String boundDeviceFingerprint,

        boolean privacyConsentAccepted) {
}
