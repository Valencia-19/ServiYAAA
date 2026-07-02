package com.upeu.technician.dto.request;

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
public class SubirDocumentoRequest {
    @NotBlank
    @Size(max = 80)
    private String tipoDocumento;

    /** URL del archivo ya subido (a un storage externo, p.ej. S3/GCS). MS3 no almacena binarios. */
    @NotBlank
    @Size(max = 500)
    private String archivoUrl;

    @Size(max = 255)
    private String observacion;
}
