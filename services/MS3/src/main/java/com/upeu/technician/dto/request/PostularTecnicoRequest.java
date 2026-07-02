package com.upeu.technician.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PostularTecnicoRequest {
    /** Nombre que vera el cliente cuando le ofrezcan este tecnico. */
    @NotBlank
    @Size(max = 150)
    private String nombrePublico;

    @Size(max = 50)
    private String telefonoTrabajo;

    @Size(max = 150)
    private String nombreComercial;

    @Min(0)
    @Max(60)
    private Integer experienciaAnios;

    @Size(max = 2000)
    private String descripcionExperiencia;
}
