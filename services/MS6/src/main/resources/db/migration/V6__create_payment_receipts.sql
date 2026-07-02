ALTER TABLE pagos
  ADD COLUMN referencia_metodo VARCHAR(100) NULL AFTER metodo,
  ADD COLUMN titular_metodo VARCHAR(150) NULL AFTER referencia_metodo;

CREATE TABLE comprobantes_pago (
  id BIGINT NOT NULL AUTO_INCREMENT,
  pago_id BIGINT NOT NULL,
  tipo VARCHAR(20) NOT NULL,
  serie VARCHAR(10) NOT NULL,
  numero VARCHAR(20) NOT NULL,
  tipo_documento VARCHAR(10) NOT NULL,
  numero_documento VARCHAR(20) NOT NULL,
  nombre_receptor VARCHAR(200) NOT NULL,
  direccion_receptor VARCHAR(255) NULL,
  email_receptor VARCHAR(255) NULL,
  moneda CHAR(3) NOT NULL,
  total DECIMAL(12,2) NOT NULL,
  estado VARCHAR(30) NOT NULL,
  emitido_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT uq_comprobante_pago UNIQUE (pago_id),
  CONSTRAINT uq_comprobante_serie_numero UNIQUE (serie, numero),
  INDEX idx_comprobante_documento (tipo_documento, numero_documento)
);
