package com.restosuite.identidadusuarios.infrastructure.web;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginHttpRequest(
        @NotBlank
        @Email
        @Schema(
                description = "Correo del usuario (enruta automáticamente al restaurante correspondiente)",
                example = "duena@elpuerto.pe",
                requiredMode = RequiredMode.REQUIRED)
        String email,

        @NotBlank
        @Schema(
                description = "Contraseña del usuario",
                example = "PuertoStrongPassword#2026",
                requiredMode = RequiredMode.REQUIRED)
        String password) {
}
