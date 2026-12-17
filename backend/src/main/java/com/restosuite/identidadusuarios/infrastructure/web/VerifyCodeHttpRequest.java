package com.restosuite.identidadusuarios.infrastructure.web;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

public record VerifyCodeHttpRequest(
        @NotNull
        @Schema(
                description = "Identificador del desafío devuelto por /api/v1/auth/login",
                requiredMode = RequiredMode.REQUIRED)
        UUID challengeId,

        @NotBlank
        @Pattern(regexp = "^\\d{6}$", message = "Verification code must be 6 digits")
        @Schema(
                description = "Código OTP de 6 dígitos enviado al correo",
                example = "123456",
                requiredMode = RequiredMode.REQUIRED)
        String code) {
}
