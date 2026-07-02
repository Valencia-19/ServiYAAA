CREATE TABLE postulaciones_tecnico (
  id BIGINT NOT NULL AUTO_INCREMENT,
  auth_user_id BIGINT NOT NULL,
  cliente_id BIGINT NULL,
  nombre_publico VARCHAR(150) NOT NULL,
  telefono_trabajo VARCHAR(50) NULL,
  nombre_comercial VARCHAR(150) NULL,
  experiencia_anios INT NULL,
  descripcion_experiencia TEXT NULL,
  estado VARCHAR(30) NOT NULL DEFAULT 'PENDIENTE',
  observacion_admin TEXT NULL,
  revisado_por_auth_user_id BIGINT NULL,
  fecha_postulacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_revision TIMESTAMP NULL DEFAULT NULL,
  PRIMARY KEY (id),
  INDEX idx_postulacion_auth_user (auth_user_id),
  INDEX idx_postulacion_estado (estado)
);

CREATE TABLE postulacion_documentos (
  id BIGINT NOT NULL AUTO_INCREMENT,
  postulacion_id BIGINT NOT NULL,
  tipo_documento VARCHAR(80) NOT NULL,
  archivo_url VARCHAR(500) NOT NULL,
  estado VARCHAR(30) NOT NULL DEFAULT 'PENDIENTE',
  observacion VARCHAR(255) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_documento_postulacion FOREIGN KEY (postulacion_id) REFERENCES postulaciones_tecnico (id),
  INDEX idx_documento_postulacion (postulacion_id)
);
