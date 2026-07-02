package com.upeu.payment.dto.response;

import com.upeu.payment.entity.EstadoCotizacion;
import com.upeu.payment.entity.ModalidadPrecio;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CotizacionResponse {
    private Long id;
    private Long solicitudId;
    private Long clienteId;
    private Long clienteAuthUserId;
    private Long tecnicoId;
    private Long trabajadorAuthUserId;
    private ModalidadPrecio modalidadPrecio;
    private String descripcion;
    private BigDecimal cantidad;
    private String unidad;
    private BigDecimal precioUnitario;
    private BigDecimal manoObra;
    private BigDecimal materiales;
    private BigDecimal tarifaVisita;
    private BigDecimal descuento;
    private BigDecimal subtotal;
    private BigDecimal total;
    private String moneda;
    private Boolean requiereVisita;
    private Integer version;
    private EstadoCotizacion estado;
    private Instant vigenteHasta;
    private Instant aceptadaAt;
    private Instant createdAt;
    private Instant updatedAt;
}
