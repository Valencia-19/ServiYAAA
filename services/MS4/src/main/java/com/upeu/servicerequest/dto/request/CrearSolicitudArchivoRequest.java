package com.upeu.servicerequest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CrearSolicitudArchivoRequest {
    @NotBlank
    @Size(max = 180)
    private String nombre;

    @NotBlank
    @Size(max = 60)
    private String tipo;

    @NotBlank
    @Size(max = 500)
    private String archivoUrl;

    @NotNull
    private Long tamanoBytes;

    @Size(max = 255)
    private String descripcion;
}
