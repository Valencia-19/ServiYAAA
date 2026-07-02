package com.upeu.assignment.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TecnicoResponse {
    private Long id;
    private Long authUserId;
    private Double ranking;
    private Boolean activo;
    private String estado;
    private String nombre;
    private String descripcion;
}
