package com.campustech.hub.controller;

import com.campustech.hub.dto.ChangePasswordRequest;
import com.campustech.hub.dto.UserActiveRequest;
import com.campustech.hub.dto.UserRequest;
import com.campustech.hub.dto.UserResponse;
import com.campustech.hub.model.Role;
import com.campustech.hub.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Usuarios", description = "Gestión de usuarios y perfil propio")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @Operation(summary = "Registrar un usuario",
            description = "Solo un ADMIN autenticado puede crear cuentas nuevas con rol USER o ADMIN. No existe registro público")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN"),
            @ApiResponse(responseCode = "409", description = "El correo ya está registrado")
    })
    public ResponseEntity<UserResponse> crear(@Valid @RequestBody UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.crear(request));
    }

    @GetMapping
    @Operation(summary = "Listar usuarios",
            description = "Devuelve todos los usuarios. Con el parámetro role (USER o ADMIN) filtra por rol. Solo ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de usuarios"),
            @ApiResponse(responseCode = "400", description = "Rol inválido"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    })
    public ResponseEntity<List<UserResponse>> listar(@RequestParam(required = false) Role role) {
        return ResponseEntity.ok(userService.listar(role));
    }

    @GetMapping("/me")
    @Operation(summary = "Ver mi perfil",
            description = "Devuelve los datos del usuario dueño del token. Disponible para USER y ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil del usuario autenticado"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    })
    public ResponseEntity<UserResponse> obtenerPerfil(Authentication autenticacion) {
        return ResponseEntity.ok(userService.obtenerPerfil(autenticacion.getName()));
    }

    @PatchMapping("/me/password")
    @Operation(summary = "Cambiar mi contraseña",
            description = "Pide la contraseña actual y la nueva (mínimo 8 caracteres). Disponible para USER y ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Contraseña actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "409", description = "La contraseña actual no es correcta o la nueva es igual")
    })
    public ResponseEntity<Void> cambiarPassword(@Valid @RequestBody ChangePasswordRequest request,
                                                Authentication autenticacion) {
        userService.cambiarPassword(autenticacion.getName(), request);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/active")
    @Operation(summary = "Activar o desactivar una cuenta",
            description = "Un usuario desactivado no puede iniciar sesión. La cuenta no se borra. Solo ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN"),
            @ApiResponse(responseCode = "404", description = "El usuario no existe"),
            @ApiResponse(responseCode = "409", description = "El administrador intentó desactivar su propia cuenta")
    })
    public ResponseEntity<UserResponse> cambiarEstadoActivo(@PathVariable Long id,
                                                            @Valid @RequestBody UserActiveRequest request,
                                                            Authentication autenticacion) {
        return ResponseEntity.ok(userService.cambiarEstadoActivo(id, request.active(), autenticacion.getName()));
    }
}
