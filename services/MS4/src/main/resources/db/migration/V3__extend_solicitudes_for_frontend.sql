ALTER TABLE solicitudes_servicio
  ADD COLUMN codigo VARCHAR(30) NULL AFTER id,
  ADD COLUMN categoria_id BIGINT NULL AFTER cliente_id,
  ADD COLUMN servicio_id BIGINT NULL AFTER categoria_id,
  ADD COLUMN direccion_texto VARCHAR(255) NULL AFTER descripcion,
  ADD COLUMN referencia VARCHAR(255) NULL AFTER direccion_texto,
  ADD COLUMN prioridad VARCHAR(20) NULL AFTER estado,
  ADD COLUMN fecha_programada TIMESTAMP NULL AFTER tecnico_asignado_id,
  ADD COLUMN fecha_finalizacion TIMESTAMP NULL AFTER fecha_programada,
  ADD COLUMN motivo_cancelacion VARCHAR(255) NULL AFTER fecha_finalizacion;

ALTER TABLE solicitudes_servicio
  ADD UNIQUE KEY uq_solicitud_codigo (codigo),
  ADD INDEX idx_solicitud_categoria (categoria_id),
  ADD INDEX idx_solicitud_servicio (servicio_id);
