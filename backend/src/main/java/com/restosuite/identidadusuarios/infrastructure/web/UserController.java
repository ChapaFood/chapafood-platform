package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.identidadusuarios.domain.port.in.ManageUsersUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Gestión RBAC de usuarios, dispositivos fijos y derechos Ley N° 29733")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final ManageUsersUseCase manageUsersUseCase;

    public UserController(ManageUsersUseCase manageUsersUseCase) {
        this.manageUsersUseCase = manageUsersUseCase;
    }

    @GetMapping("/me")
    @Operation(summary = "Obtener perfil del usuario autenticado")
    public ManageUsersUseCase.UserSummary me() {
        return manageUsersUseCase.getCurrentUser();
    }

    @GetMapping("/me/privacy-export")
    @Operation(summary = "Exportar datos personales del titular (Ley N° 29733)")
    public ManageUsersUseCase.PersonalDataExport privacyExport() {
        return manageUsersUseCase.exportPersonalData();
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PERM_USERS_READ')")
    @Operation(summary = "Listar usuarios del tenant actual")
    public List<ManageUsersUseCase.UserSummary> listUsers() {
        return manageUsersUseCase.listUsers();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_USERS_MANAGE')")
    @Operation(summary = "Crear un usuario dentro del tenant actual con un rol existente")
    public ManageUsersUseCase.UserSummary createUser(
            @Valid @RequestBody CreateUserHttpRequest request,
            HttpServletRequest httpRequest) {
        return manageUsersUseCase.createUser(new ManageUsersUseCase.CreateUserCommand(
                request.fullName(),
                request.email(),
                request.password(),
                request.roleCode(),
                request.boundDeviceType(),
                request.boundDeviceFingerprint(),
                request.privacyConsentAccepted(),
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")));
    }

    @PatchMapping("/{userId}/status")
    @PreAuthorize("hasAuthority('PERM_USERS_MANAGE')")
    @Operation(summary = "Activar, bloquear o desactivar un usuario del restaurante")
    public ManageUsersUseCase.UserSummary updateStatus(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserStatusHttpRequest request,
            HttpServletRequest httpRequest) {
        return manageUsersUseCase.updateUserStatus(new ManageUsersUseCase.UpdateUserStatusCommand(
                userId,
                request.status(),
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")));
    }

    @PostMapping("/{userId}/revoke-sessions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PERM_USERS_MANAGE')")
    @Operation(summary = "Revocar inmediatamente todos los JWT activos de un usuario")
    public void revokeSessions(@PathVariable UUID userId, HttpServletRequest httpRequest) {
        manageUsersUseCase.revokeUserSessions(
                userId,
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent"));
    }

    @PostMapping("/{userId}/devices")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_DEVICES_MANAGE')")
    @Operation(summary = "Autorizar un terminal fijo (caja o KDS) para un usuario")
    public ManageUsersUseCase.DeviceSummary authorizeDevice(
            @PathVariable UUID userId,
            @Valid @RequestBody AuthorizeDeviceHttpRequest request,
            HttpServletRequest httpRequest) {
        return manageUsersUseCase.authorizeDevice(new ManageUsersUseCase.AuthorizeDeviceCommand(
                userId,
                request.deviceType(),
                request.deviceFingerprint(),
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")));
    }

    @DeleteMapping("/{userId}/devices/{fingerprint}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PERM_DEVICES_MANAGE')")
    @Operation(summary = "Revocar un terminal fijo previamente autorizado")
    public void revokeDevice(
            @PathVariable UUID userId,
            @PathVariable String fingerprint,
            HttpServletRequest httpRequest) {
        manageUsersUseCase.revokeDevice(
                userId,
                fingerprint,
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent"));
    }
}
