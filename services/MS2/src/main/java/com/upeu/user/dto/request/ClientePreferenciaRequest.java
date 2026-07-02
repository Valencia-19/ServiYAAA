package com.upeu.user.dto.request;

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
public class ClientePreferenciaRequest {
    @NotBlank
    @Size(max = 10)
    private String idioma;

    @NotNull
    private Boolean aceptaTerminos;

    @NotNull
    private Boolean notificacionesPush;
}
