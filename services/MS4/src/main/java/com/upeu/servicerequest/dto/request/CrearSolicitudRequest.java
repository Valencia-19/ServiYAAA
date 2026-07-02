package com.upeu.servicerequest.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CrearSolicitudRequest {
    private Long clienteId;

    @NotNull
    private Long categoriaId;

    @NotNull
    private Long servicioId;

    @NotBlank
    @Size(max = 500)
    private String descripcion;

    @NotBlank
    @Size(max = 255)
    private String direccionTexto;

    @Size(max = 255)
    private String referencia;

    @NotNull
    @Min(-90)
    @Max(90)
    private Double lat;

    @NotNull
    @Min(-180)
    @Max(180)
    private Double lng;

    @Size(max = 20)
    private String prioridad;

    private Instant fechaProgramada;

    @NotNull
    private Boolean requiereCotizacion;

    @DecimalMin("0.00")
    private BigDecimal presupuestoCliente;

    @NotNull
    private List<CrearSolicitudArchivoRequest> archivos = new ArrayList<>();
}
