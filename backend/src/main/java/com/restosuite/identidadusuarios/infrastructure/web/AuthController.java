package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.identidadusuarios.domain.port.in.AuthenticateUserUseCase;
import com.restosuite.shared.tenancy.TenantRequestExtractor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth", description = "Autenticación JWT multi-tenant")
public class AuthController {

    private final AuthenticateUserUseCase authenticateUserUseCase;
    private final TenantRequestExtractor tenantRequestExtractor;

    public AuthController(
            AuthenticateUserUseCase authenticateUserUseCase,
            TenantRequestExtractor tenantRequestExtractor) {
        this.authenticateUserUseCase = authenticateUserUseCase;
        this.tenantRequestExtractor = tenantRequestExtractor;
    }

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuario en su restaurante y emitir JWT RS256")
    public AuthenticateUserUseCase.LoginResult login(
            @Valid @RequestBody LoginHttpRequest request,
            HttpServletRequest httpRequest) {
        String requestTenant = tenantRequestExtractor.extractRequestedSlug(httpRequest).orElse(null);
        return authenticateUserUseCase.login(new AuthenticateUserUseCase.LoginCommand(
                requestTenant,
                request.tenantSlug(),
                request.email(),
                request.password(),
                request.deviceType(),
                request.deviceFingerprint(),
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")));
    }
}
