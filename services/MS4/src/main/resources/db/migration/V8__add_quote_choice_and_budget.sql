ALTER TABLE solicitudes_servicio
  ADD COLUMN requiere_cotizacion BOOLEAN NOT NULL DEFAULT TRUE AFTER precio_estimado,
  ADD COLUMN presupuesto_cliente DECIMAL(12,2) NULL AFTER requiere_cotizacion;

UPDATE solicitudes_servicio
SET requiere_cotizacion = CASE
  WHEN estado IN ('EN_REVISION', 'VISITA_REQUERIDA', 'PENDIENTE_COTIZACION') THEN TRUE
  ELSE FALSE
END;
