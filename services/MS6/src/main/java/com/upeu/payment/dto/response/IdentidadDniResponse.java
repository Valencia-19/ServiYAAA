package com.upeu.payment.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class IdentidadDniResponse {
    private String numeroDocumento;
    private String nombres;
    private String apellidoPaterno;
    private String apellidoMaterno;
    private String nombreCompleto;
    private String proveedor;
}
