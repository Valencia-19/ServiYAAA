package com.upeu.auth.controller;

import com.upeu.auth.dto.RegisterRequest;
import com.upeu.auth.dto.ResetWorkerPasswordRequest;
import com.upeu.auth.dto.WorkerStatusRequest;
import com.upeu.auth.entity.AuthUser;
import com.upeu.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/auth/admin/trabajadores", "/auth/admin/trabajadores"})
@RequiredArgsConstructor
public class AdminTrabajadorController {
    private final AuthService authService;

    @PostMapping
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody RegisterRequest request) {
        AuthUser trabajador = authService.crearTrabajador(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", trabajador.getId(),
                "email", trabajador.getEmail(),
                "nombre", trabajador.getNombre(),
                "role", "TRABAJADOR",
                "roles", List.of("TRABAJADOR"),
                "enabled", trabajador.getEnabled(),
                "mustChangePassword", trabajador.getMustChangePassword()
        ));
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return authService.listarTrabajadores();
    }

    @PatchMapping("/{authUserId}/estado")
    public Map<String, Object> cambiarEstado(
            @PathVariable Long authUserId,
            @Valid @RequestBody WorkerStatusRequest request
    ) {
        return authService.cambiarEstadoTrabajador(authUserId, request.getEnabled());
    }

    @PostMapping("/{authUserId}/restablecer-password")
    public Map<String, Object> restablecerPassword(
            @PathVariable Long authUserId,
            @Valid @RequestBody ResetWorkerPasswordRequest request
    ) {
        return authService.restablecerPasswordTrabajador(authUserId, request.getTemporaryPassword());
    }
}
