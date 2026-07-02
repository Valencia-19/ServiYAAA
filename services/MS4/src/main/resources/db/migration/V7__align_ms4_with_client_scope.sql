ALTER TABLE solicitudes_servicio
  ADD COLUMN cliente_auth_user_id BIGINT NULL AFTER cliente_id,
  ADD COLUMN asignacion_id BIGINT NULL AFTER tecnico_asignado_id,
  ADD COLUMN precio_estimado DECIMAL(12,2) NULL AFTER asignacion_id;

ALTER TABLE solicitudes_servicio
  ADD INDEX idx_solicitud_cliente_auth (cliente_auth_user_id);

UPDATE solicitudes_servicio
SET cliente_auth_user_id = cliente_id
WHERE cliente_auth_user_id IS NULL;

ALTER TABLE solicitud_archivos
  ADD COLUMN descripcion VARCHAR(255) NULL AFTER tamano_bytes,
  ADD COLUMN uploaded_by_auth_user_id BIGINT NULL AFTER descripcion;

ALTER TABLE solicitud_cancelaciones
  ADD COLUMN penalidad DECIMAL(12,2) NOT NULL DEFAULT 0.00 AFTER cancelado_por_id;

ALTER TABLE outbox_events
  ADD COLUMN topic VARCHAR(120) NOT NULL DEFAULT 'serviya.ms4.events' AFTER event_type,
  ADD COLUMN published_at TIMESTAMP NULL DEFAULT NULL AFTER payload;

CREATE TABLE inbox_consumed_events (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id CHAR(36) NOT NULL,
  aggregate_type VARCHAR(80) NOT NULL,
  aggregate_id VARCHAR(80) NOT NULL,
  consumed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_inbox_event_id (event_id),
  INDEX idx_inbox_aggregate (aggregate_type, aggregate_id)
);
