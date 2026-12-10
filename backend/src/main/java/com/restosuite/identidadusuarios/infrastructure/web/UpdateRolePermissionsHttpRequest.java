package com.restosuite.identidadusuarios.infrastructure.web;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.NotEmpty;
import java.util.Set;

public record UpdateRolePermissionsHttpRequest(
        @NotEmpty
        @Schema(example = "[\"TENANT_READ\", \"ORDERS_TAKE\"]", requiredMode = RequiredMode.REQUIRED)
        Set<String> permissions) {
}
