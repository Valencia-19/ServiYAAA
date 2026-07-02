package com.upeu.servicerequest.entity;

/**
 * Estados admitidos por MS4. Los estados heredados se mantienen para que las
 * solicitudes y las integraciones existentes sigan siendo legibles durante la
 * migracion al flujo de cotizaciones.
 */
public enum EstadoSolicitud {
    CREADA,
    EN_REVISION,
    VISITA_REQUERIDA,
    PENDIENTE_COTIZACION,
    COTIZACION_ACEPTADA,
    BUSCANDO_TECNICO,
    ASIGNADA,
    EN_CAMINO,
    EN_PROCESO,
    FINALIZADA,
    CANCELADA
}
