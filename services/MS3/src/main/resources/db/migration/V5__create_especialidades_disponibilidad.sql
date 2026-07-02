CREATE TABLE tecnico_especialidades (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tecnico_id BIGINT NOT NULL,
  categoria_codigo VARCHAR(80) NOT NULL,
  servicio_codigo VARCHAR(80) NULL,
  experiencia_anios INT NULL,
  activo BIT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_especialidad_tecnico FOREIGN KEY (tecnico_id) REFERENCES tecnicos (id),
  UNIQUE KEY uq_tecnico_categoria_servicio (tecnico_id, categoria_codigo, servicio_codigo)
);

CREATE TABLE tecnico_disponibilidad (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tecnico_id BIGINT NOT NULL,
  dia_semana TINYINT NOT NULL,
  hora_inicio TIME NOT NULL,
  hora_fin TIME NOT NULL,
  activo BIT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_disponibilidad_tecnico FOREIGN KEY (tecnico_id) REFERENCES tecnicos (id),
  INDEX idx_disponibilidad_tecnico (tecnico_id)
);
