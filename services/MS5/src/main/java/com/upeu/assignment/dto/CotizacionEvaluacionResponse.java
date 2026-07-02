package com.upeu.assignment.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CotizacionEvaluacionResponse {
    private Long id;
    private Long solicitudId;
    private Long tecnicoId;
    private String tipo;
    private String estado;
    private Instant enviadaAt;
    private Instant respondidaAt;
}
