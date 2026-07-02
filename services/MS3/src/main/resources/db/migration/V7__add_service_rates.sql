ALTER TABLE tecnico_especialidades
    ADD COLUMN modalidad_precio VARCHAR(20) NOT NULL DEFAULT 'FIJO',
    ADD COLUMN precio_desde DECIMAL(12,2) NULL,
    ADD COLUMN tarifa_visita DECIMAL(12,2) NULL;
