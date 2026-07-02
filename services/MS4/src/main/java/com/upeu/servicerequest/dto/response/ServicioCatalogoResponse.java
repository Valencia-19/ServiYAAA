package com.upeu.servicerequest.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServicioCatalogoResponse {
    private Long id;
    private Long categoriaId;
    private String codigo;
    private String nombre;
    private String descripcion;
    private BigDecimal precioBaseReferencial;
    private Boolean requiereFoto;
    private Boolean activo;
}
