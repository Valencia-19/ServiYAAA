package com.upeu.assignment.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EspecialidadResponse {
    private Long id;
    private Long tecnicoId;
    private String categoriaCodigo;
    private String servicioCodigo;
    private Integer experienciaAnios;
    private String modalidadPrecio;
    private java.math.BigDecimal precioDesde;
    private java.math.BigDecimal tarifaVisita;
    private Boolean activo;
}
