package com.restosuite.tenants.infrastructure.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterTenantHttpRequest(
        @NotBlank
        @Pattern(regexp = "^[a-z0-9][a-z0-9-]{2,40}$", message = "Slug must use lowercase letters, digits or hyphens")
        String slug,

        @NotBlank
        @Size(min = 3, max = 150)
        String businessName,

        @NotBlank
        @Pattern(regexp = "^(10|15|17|20)\\d{9}$", message = "RUC must be a valid 11-digit Peruvian RUC")
        String ruc,

        @NotBlank
        @Size(min = 3, max = 120)
        String ownerFullName,

        @NotBlank
        @Email
        @Size(max = 160)
        String ownerEmail,

        @NotBlank
        @Size(min = 12, max = 72, message = "Password must be between 12 and 72 characters")
        String ownerPassword,

        boolean privacyConsentAccepted) {
}
