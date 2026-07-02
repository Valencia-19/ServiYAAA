package com.upeu.payment.controller;

import com.upeu.payment.dto.request.CuentaDesembolsoRequest;
import com.upeu.payment.dto.response.CuentaDesembolsoResponse;
import com.upeu.payment.service.CuentaDesembolsoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cuentas-desembolso")
@RequiredArgsConstructor
public class CuentaDesembolsoController {
    private final CuentaDesembolsoService service;

    @GetMapping("/me")
    public CuentaDesembolsoResponse obtener(@AuthenticationPrincipal Jwt jwt) {
        return service.obtenerPropia(uid(jwt));
    }

    @PutMapping("/me")
    public CuentaDesembolsoResponse guardar(@AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody CuentaDesembolsoRequest request) {
        return service.guardar(uid(jwt), request);
    }

    @GetMapping("/internal/tecnicos/{tecnicoId}/activa")
    public java.util.Map<String, Boolean> cuentaActiva(@PathVariable Long tecnicoId) {
        return java.util.Map.of("activa", service.tieneCuentaActiva(tecnicoId));
    }

    private Long uid(Jwt jwt) { return Long.valueOf(jwt.getClaim("uid").toString()); }
}
