package com.upeu.technician.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TecnicoAdminResumenResponse {
    private long totalTecnicos;
    private long tecnicosActivos;
    private long tecnicosInactivos;
    private long postulacionesPendientes;
    private long postulacionesAprobadas;
    private long postulacionesRechazadas;
}
