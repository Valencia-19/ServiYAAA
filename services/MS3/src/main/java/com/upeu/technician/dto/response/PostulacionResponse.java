package com.upeu.technician.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostulacionResponse {
    private Long id;
    private Long authUserId;
    private Long clienteId;
    private String nombrePublico;
    private String telefonoTrabajo;
    private String nombreComercial;
    private Integer experienciaAnios;
    private String descripcionExperiencia;
    private String estado;
    private String observacionAdmin;
    private Long revisadoPorAuthUserId;
    private Instant fechaPostulacion;
    private Instant fechaRevision;
    private List<PostulacionDocumentoResponse> documentos;
}
