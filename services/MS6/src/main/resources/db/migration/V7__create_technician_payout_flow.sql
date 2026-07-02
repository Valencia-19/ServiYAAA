CREATE TABLE cuentas_desembolso (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tecnico_id BIGINT NOT NULL,
  tecnico_auth_user_id BIGINT NOT NULL,
  metodo VARCHAR(30) NOT NULL,
  titular VARCHAR(150) NOT NULL,
  tipo_documento VARCHAR(10) NOT NULL,
  numero_documento VARCHAR(20) NOT NULL,
  telefono_yape VARCHAR(15) NULL,
  banco VARCHAR(100) NULL,
  numero_cuenta VARCHAR(30) NULL,
  cci VARCHAR(30) NULL,
  estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVA',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT uq_cuenta_desembolso_tecnico UNIQUE (tecnico_id),
  CONSTRAINT uq_cuenta_desembolso_auth UNIQUE (tecnico_auth_user_id)
);

ALTER TABLE pagos
  ADD COLUMN tecnico_auth_user_id BIGINT NULL AFTER tecnico_id,
  ADD COLUMN trabajador_auth_user_id BIGINT NULL AFTER tecnico_auth_user_id,
  ADD COLUMN cliente_confirmo_at TIMESTAMP NULL AFTER liberacion_programada_at,
  ADD COLUMN numero_operacion_desembolso VARCHAR(100) NULL AFTER cliente_confirmo_at,
  ADD COLUMN comprobante_desembolso_archivo VARCHAR(500) NULL AFTER numero_operacion_desembolso,
  ADD COLUMN observacion_desembolso VARCHAR(500) NULL AFTER comprobante_desembolso_archivo;

CREATE INDEX idx_pago_tecnico_auth ON pagos (tecnico_auth_user_id);
CREATE INDEX idx_pago_trabajador_auth ON pagos (trabajador_auth_user_id);
