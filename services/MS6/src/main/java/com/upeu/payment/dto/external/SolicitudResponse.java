package com.upeu.payment.dto.external;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudResponse {
    private Long id;
    private Long clienteId;
    private Long clienteAuthUserId;
    private String estado;
    private Long tecnicoAsignadoId;
    private Boolean requiereCotizacion;
    private BigDecimal precioEstimado;
}
