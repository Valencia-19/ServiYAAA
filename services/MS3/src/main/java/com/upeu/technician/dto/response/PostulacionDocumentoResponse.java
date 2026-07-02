package com.upeu.technician.dto.response;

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
public class PostulacionDocumentoResponse {
    private Long id;
    private Long postulacionId;
    private String tipoDocumento;
    private String archivoUrl;
    private String estado;
    private String observacion;
    private Instant createdAt;
}
