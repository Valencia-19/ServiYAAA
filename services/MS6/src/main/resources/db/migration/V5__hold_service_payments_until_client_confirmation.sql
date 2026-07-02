UPDATE pagos
SET estado = 'RETENIDO',
    liberacion_programada_at = NULL,
    updated_at = CURRENT_TIMESTAMP
WHERE tipo_pago IN ('TOTAL', 'SALDO', 'ADELANTO')
  AND estado IN ('CAPTURADO', 'LIBERACION_PENDIENTE', 'ADELANTO_PAGADO');
