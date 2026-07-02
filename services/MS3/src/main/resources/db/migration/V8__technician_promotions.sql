CREATE TABLE tecnico_promociones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tecnico_id BIGINT NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    precio_promocional DECIMAL(12,2) NOT NULL,
    condiciones VARCHAR(500),
    valido_desde DATE NOT NULL,
    valido_hasta DATE NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    observacion_admin VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP NULL,
    CONSTRAINT fk_promocion_tecnico FOREIGN KEY (tecnico_id) REFERENCES tecnicos(id),
    INDEX idx_promocion_estado_vigencia (estado, valido_desde, valido_hasta),
    INDEX idx_promocion_tecnico (tecnico_id)
);
