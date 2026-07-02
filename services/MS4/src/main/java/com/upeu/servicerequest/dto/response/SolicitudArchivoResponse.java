package com.upeu.servicerequest.dto.response;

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
public class SolicitudArchivoResponse {
    private Long id;
    private Long solicitudId;
    private String nombre;
    private String tipo;
    private String archivoUrl;
    private Long tamanoBytes;
    private String descripcion;
    private Long uploadedByAuthUserId;
    private Instant createdAt;
}
