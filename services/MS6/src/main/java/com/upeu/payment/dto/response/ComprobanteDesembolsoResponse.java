package com.upeu.payment.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class ComprobanteDesembolsoResponse {
    private String codigo;
    private Long pagoId;
    private Long solicitudId;
    private Long tecnicoId;
    private String tecnicoNombre;
    private String metodoDestino;
    private String destino;
    private String titular;
    private BigDecimal monto;
    private String moneda;
    private String numeroOperacion;
    private Long trabajadorAuthUserId;
    private String observacion;
    private Instant emitidoAt;
}
