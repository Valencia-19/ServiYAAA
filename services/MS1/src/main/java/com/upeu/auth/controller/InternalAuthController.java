package com.upeu.auth.controller;

import com.upeu.auth.dto.AssignRoleRequest;
import com.upeu.auth.entity.AuthUser;
import com.upeu.auth.repository.AuthUserRepository;
import com.upeu.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * Endpoints de uso exclusivo entre microservicios (protegidos con X-Internal-Token,
 * ver InternalTokenAuthenticationFilter). No estan pensados para ser llamados por
 * el frontend.
 *
 * Caso de uso principal: cuando un admin aprueba una postulacion de tecnico en
 * MS3, MS3 llama aqui para que el usuario gane el rol TECNICO sin perder CLIENTE,
 * y tambien consulta el email del usuario para completar el perfil tecnico.
 */
@RestController
@Hidden
@RequestMapping({"/api/v1/auth/internal", "/auth/internal"})
@RequiredArgsConstructor
public class InternalAuthController {

    private final AuthService authService;
    private final AuthUserRepository authUserRepository;

    @PostMapping("/usuarios/{authUserId}/roles")
    public Map<String, Object> asignarRol(
            @PathVariable Long authUserId,
            @Valid @RequestBody AssignRoleRequest request
    ) {
        List<String> roles = authService.asignarRolPorId(authUserId, request.getRol());
        return Map.of(
                "authUserId", authUserId,
                "roles", roles
        );
    }

    @DeleteMapping("/usuarios/{authUserId}/roles/{rol}")
    public Map<String, Object> quitarRol(
            @PathVariable Long authUserId,
            @PathVariable String rol
    ) {
        List<String> roles = authService.quitarRolPorId(authUserId, rol);
        return Map.of(
                "authUserId", authUserId,
                "roles", roles
        );
    }
    @GetMapping("/usuarios/{authUserId}")
    public Map<String, Object> obtenerUsuario(@PathVariable Long authUserId) {
        AuthUser user = authUserRepository.findById(authUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        return Map.of(
                "authUserId", user.getId(),
                "email", user.getEmail(),
                "nombre", user.getNombre(),
                "enabled", user.getEnabled()
        );
    }

    @GetMapping("/trabajadores/designado")
    public Map<String, Object> obtenerTrabajadorDesignado() {
        AuthUser user = authUserRepository.findFirstByRoleIgnoreCaseAndEnabledTrueOrderByIdAsc("TRABAJADOR")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay trabajadores activos para asignar el desembolso"));
        return Map.of("authUserId", user.getId(), "nombre", user.getNombre(), "email", user.getEmail());
    }

    @GetMapping("/trabajadores/activos")
    public List<Map<String, Object>> listarTrabajadoresActivos() {
        return authUserRepository.findByRoleIgnoreCaseAndEnabledTrueOrderByIdAsc("TRABAJADOR").stream()
                .map(user -> Map.<String, Object>of(
                        "authUserId", user.getId(), "nombre", user.getNombre(), "email", user.getEmail()))
                .toList();
    }
}
