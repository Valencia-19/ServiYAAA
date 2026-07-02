ALTER TABLE notificaciones
  ADD COLUMN auth_user_id BIGINT NULL AFTER id,
  ADD COLUMN tipo VARCHAR(100) NOT NULL DEFAULT 'GENERAL' AFTER canal,
  ADD COLUMN sent_at TIMESTAMP NULL AFTER created_at,
  ADD COLUMN read_at TIMESTAMP NULL AFTER sent_at,
  ADD INDEX idx_notif_auth_user (auth_user_id);

UPDATE notificaciones
SET tipo = 'PAGO_CONFIRMADO',
    sent_at = created_at
WHERE titulo = 'Pago registrado' AND estado = 'ENVIADA';
