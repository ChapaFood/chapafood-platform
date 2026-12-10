package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.identidadusuarios.domain.port.in.ManageUsersUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
@Tag(name = "Audit", description = "Bitácora inmutable de acciones sensibles")
@SecurityRequirement(name = "bearerAuth")
public class AuditLogController {

    private final ManageUsersUseCase manageUsersUseCase;

    public AuditLogController(ManageUsersUseCase manageUsersUseCase) {
        this.manageUsersUseCase = manageUsersUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PERM_AUDIT_READ')")
    @Operation(summary = "Listar últimos 100 eventos inmutables de auditoría del tenant")
    public List<ManageUsersUseCase.AuditLogSummary> listRecent() {
        return manageUsersUseCase.listRecentAuditLogs();
    }
}
