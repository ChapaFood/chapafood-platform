package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.shared.security.DeviceType;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AuthorizeDeviceHttpRequest(
        @NotNull
        @Schema(example = "FIXED_CASHIER", requiredMode = RequiredMode.REQUIRED)
        DeviceType deviceType,

        @NotBlank
        @Size(max = 128)
        @Schema(example = "POS-CAJA-01-FP", requiredMode = RequiredMode.REQUIRED)
        String deviceFingerprint) {
}
