CREATE TABLE cliente_tecnicos_favoritos (
  id BIGINT NOT NULL AUTO_INCREMENT,
  cliente_id BIGINT NOT NULL,
  tecnico_id BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT uq_cliente_tecnico_favorito UNIQUE (cliente_id, tecnico_id),
  INDEX idx_favorito_cliente (cliente_id),
  INDEX idx_favorito_tecnico (tecnico_id),
  CONSTRAINT fk_favorito_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id) ON DELETE CASCADE
);
