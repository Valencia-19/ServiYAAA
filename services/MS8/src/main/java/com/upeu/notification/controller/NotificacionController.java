package com.upeu.notification.controller;

import com.upeu.notification.dto.request.CrearNotificacionRequest;
import com.upeu.notification.dto.response.NotificacionResponse;
import com.upeu.notification.service.NotificacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notificaciones")
@RequiredArgsConstructor
@Slf4j
public class NotificacionController {
    private final NotificacionService notificacionService;

    @PostMapping
    public ResponseEntity<NotificacionResponse> crear(@Valid @RequestBody CrearNotificacionRequest request) {
        log.info("Creando notificacion para destinatario={} canal={}", request.getDestinatario(), request.getCanal());
        return ResponseEntity.status(HttpStatus.CREATED).body(notificacionService.crear(request));
    }

    @GetMapping("/{id}")
    public NotificacionResponse obtener(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        log.info("Consultando notificacion id={}", id);
        return notificacionService.obtener(id, uid(jwt), esAdmin(jwt));
    }

    @GetMapping
    public List<NotificacionResponse> listar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("destinatario") String destinatario
    ) {
        if (!esAdmin(jwt) && !destinatario.equals("auth-user-" + uid(jwt))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.FORBIDDEN, "No puedes consultar notificaciones de otro usuario");
        }
        log.info("Listando notificaciones para destinatario={}", destinatario);
        return notificacionService.listarPorDestinatario(destinatario);
    }

    @GetMapping("/me")
    public List<NotificacionResponse> listarMias(@AuthenticationPrincipal Jwt jwt) {
        return notificacionService.listarMias(uid(jwt));
    }

    @PatchMapping("/{id}/leida")
    public NotificacionResponse marcarLeida(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return notificacionService.marcarLeida(id, uid(jwt), esAdmin(jwt));
    }

    private Long uid(Jwt jwt) {
        if (jwt == null || jwt.getClaim("uid") == null) {
            return null;
        }
        return Long.valueOf(jwt.getClaim("uid").toString());
    }

    private boolean esAdmin(Jwt jwt) {
        Object roles = jwt == null ? null : jwt.getClaim("roles");
        return roles instanceof List<?> lista && lista.contains("ADMIN");
    }
}
