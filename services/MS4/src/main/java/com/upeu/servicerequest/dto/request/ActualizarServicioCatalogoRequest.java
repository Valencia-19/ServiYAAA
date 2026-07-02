package com.upeu.servicerequest.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ActualizarServicioCatalogoRequest(
        @NotBlank @Size(max = 120) String nombre,
        @Size(max = 80) String codigo,
        @Size(max = 800) String descripcion,
        @DecimalMin(value = "0.00") BigDecimal precioBaseReferencial,
        Boolean requiereFoto,
        Boolean activo
) {
}