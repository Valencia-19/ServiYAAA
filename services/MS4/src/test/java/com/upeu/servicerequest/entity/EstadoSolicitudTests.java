package com.upeu.servicerequest.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EstadoSolicitudTests {

    @Test
    void containsQuotationWorkflowStates() {
        assertThat(EstadoSolicitud.values()).extracting(Enum::name).contains(
                "EN_REVISION",
                "VISITA_REQUERIDA",
                "PENDIENTE_COTIZACION",
                "COTIZACION_ACEPTADA",
                "ASIGNADA",
                "FINALIZADA"
        );
    }
}
