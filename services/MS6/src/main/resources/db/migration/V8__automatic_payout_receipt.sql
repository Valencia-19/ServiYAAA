ALTER TABLE pagos
  ADD COLUMN comprobante_desembolso_codigo VARCHAR(30) NULL AFTER numero_operacion_desembolso;

CREATE UNIQUE INDEX uq_pago_comprobante_desembolso_codigo
  ON pagos (comprobante_desembolso_codigo);
