package com.upeu.servicerequest.dto.response;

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
public class SolicitudEstadoHistorialResponse {
    private Long id;
    private Long solicitudId;
    private String estadoAnterior;
    private String estadoNuevo;
    private String actorTipo;
    private Long actorId;
    private String motivo;
    private Instant createdAt;
}
