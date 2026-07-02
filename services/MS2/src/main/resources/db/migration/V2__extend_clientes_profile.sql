ALTER TABLE clientes
  ADD COLUMN foto_perfil_url VARCHAR(500) NULL AFTER direccion;

CREATE TABLE cliente_direcciones (
  id BIGINT NOT NULL AUTO_INCREMENT,
  cliente_id BIGINT NOT NULL,
  alias VARCHAR(80) NULL,
  direccion_linea VARCHAR(255) NOT NULL,
  referencia VARCHAR(255) NULL,
  distrito VARCHAR(100) NULL,
  provincia VARCHAR(100) NULL,
  departamento VARCHAR(100) NULL,
  lat DOUBLE NULL,
  lng DOUBLE NULL,
  es_principal BOOLEAN NOT NULL DEFAULT FALSE,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_cliente_direcciones_cliente (cliente_id),
  CONSTRAINT fk_cliente_direcciones_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id) ON DELETE CASCADE
);

CREATE TABLE cliente_preferencias (
  id BIGINT NOT NULL AUTO_INCREMENT,
  cliente_id BIGINT NOT NULL,
  idioma VARCHAR(10) NOT NULL DEFAULT 'es',
  acepta_terminos BOOLEAN NOT NULL DEFAULT FALSE,
  notificaciones_push BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_cliente_preferencias_cliente (cliente_id),
  CONSTRAINT fk_cliente_preferencias_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id) ON DELETE CASCADE
);
