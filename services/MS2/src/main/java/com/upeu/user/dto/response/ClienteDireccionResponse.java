package com.upeu.user.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClienteDireccionResponse {
    private Long id;
    private Long clienteId;
    private String alias;
    private String direccionLinea;
    private String referencia;
    private String distrito;
    private String provincia;
    private String departamento;
    private Double lat;
    private Double lng;
    private Boolean esPrincipal;
    private Boolean activo;
    private Instant createdAt;
    private Instant updatedAt;
}
