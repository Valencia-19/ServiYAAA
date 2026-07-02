package com.upeu.payment.dto.response;

import lombok.*;
import java.time.Instant;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class CuentaDesembolsoResponse {
    private Long id;
    private Long tecnicoId;
    private String metodo;
    private String titular;
    private String tipoDocumento;
    private String numeroDocumento;
    private String telefonoYape;
    private String banco;
    private String numeroCuenta;
    private String cci;
    private String estado;
    private Instant updatedAt;
}
