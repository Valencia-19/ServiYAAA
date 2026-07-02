package com.upeu.assignment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidatoDto {
    private Long tecnicoId;
    private Double distanciaKm;
    private Double scoreTotal;
    private String estado;
    private String nombre;
    private String descripcion;
    private Double ranking;
    private java.util.List<String> especialidades;
    private Boolean contratadoPorMi;
    private java.math.BigDecimal precioDesde;
    private java.math.BigDecimal tarifaVisita;
}
