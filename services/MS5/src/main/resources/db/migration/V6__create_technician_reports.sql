CREATE TABLE tecnico_reportes (
  id BIGINT NOT NULL AUTO_INCREMENT,
  solicitud_id BIGINT NOT NULL,
  tecnico_id BIGINT NOT NULL,
  cliente_auth_user_id BIGINT NOT NULL,
  motivo VARCHAR(1000) NOT NULL,
  estado VARCHAR(30) NOT NULL DEFAULT 'ABIERTO',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  resolved_at TIMESTAMP NULL,
  resolved_by_auth_user_id BIGINT NULL,
  PRIMARY KEY (id),
  INDEX idx_reporte_solicitud (solicitud_id),
  INDEX idx_reporte_tecnico (tecnico_id),
  INDEX idx_reporte_estado (estado)
);
