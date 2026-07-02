package com.upeu.payment.dto.request;

import com.upeu.payment.entity.ModalidadPrecio;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CrearCotizacionRequest {
    @NotNull
    private Long solicitudId;

    @NotNull
    private Long clienteId;

    @NotNull
    private Long clienteAuthUserId;

    private Long tecnicoId;

    @NotNull
    private ModalidadPrecio modalidadPrecio;

    @NotBlank
    @Size(max = 1000)
    private String descripcion;

    @DecimalMin("0.001")
    private BigDecimal cantidad;

    @Size(max = 30)
    private String unidad;

    @DecimalMin("0.00")
    private BigDecimal precioUnitario;

    @DecimalMin("0.00")
    private BigDecimal manoObra;

    @DecimalMin("0.00")
    private BigDecimal materiales;

    @DecimalMin("0.00")
    private BigDecimal tarifaVisita;

    @DecimalMin("0.00")
    private BigDecimal descuento;

    private Boolean requiereVisita;

    @Size(min = 3, max = 3)
    private String moneda;

    @NotNull
    @Future
    private Instant vigenteHasta;
}
