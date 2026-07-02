package com.upeu.technician.dto.response;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter @Builder
public class PromocionResponse {
    private Long id;
    private Long tecnicoId;
    private String tecnicoNombre;
    private String titulo;
    private String descripcion;
    private BigDecimal precioPromocional;
    private String condiciones;
    private LocalDate validoDesde;
    private LocalDate validoHasta;
    private String estado;
    private String observacionAdmin;
    private Instant createdAt;
    private Instant reviewedAt;
}
