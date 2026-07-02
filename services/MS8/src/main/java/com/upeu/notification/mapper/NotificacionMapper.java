package com.upeu.notification.mapper;

import com.upeu.notification.dto.response.NotificacionResponse;
import com.upeu.notification.entity.Notificacion;
import org.springframework.stereotype.Component;

@Component
public class NotificacionMapper {
    public NotificacionResponse toResponse(Notificacion n) {
        return NotificacionResponse.builder()
                .id(n.getId())
                .authUserId(n.getAuthUserId())
                .destinatario(n.getDestinatario())
                .canal(n.getCanal())
                .tipo(n.getTipo())
                .titulo(n.getTitulo())
                .mensaje(n.getMensaje())
                .estado(n.getEstado())
                .prioridad(n.getPrioridad())
                .accionUrl(n.getAccionUrl())
                .createdAt(n.getCreatedAt())
                .sentAt(n.getSentAt())
                .readAt(n.getReadAt())
                .build();
    }
}

