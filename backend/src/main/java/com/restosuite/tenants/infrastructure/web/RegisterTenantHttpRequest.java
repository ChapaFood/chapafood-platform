package com.restosuite.tenants.infrastructure.web;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterTenantHttpRequest(
        @NotBlank
        @Pattern(regexp = "^[a-z0-9][a-z0-9-]{2,40}$", message = "Slug must use lowercase letters, digits or hyphens")
        @Schema(example = "la-mar-miraflores", requiredMode = RequiredMode.REQUIRED)
        String slug,

        @NotBlank
        @Size(min = 3, max = 150)
        @Schema(example = "Restaurante La Mar S.A.C.", requiredMode = RequiredMode.REQUIRED)
        String businessName,

        @NotBlank
        @Pattern(regexp = "^(10|15|17|20)\\d{9}$", message = "RUC must be a valid 11-digit Peruvian RUC")
        @Schema(example = "20601234565", requiredMode = RequiredMode.REQUIRED)
        String ruc,

        @NotBlank
        @Size(min = 3, max = 120)
        @Schema(example = "María Elena Quispe", requiredMode = RequiredMode.REQUIRED)
        String ownerFullName,

        @NotBlank
        @Email
        @Size(max = 160)
        @Schema(example = "gerencia@lamar.pe", requiredMode = RequiredMode.REQUIRED)
        String ownerEmail,

        @NotBlank
        @Size(min = 12, max = 72, message = "Password must be between 12 and 72 characters")
        @Schema(example = "LaMarStrongPassword#2026", requiredMode = RequiredMode.REQUIRED)
        String ownerPassword,

        @AssertTrue(message = "Explicit privacy consent under Ley N° 29733 is required")
        @Schema(
                description = "Aceptación explícita de política de datos personales (Ley N° 29733)",
                example = "true",
                requiredMode = RequiredMode.REQUIRED)
        boolean privacyConsentAccepted) {
}
