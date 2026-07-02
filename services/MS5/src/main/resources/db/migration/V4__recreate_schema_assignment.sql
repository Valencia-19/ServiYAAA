DROP TABLE IF EXISTS asignaciones;
DROP TABLE IF EXISTS config_reglas;

CREATE TABLE config_reglas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL,
    categoria_codigo VARCHAR(80) NULL,
    radio_inicial_km DECIMAL(10,2) NOT NULL,
    radio_maximo_km DECIMAL(10,2) NOT NULL,
    max_candidatos INT NOT NULL,
    timeout_alerta_segundos INT NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE asignacion_busquedas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    solicitud_id BIGINT NOT NULL,
    categoria_codigo VARCHAR(80) NOT NULL,
    servicio_codigo VARCHAR(80) NOT NULL,
    lat DECIMAL(10,7) NOT NULL,
    lng DECIMAL(10,7) NOT NULL,
    radio_actual_km DECIMAL(10,2) NOT NULL,
    intentos INT NOT NULL DEFAULT 0,
    total_candidatos INT NOT NULL DEFAULT 0,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE asignacion_candidatos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    busqueda_id BIGINT NOT NULL,
    tecnico_id BIGINT NOT NULL,
    distancia_km DECIMAL(10,2) NOT NULL,
    score_total DECIMAL(10,2) NOT NULL,
    estado VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_asignacion_candidatos_busqueda FOREIGN KEY (busqueda_id) REFERENCES asignacion_busquedas(id) ON DELETE CASCADE
);

CREATE TABLE asignacion_ofertas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    busqueda_id BIGINT NOT NULL,
    candidato_id BIGINT NOT NULL,
    solicitud_id BIGINT NOT NULL,
    tecnico_id BIGINT NOT NULL,
    estado VARCHAR(30) NOT NULL,
    enviada_at TIMESTAMP NULL DEFAULT NULL,
    vista_at TIMESTAMP NULL DEFAULT NULL,
    expira_at TIMESTAMP NULL DEFAULT NULL,
    respondida_at TIMESTAMP NULL DEFAULT NULL,
    respuesta_motivo VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_asignacion_ofertas_busqueda FOREIGN KEY (busqueda_id) REFERENCES asignacion_busquedas(id) ON DELETE CASCADE,
    CONSTRAINT fk_asignacion_ofertas_candidato FOREIGN KEY (candidato_id) REFERENCES asignacion_candidatos(id) ON DELETE CASCADE
);

CREATE TABLE asignaciones (
    id BIGINT NOT NULL AUTO_INCREMENT,
    solicitud_id BIGINT NOT NULL,
    tecnico_id BIGINT NOT NULL,
    oferta_id BIGINT NULL,
    estado VARCHAR(30) NOT NULL,
    distancia_km_aceptada DECIMAL(10,2) NULL,
    calificacion_tecnico_snapshot DECIMAL(10,2) NULL,
    fecha_asignacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cancelacion TIMESTAMP NULL DEFAULT NULL,
    motivo_cancelacion VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_asignaciones_solicitud UNIQUE (solicitud_id),
    CONSTRAINT fk_asignaciones_oferta FOREIGN KEY (oferta_id) REFERENCES asignacion_ofertas(id) ON DELETE SET NULL
);

CREATE TABLE asignacion_estado_historial (
    id BIGINT NOT NULL AUTO_INCREMENT,
    asignacion_id BIGINT NOT NULL,
    estado_anterior VARCHAR(30) NULL,
    estado_nuevo VARCHAR(30) NOT NULL,
    actor_tipo VARCHAR(30) NOT NULL,
    actor_id BIGINT NULL,
    motivo VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_historial_asignacion FOREIGN KEY (asignacion_id) REFERENCES asignaciones(id) ON DELETE CASCADE
);

INSERT INTO config_reglas (nombre, categoria_codigo, radio_inicial_km, radio_maximo_km, max_candidatos, timeout_alerta_segundos, activo)
VALUES ('DEFAULT_RULE', NULL, 5.0, 15.0, 10, 60, 1);
