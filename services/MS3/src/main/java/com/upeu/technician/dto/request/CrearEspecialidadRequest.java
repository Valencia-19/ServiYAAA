package com.upeu.technician.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CrearEspecialidadRequest {
    @NotBlank
    @Size(max = 80)
    private String categoriaCodigo;

    @Size(max = 80)
    private String servicioCodigo;

    @Min(0)
    private Integer experienciaAnios;

    @Size(max = 20)
    private String modalidadPrecio;

    @DecimalMin("0.00")
    private BigDecimal precioDesde;

    @DecimalMin("0.00")
    private BigDecimal tarifaVisita;
}
