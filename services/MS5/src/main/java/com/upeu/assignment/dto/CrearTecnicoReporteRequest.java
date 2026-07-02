package com.upeu.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CrearTecnicoReporteRequest {
    @NotNull
    private Long solicitudId;
    @NotNull
    private Long tecnicoId;
    @NotBlank
    @Size(min = 10, max = 1000)
    private String motivo;
}
