package com.upeu.payment.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CuentaDesembolsoRequest {
    @NotNull private Long tecnicoId;
    @NotBlank @Size(max = 30) private String metodo;
    @NotBlank @Size(max = 150) private String titular;
    @NotBlank @Size(max = 10) private String tipoDocumento;
    @NotBlank @Size(max = 20) private String numeroDocumento;
    @Size(max = 15) private String telefonoYape;
    @Size(max = 100) private String banco;
    @Size(max = 30) private String numeroCuenta;
    @Size(max = 30) private String cci;
}
