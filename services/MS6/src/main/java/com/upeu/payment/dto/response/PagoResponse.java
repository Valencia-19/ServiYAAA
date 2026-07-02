package com.upeu.payment.dto.response;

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
public class PagoResponse {
    private Long id;
    private Long solicitudId;
    private Long clienteId;
    private Long clienteAuthUserId;
    private Long tecnicoId;
    private Long tecnicoAuthUserId;
    private Long trabajadorAuthUserId;
    private Long cotizacionId;
    private String idempotencyKey;
    private String tipoPago;
    private BigDecimal monto;
    private BigDecimal comision;
    private BigDecimal neto;
    private BigDecimal costoPasarela;
    private String moneda;
    private String metodo;
    private String referenciaMetodo;
    private String titularMetodo;
    private String estado;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant liberacionProgramadaAt;
    private Instant liquidadoAt;
    private Instant clienteConfirmoAt;
    private String numeroOperacionDesembolso;
    private String comprobanteDesembolsoCodigo;
    private String comprobanteDesembolsoUrl;
    private String observacionDesembolso;
    private String tecnicoNombre;
    private CuentaDesembolsoResponse cuentaDesembolso;
    private boolean comprobanteDisponible;
}
