ALTER TABLE tecnicos
  ADD COLUMN auth_user_id BIGINT NULL AFTER id,
  ADD COLUMN cliente_id BIGINT NULL AFTER auth_user_id,
  ADD COLUMN postulacion_id BIGINT NULL AFTER cliente_id,
  ADD COLUMN descripcion TEXT NULL AFTER telefono,
  ADD COLUMN estado VARCHAR(30) NOT NULL DEFAULT 'ACTIVO' AFTER activo;

ALTER TABLE tecnicos
  ADD CONSTRAINT fk_tecnico_postulacion FOREIGN KEY (postulacion_id) REFERENCES postulaciones_tecnico (id);

ALTER TABLE tecnicos
  ADD UNIQUE KEY uq_tecnico_auth_user (auth_user_id);

CREATE INDEX idx_tecnico_cliente ON tecnicos (cliente_id);
