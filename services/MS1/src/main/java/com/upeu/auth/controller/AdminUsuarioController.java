package com.upeu.auth.controller;

import com.upeu.auth.dto.WorkerStatusRequest;
import com.upeu.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping({"/api/v1/auth/admin/usuarios", "/auth/admin/usuarios"})
public class AdminUsuarioController {
    private final AuthService authService;

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listar() {
        return ResponseEntity.ok(authService.listarUsuarios());
    }

    @PatchMapping("/{authUserId}/estado")
    public ResponseEntity<Map<String, Object>> cambiarEstado(
            @PathVariable Long authUserId,
            @Valid @RequestBody WorkerStatusRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long adminId = Long.valueOf(jwt.getClaim("uid").toString());
        return ResponseEntity.ok(authService.cambiarEstadoUsuario(
                authUserId, adminId, Boolean.TRUE.equals(request.getEnabled())));
    }
}
