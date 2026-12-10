package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.shared.security.DeviceType;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LoginHttpRequest(
        @Schema(
                description = "Slug del restaurante (opcional si se envía header X-Tenant-Slug o subdominio)",
                example = "cevicheria-el-puerto",
                requiredMode = RequiredMode.NOT_REQUIRED)
        String tenantSlug,

        @NotBlank
        @Email
        @Schema(example = "duena@elpuerto.pe", requiredMode = RequiredMode.REQUIRED)
        String email,

        @NotBlank
        @Schema(example = "PuertoStrongPassword#2026", requiredMode = RequiredMode.REQUIRED)
        String password,

        @NotNull(message = "deviceType is required")
        @Schema(
                description = "Tipo de cliente/dispositivo",
                example = "WEB_ADMIN",
                requiredMode = RequiredMode.REQUIRED)
        DeviceType deviceType,

        @Size(max = 128)
        @Schema(
                description = "Solo para FIXED_CASHIER o FIXED_KDS; omitir o enviar vacío en web/móvil",
                nullable = true,
                example = "",
                requiredMode = RequiredMode.NOT_REQUIRED)
        String deviceFingerprint) {
}
