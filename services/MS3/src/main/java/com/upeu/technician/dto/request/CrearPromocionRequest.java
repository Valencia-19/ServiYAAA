package com.upeu.technician.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Getter @Setter
public class CrearPromocionRequest {
    @NotBlank @Size(max = 150) private String titulo;
    @NotBlank @Size(max = 500) private String descripcion;
    @NotNull @DecimalMin("0.01") private BigDecimal precioPromocional;
    @Size(max = 500) private String condiciones;
    @NotNull private LocalDate validoDesde;
    @NotNull private LocalDate validoHasta;
}
