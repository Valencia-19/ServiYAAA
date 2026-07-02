CREATE TABLE cotizacion_evaluaciones (
  id BIGINT NOT NULL AUTO_INCREMENT,
  solicitud_id BIGINT NOT NULL,
  tecnico_id BIGINT NOT NULL,
  tipo VARCHAR(20) NOT NULL,
  estado VARCHAR(30) NOT NULL,
  enviada_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  respondida_at TIMESTAMP NULL,
  PRIMARY KEY (id),
  INDEX idx_evaluacion_solicitud (solicitud_id),
  INDEX idx_evaluacion_tecnico_estado (tecnico_id, estado)
);
