package com.upeu.payment.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
public class ComprobantePagoResponse {
    private Long id;
    private Long pagoId;
    private String tipo;
    private String serie;
    private String numero;
    private String tipoDocumento;
    private String numeroDocumento;
    private String nombreReceptor;
    private String direccionReceptor;
    private String emailReceptor;
    private String moneda;
    private BigDecimal total;
    private String estado;
    private Instant emitidoAt;
}
