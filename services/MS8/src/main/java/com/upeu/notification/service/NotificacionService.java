package com.upeu.notification.service;

import com.upeu.notification.dto.request.CrearNotificacionRequest;
import com.upeu.notification.dto.response.NotificacionResponse;
import com.upeu.notification.entity.Notificacion;
import com.upeu.notification.exception.NotificacionNotFoundException;
import com.upeu.notification.mapper.NotificacionMapper;
import com.upeu.notification.repository.NotificacionRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacionService {
    private final NotificacionRepository notificacionRepository;
    private final NotificacionMapper notificacionMapper;

    @Transactional
    public NotificacionResponse crear(@Valid CrearNotificacionRequest request) {
        String tipo = request.getTipo() == null || request.getTipo().isBlank() ? "GENERAL" : request.getTipo().toUpperCase();
        Notificacion n = Notificacion.builder()
                .authUserId(request.getAuthUserId())
                .destinatario(request.getDestinatario())
                .canal(request.getCanal().toUpperCase())
                .tipo(tipo)
                .titulo(request.getTitulo())
                .mensaje(request.getMensaje())
                .estado("APP".equalsIgnoreCase(request.getCanal()) ? "ENVIADA" : "PENDIENTE")
                .prioridad(esImportante(tipo) ? "ALTA" : "NORMAL")
                .accionUrl(accionUrl(tipo))
                .createdAt(Instant.now())
                .sentAt("APP".equalsIgnoreCase(request.getCanal()) ? Instant.now() : null)
                .readAt(null)
                .build();
        Notificacion saved = notificacionRepository.save(n);
        log.info("Notificacion creada id={} destinatario={} estado={}", saved.getId(), saved.getDestinatario(), saved.getEstado());
        return notificacionMapper.toResponse(saved);
    }

    private boolean esImportante(String tipo) {
        return tipo.contains("PAGO") || tipo.contains("COTIZACION") || tipo.contains("DESEMBOLSO")
                || tipo.contains("ASIGNACION") || tipo.contains("CREDENCIALES");
    }

    private String accionUrl(String tipo) {
        if (tipo.contains("PROMOCION")) return "/app/promociones";
        if (tipo.contains("DESEMBOLSO")) return "/app/tecnico/pagos";
        if (tipo.contains("PAGO") || tipo.contains("COTIZACION")) return "/app/cliente/finanzas";
        if (tipo.contains("CREDENCIALES") || tipo.contains("PASSWORD") || tipo.contains("EMAIL")) return "/app/cuenta/seguridad";
        return null;
    }

    @Transactional(readOnly = true)
    public NotificacionResponse obtener(Long id, Long authUserId, boolean admin) {
        log.debug("Buscando notificacion id={}", id);
        Notificacion notificacion = notificacionRepository.findById(id)
                .orElseThrow(() -> new NotificacionNotFoundException("Notificacion no encontrada"));
        if (!admin && (authUserId == null || notificacion.getAuthUserId() == null
                || !authUserId.equals(notificacion.getAuthUserId()))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "La notificacion no pertenece al usuario autenticado");
        }
        return notificacionMapper.toResponse(notificacion);
    }

    @Transactional(readOnly = true)
    public List<NotificacionResponse> listarPorDestinatario(String destinatario) {
        log.debug("Buscando notificaciones por destinatario={}", destinatario);
        return notificacionRepository.findByDestinatario(destinatario).stream()
                .map(notificacionMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificacionResponse> listarMias(Long authUserId) {
        if (authUserId == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        return notificacionRepository.findByAuthUserIdOrderByCreatedAtDesc(authUserId).stream()
                .map(notificacionMapper::toResponse)
                .toList();
    }

    @Transactional
    public NotificacionResponse marcarLeida(Long id, Long authUserId, boolean admin) {
        Notificacion notificacion = notificacionRepository.findById(id)
                .orElseThrow(() -> new NotificacionNotFoundException("Notificacion no encontrada"));
        if (!admin && (authUserId == null || notificacion.getAuthUserId() == null
                || !authUserId.equals(notificacion.getAuthUserId()))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "La notificacion no pertenece al usuario autenticado");
        }
        if (notificacion.getReadAt() == null) {
            notificacion.setReadAt(Instant.now());
            notificacion.setEstado("LEIDA");
        }
        return notificacionMapper.toResponse(notificacionRepository.save(notificacion));
    }
}
