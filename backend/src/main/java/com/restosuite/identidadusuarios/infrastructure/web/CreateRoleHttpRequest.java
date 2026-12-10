package com.restosuite.identidadusuarios.infrastructure.web;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record CreateRoleHttpRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_-]{1,39}$")
        @Schema(example = "COCINA", requiredMode = RequiredMode.REQUIRED)
        String code,

        @NotBlank
        @Size(min = 2, max = 80)
        @Schema(example = "Jefe de Cocina", requiredMode = RequiredMode.REQUIRED)
        String displayName,

        @Size(max = 255)
        @Schema(example = "Supervisión de comandas KDS e inventario de cocina")
        String description,

        @Schema(
                description = "Si es true, usa TTL corto de sesión administrativa (15 min)",
                example = "false")
        boolean administrative,

        @NotEmpty
        @Schema(
                example = "[\"TENANT_READ\", \"ORDERS_TAKE\", \"INVENTORY_MANAGE\"]",
                requiredMode = RequiredMode.REQUIRED)
        Set<String> permissions) {
}
