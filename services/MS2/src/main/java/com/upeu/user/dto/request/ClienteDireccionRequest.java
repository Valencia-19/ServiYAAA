package com.upeu.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClienteDireccionRequest {
    @Size(max = 80)
    private String alias;

    @NotBlank
    @Size(max = 255)
    private String direccionLinea;

    @Size(max = 255)
    private String referencia;

    @Size(max = 100)
    private String distrito;

    @Size(max = 100)
    private String provincia;

    @Size(max = 100)
    private String departamento;

    private Double lat;

    private Double lng;

    private Boolean esPrincipal = false;

    private Boolean activo = true;
}
