CREATE TABLE categorias_servicio (
  id BIGINT NOT NULL AUTO_INCREMENT,
  codigo VARCHAR(80) NOT NULL,
  nombre VARCHAR(120) NOT NULL,
  descripcion VARCHAR(500) NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_categorias_codigo (codigo)
);

CREATE TABLE servicios_catalogo (
  id BIGINT NOT NULL AUTO_INCREMENT,
  categoria_id BIGINT NOT NULL,
  codigo VARCHAR(80) NOT NULL,
  nombre VARCHAR(150) NOT NULL,
  descripcion VARCHAR(800) NULL,
  precio_base_referencial DECIMAL(12,2) NULL,
  requiere_foto BOOLEAN NOT NULL DEFAULT FALSE,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_servicios_codigo (codigo),
  INDEX idx_servicios_categoria (categoria_id),
  CONSTRAINT fk_servicios_categoria FOREIGN KEY (categoria_id) REFERENCES categorias_servicio (id)
);

ALTER TABLE solicitudes_servicio
  ADD CONSTRAINT fk_solicitudes_categoria FOREIGN KEY (categoria_id) REFERENCES categorias_servicio (id),
  ADD CONSTRAINT fk_solicitudes_servicio FOREIGN KEY (servicio_id) REFERENCES servicios_catalogo (id);

CREATE TABLE solicitud_archivos (
  id BIGINT NOT NULL AUTO_INCREMENT,
  solicitud_id BIGINT NOT NULL,
  nombre VARCHAR(180) NOT NULL,
  tipo VARCHAR(60) NOT NULL,
  archivo_url VARCHAR(500) NOT NULL,
  tamano_bytes BIGINT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_solicitud_archivos_solicitud (solicitud_id),
  CONSTRAINT fk_solicitud_archivos_solicitud FOREIGN KEY (solicitud_id) REFERENCES solicitudes_servicio (id) ON DELETE CASCADE
);

CREATE TABLE solicitud_estado_historial (
  id BIGINT NOT NULL AUTO_INCREMENT,
  solicitud_id BIGINT NOT NULL,
  estado_anterior VARCHAR(30) NULL,
  estado_nuevo VARCHAR(30) NOT NULL,
  actor_tipo VARCHAR(30) NOT NULL,
  actor_id BIGINT NULL,
  motivo VARCHAR(255) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_solicitud_historial_solicitud (solicitud_id),
  CONSTRAINT fk_solicitud_historial_solicitud FOREIGN KEY (solicitud_id) REFERENCES solicitudes_servicio (id) ON DELETE CASCADE
);

CREATE TABLE solicitud_cancelaciones (
  id BIGINT NOT NULL AUTO_INCREMENT,
  solicitud_id BIGINT NOT NULL,
  motivo VARCHAR(255) NOT NULL,
  cancelado_por_tipo VARCHAR(30) NOT NULL,
  cancelado_por_id BIGINT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_solicitud_cancelaciones_solicitud (solicitud_id),
  CONSTRAINT fk_solicitud_cancelacion_solicitud FOREIGN KEY (solicitud_id) REFERENCES solicitudes_servicio (id) ON DELETE CASCADE
);

CREATE TABLE outbox_events (
  event_id CHAR(36) NOT NULL,
  aggregate_type VARCHAR(80) NOT NULL,
  aggregate_id VARCHAR(80) NOT NULL,
  event_type VARCHAR(120) NOT NULL,
  payload LONGTEXT NOT NULL,
  status VARCHAR(30) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (event_id),
  INDEX idx_outbox_status (status),
  INDEX idx_outbox_aggregate (aggregate_type, aggregate_id)
);
