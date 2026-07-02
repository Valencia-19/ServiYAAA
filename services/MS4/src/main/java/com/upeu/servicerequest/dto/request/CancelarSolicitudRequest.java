package com.upeu.servicerequest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CancelarSolicitudRequest {
    @NotBlank
    @Size(max = 255)
    private String motivo;

    @NotBlank
    @Size(max = 30)
    private String canceladoPorTipo;

    @NotNull
    private Long canceladoPorId;
}
