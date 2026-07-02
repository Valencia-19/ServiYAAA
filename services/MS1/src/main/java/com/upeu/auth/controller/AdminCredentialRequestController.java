package com.upeu.auth.controller;

import com.upeu.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/auth/admin/email-change-requests", "/auth/admin/email-change-requests"})
@RequiredArgsConstructor
public class AdminCredentialRequestController {
    private final AuthService authService;

    @GetMapping
    public List<Map<String, Object>> listar() {
        return authService.listarSolicitudesCambioEmail();
    }

    @PatchMapping("/{requestId}/aprobar")
    public Map<String, Object> aprobar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long requestId) {
        return authService.resolverCambioEmail(requestId, uid(jwt), true);
    }

    @PatchMapping("/{requestId}/rechazar")
    public Map<String, Object> rechazar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long requestId) {
        return authService.resolverCambioEmail(requestId, uid(jwt), false);
    }

    private Long uid(Jwt jwt) {
        return Long.valueOf(jwt.getClaim("uid").toString());
    }
}
