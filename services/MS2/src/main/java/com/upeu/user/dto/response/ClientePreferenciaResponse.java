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
public class ClientePreferenciaResponse {
    private Long id;
    private Long clienteId;
    private String idioma;
    private Boolean aceptaTerminos;
    private Boolean notificacionesPush;
    private Instant createdAt;
    private Instant updatedAt;
}
