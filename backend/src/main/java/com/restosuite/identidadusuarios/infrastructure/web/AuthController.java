package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.identidadusuarios.domain.port.in.AuthenticateUserUseCase;
import com.restosuite.shared.security.CookieOrHeaderBearerTokenResolver;
import com.restosuite.shared.security.DeviceType;
import com.restosuite.shared.tenancy.TenantRequestExtractor;
import com.restosuite.shared.web.DomainException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth", description = "Autenticación con correo, contraseña y verificación OTP 2FA")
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
    @Operation(
            summary = "Paso 1: Validar correo y contraseña y enviar código OTP de 6 dígitos al correo",
            parameters = {
                    @Parameter(
                            name = TenantRequestExtractor.TENANT_HEADER,
                            in = ParameterIn.HEADER,
                            required = false,
                            description = "Opcional para validar consistencia de restaurante por subdominio/cabecera"),
                    @Parameter(
                            name = "X-Device-Type",
                            in = ParameterIn.HEADER,
                            required = false,
                            description = "Tipo de cliente enviado por la app (por defecto WEB_ADMIN)"),
                    @Parameter(
                            name = "X-Device-Fingerprint",
                            in = ParameterIn.HEADER,
                            required = false,
                            description = "Huella del dispositivo requerida únicamente para FIXED_CASHIER o FIXED_KDS")
            })
    public AuthenticateUserUseCase.ChallengeResult login(
            @Valid @RequestBody LoginHttpRequest request,
            @RequestHeader(value = "X-Device-Type", required = false) String deviceTypeHeader,
            @RequestHeader(value = "X-Device-Fingerprint", required = false) String deviceFingerprintHeader,
            HttpServletRequest httpRequest) {
        String requestTenant = extractRawTenantHint(httpRequest);
        DeviceType deviceType = parseDeviceType(deviceTypeHeader);
        return authenticateUserUseCase.initiateLogin(new AuthenticateUserUseCase.LoginCommand(
                requestTenant,
                request.email(),
                request.password(),
                deviceType,
                deviceFingerprintHeader,
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")));
    }

    private String extractRawTenantHint(HttpServletRequest httpRequest) {
        String header = httpRequest.getHeader(TenantRequestExtractor.TENANT_HEADER);
        if (header != null && !header.isBlank()) {
            return header;
        }
        try {
            return tenantRequestExtractor.extractSubdomainSlug(httpRequest.getServerName()).orElse(null);
        } catch (IllegalArgumentException ex) {
            return "__invalid__";
        }
    }

    @PostMapping("/verify-code")
    @Operation(
            summary = "Paso 2: Verificar código OTP del correo y emitir sesión (JWT o cookie HttpOnly)",
            parameters = {
                    @Parameter(
                            name = "X-Auth-Transport",
                            in = ParameterIn.HEADER,
                            required = false,
                            description = "Use 'cookie' para navegador web (Set-Cookie HttpOnly) o 'bearer' (defecto)")
            })
    public AuthenticateUserUseCase.VerifyLoginResult verifyCode(
            @Valid @RequestBody VerifyCodeHttpRequest request,
            @RequestHeader(value = "X-Auth-Transport", required = false, defaultValue = "bearer") String transport,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        AuthenticateUserUseCase.VerifyLoginResult result = authenticateUserUseCase.verifyCode(
                new AuthenticateUserUseCase.VerifyCodeCommand(
                        request.challengeId(),
                        request.code(),
                        httpRequest.getRemoteAddr(),
                        httpRequest.getHeader("User-Agent")));

        if ("cookie".equalsIgnoreCase(transport.trim())) {
            ResponseCookie cookie = ResponseCookie.from(
                            CookieOrHeaderBearerTokenResolver.ACCESS_TOKEN_COOKIE,
                            result.accessToken())
                    .httpOnly(true)
                    .secure(true)
                    .sameSite("Strict")
                    .path("/")
                    .maxAge(result.expiresInSeconds())
                    .build();
            httpResponse.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
            return new AuthenticateUserUseCase.VerifyLoginResult(
                    null,
                    "Cookie",
                    result.expiresInSeconds(),
                    result.tenantId(),
                    result.tenantSlug(),
                    result.businessName(),
                    result.roleCode(),
                    result.permissions(),
                    result.landingPath());
        }
        return result;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Cerrar sesión revocando token_version y limpiando cookie HttpOnly")
    public void logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        authenticateUserUseCase.logout(httpRequest.getRemoteAddr(), httpRequest.getHeader("User-Agent"));
        ResponseCookie expiredCookie = ResponseCookie.from(CookieOrHeaderBearerTokenResolver.ACCESS_TOKEN_COOKIE, "")
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
        httpResponse.addHeader(HttpHeaders.SET_COOKIE, expiredCookie.toString());
    }

    private DeviceType parseDeviceType(String raw) {
        if (raw == null || raw.isBlank()) {
            return DeviceType.WEB_ADMIN;
        }
        try {
            return DeviceType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-device-type", "Invalid X-Device-Type header");
        }
    }
}
