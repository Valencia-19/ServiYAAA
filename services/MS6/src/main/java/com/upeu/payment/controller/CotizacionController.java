package com.upeu.payment.controller;

import com.upeu.payment.dto.request.CrearCotizacionRequest;
import com.upeu.payment.dto.response.CotizacionResponse;
import com.upeu.payment.service.CotizacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
@RequestMapping("/api/v1/cotizaciones")
@RequiredArgsConstructor
public class CotizacionController {
    private final CotizacionService cotizacionService;

    @PostMapping
    public ResponseEntity<CotizacionResponse> crear(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CrearCotizacionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cotizacionService.crear(request, uid(jwt)));
    }

    @GetMapping("/{id}")
    public CotizacionResponse obtener(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return cotizacionService.obtener(id, uid(jwt), esPrivilegiado(jwt));
    }

    @GetMapping
    public List<CotizacionResponse> listar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(value = "solicitudId", required = false) Long solicitudId
    ) {
        if (solicitudId == null) {
            return cotizacionService.listarMias(uid(jwt));
        }
        return cotizacionService.listarPorSolicitud(solicitudId, uid(jwt), esPrivilegiado(jwt));
    }

    @GetMapping("/internal/solicitud/{solicitudId}/aceptada")
    public CotizacionResponse aceptadaInterna(@PathVariable Long solicitudId) {
        return cotizacionService.obtenerAceptadaPorSolicitud(solicitudId);
    }

    @PatchMapping("/{id}/aceptar")
    public CotizacionResponse aceptar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return cotizacionService.aceptar(id, uid(jwt), esAdmin(jwt));
    }

    @PatchMapping("/{id}/rechazar")
    public CotizacionResponse rechazar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return cotizacionService.rechazar(id, uid(jwt), esAdmin(jwt));
    }

    private Long uid(Jwt jwt) {
        if (jwt == null || jwt.getClaim("uid") == null) {
            return null;
        }
        return Long.valueOf(jwt.getClaim("uid").toString());
    }

    private boolean esAdmin(Jwt jwt) {
        return tieneRol(jwt, "ADMIN");
    }

    private boolean esPrivilegiado(Jwt jwt) {
        return tieneRol(jwt, "ADMIN") || tieneRol(jwt, "TRABAJADOR");
    }

    private boolean tieneRol(Jwt jwt, String rol) {
        Object roles = jwt == null ? null : jwt.getClaim("roles");
        return roles instanceof List<?> lista && lista.contains(rol);
    }
}
