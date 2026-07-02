package com.upeu.servicerequest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActualizarCategoriaServicioRequest(
        @NotBlank @Size(max = 80) String nombre,
        @Size(max = 50) String codigo,
        @Size(max = 500) String descripcion,
        Boolean activo
) {
}