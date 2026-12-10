package com.restosuite.identidadusuarios.infrastructure.web;

import com.restosuite.identidadusuarios.domain.port.in.ManageUsersUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Gestión RBAC de usuarios por restaurante y derechos Ley N° 29733")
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
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Listar usuarios del tenant actual")
    public List<ManageUsersUseCase.UserSummary> listUsers() {
        return manageUsersUseCase.listUsers();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Crear un usuario dentro del tenant actual")
    public ManageUsersUseCase.UserSummary createUser(
            @Valid @RequestBody CreateUserHttpRequest request,
            HttpServletRequest httpRequest) {
        return manageUsersUseCase.createUser(new ManageUsersUseCase.CreateUserCommand(
                request.fullName(),
                request.email(),
                request.password(),
                request.role(),
                request.boundDeviceFingerprint(),
                request.privacyConsentAccepted(),
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")));
    }
}
