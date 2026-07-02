package com.upeu.assignment.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SolicitudArchivoDto {
    private Long id;
    private String nombre;
    private String tipo;
    private String archivoUrl;
    private Long tamanoBytes;
    private String descripcion;
}
