package com.upeu.notification.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificacionResponse {
    private Long id;
    private Long authUserId;
    private String destinatario;
    private String canal;
    private String tipo;
    private String titulo;
    private String mensaje;
    private String estado;
    private String prioridad;
    private String accionUrl;
    private Instant createdAt;
    private Instant sentAt;
    private Instant readAt;
}

