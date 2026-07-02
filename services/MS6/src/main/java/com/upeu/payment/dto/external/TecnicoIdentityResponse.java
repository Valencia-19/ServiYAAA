package com.upeu.payment.dto.external;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class TecnicoIdentityResponse {
    private Long id;
    private Long authUserId;
    private Boolean activo;
    private String estado;
    private String nombre;
}
