ALTER TABLE pagos
  MODIFY COLUMN tecnico_id BIGINT NULL,
  ADD COLUMN cliente_auth_user_id BIGINT NULL AFTER cliente_id,
  ADD COLUMN cotizacion_id BIGINT NULL AFTER tecnico_id,
  ADD COLUMN idempotency_key VARCHAR(100) NULL AFTER cotizacion_id,
  ADD COLUMN tipo_pago VARCHAR(30) NOT NULL DEFAULT 'TOTAL' AFTER idempotency_key,
  ADD COLUMN costo_pasarela DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER neto,
  ADD COLUMN moneda CHAR(3) NOT NULL DEFAULT 'PEN' AFTER costo_pasarela,
  ADD COLUMN liberacion_programada_at TIMESTAMP NULL AFTER updated_at,
  ADD COLUMN liquidado_at TIMESTAMP NULL AFTER liberacion_programada_at,
  ADD CONSTRAINT uq_pago_idempotency UNIQUE (idempotency_key),
  ADD INDEX idx_pago_cliente_auth (cliente_auth_user_id),
  ADD INDEX idx_pago_cotizacion (cotizacion_id);

UPDATE pagos
SET tipo_pago = 'TOTAL',
    moneda = 'PEN',
    costo_pasarela = 0.00,
    estado = CASE WHEN estado = 'PAGADO' THEN 'CAPTURADO' ELSE estado END;
