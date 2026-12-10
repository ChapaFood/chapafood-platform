package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.shared.security.DeviceType;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserHttpRequest(
        @NotBlank
        @Size(min = 3, max = 120)
        @Schema(example = "Carlos Mesero", requiredMode = RequiredMode.REQUIRED)
        String fullName,

        @NotBlank
        @Email
        @Size(max = 160)
        @Schema(example = "mozo@elpuerto.pe", requiredMode = RequiredMode.REQUIRED)
        String email,

        @NotBlank
        @Size(min = 12, max = 72)
        @Schema(example = "MozoStrongPassword#2026", requiredMode = RequiredMode.REQUIRED)
        String password,

        @NotBlank
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_-]{1,39}$")
        @Schema(
                description = "Código de rol en el restaurante (GERENTE, ADMINISTRADOR, CAJERO, MOZO o personalizado)",
                example = "MOZO",
                requiredMode = RequiredMode.REQUIRED)
        String roleCode,

        @Schema(
                description = "Tipo de terminal fijo si se preautoriza dispositivo (FIXED_CASHIER o FIXED_KDS)",
                nullable = true,
                requiredMode = RequiredMode.NOT_REQUIRED)
        DeviceType boundDeviceType,

        @Size(max = 128)
        @Schema(
                description = "Huella del dispositivo fijo preautorizado (omitir o enviar vacío si no aplica)",
                nullable = true,
                example = "",
                requiredMode = RequiredMode.NOT_REQUIRED)
        String boundDeviceFingerprint,

        @AssertTrue(message = "Explicit privacy consent under Ley N° 29733 is required")
        @Schema(
                description = "Aceptación explícita de tratamiento de datos personales (Ley N° 29733)",
                example = "true",
                requiredMode = RequiredMode.REQUIRED)
        boolean privacyConsentAccepted) {
}
