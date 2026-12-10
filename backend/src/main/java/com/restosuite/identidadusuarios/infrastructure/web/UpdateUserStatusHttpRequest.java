package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.identidadusuarios.domain.model.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusHttpRequest(
        @NotNull
        @Schema(example = "DISABLED", requiredMode = RequiredMode.REQUIRED)
        UserStatus status) {
}
