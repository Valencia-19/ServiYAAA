package com.upeu.technician.dto.response;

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
public class EspecialidadResponse {
    private Long id;
    private Long tecnicoId;
    private String categoriaCodigo;
    private String servicioCodigo;
    private Integer experienciaAnios;
    private String modalidadPrecio;
    private BigDecimal precioDesde;
    private BigDecimal tarifaVisita;
    private Boolean activo;
    private Instant createdAt;
}
