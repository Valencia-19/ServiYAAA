package com.upeu.servicerequest.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudCancelacionResponse {
    private Long id;
    private Long solicitudId;
    private String motivo;
    private String canceladoPorTipo;
    private Long canceladoPorId;
    private BigDecimal penalidad;
    private Instant createdAt;
}
