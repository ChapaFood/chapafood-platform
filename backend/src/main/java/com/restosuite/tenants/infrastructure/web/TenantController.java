package com.restosuite.tenants.infrastructure.web;

import com.restosuite.tenants.domain.port.in.GetCurrentTenantUseCase;
import com.restosuite.tenants.domain.port.in.RegisterTenantUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants")
@Tag(name = "Tenants", description = "Registro y consulta de restaurantes multi-tenant")
public class TenantController {

    private final RegisterTenantUseCase registerTenantUseCase;
    private final GetCurrentTenantUseCase getCurrentTenantUseCase;

    public TenantController(
            RegisterTenantUseCase registerTenantUseCase,
            GetCurrentTenantUseCase getCurrentTenantUseCase) {
        this.registerTenantUseCase = registerTenantUseCase;
        this.getCurrentTenantUseCase = getCurrentTenantUseCase;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un nuevo restaurante (tenant) y aprovisionar su schema")
    public RegisterTenantUseCase.RegisterTenantResult register(
            @Valid @RequestBody RegisterTenantHttpRequest request,
            HttpServletRequest httpRequest) {
        return registerTenantUseCase.register(new RegisterTenantUseCase.RegisterTenantCommand(
                request.slug(),
                request.businessName(),
                request.ruc(),
                request.ownerFullName(),
                request.ownerEmail(),
                request.ownerPassword(),
                request.privacyConsentAccepted(),
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")));
    }

    @GetMapping("/current")
    @PreAuthorize("hasAuthority('PERM_TENANT_READ')")
    @Operation(
            summary = "Consultar el restaurante actual resuelto desde el JWT",
            security = @SecurityRequirement(name = "bearerAuth"))
    public GetCurrentTenantUseCase.TenantSummary current() {
        return getCurrentTenantUseCase.getCurrentTenant();
    }
}
