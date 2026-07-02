INSERT INTO solicitudes_servicio (
  id, codigo, cliente_id, categoria_id, servicio_id, descripcion, direccion_texto, referencia,
  lat, lng, estado, prioridad, tecnico_asignado_id, fecha_programada, fecha_finalizacion,
  motivo_cancelacion, created_at, updated_at
)
VALUES
  (10, 'SOL-2001', 2, 1, 1, 'El tablero principal hace chispas cuando enciendo la cocina.', 'Av. Los Olivos 145', 'Casa azul frente al parque', -12.0137000, -77.0752000, 'BUSCANDO_TECNICO', 'ALTA', NULL, DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 2 HOUR), NULL, NULL, CURRENT_TIMESTAMP, NULL),
  (11, 'SOL-2002', 2, 2, 3, 'Fuga de agua en el lavadero de la cocina.', 'Av. Los Olivos 145', 'Tocar timbre 2', -12.0137000, -77.0752000, 'CANCELADA', 'NORMAL', NULL, NULL, NULL, 'Se resolvio con tecnico de confianza.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON DUPLICATE KEY UPDATE
  descripcion = VALUES(descripcion),
  direccion_texto = VALUES(direccion_texto),
  referencia = VALUES(referencia),
  estado = VALUES(estado),
  prioridad = VALUES(prioridad),
  fecha_programada = VALUES(fecha_programada),
  motivo_cancelacion = VALUES(motivo_cancelacion),
  updated_at = VALUES(updated_at);

INSERT INTO solicitud_archivos (solicitud_id, nombre, tipo, archivo_url, tamano_bytes, created_at)
SELECT 10, 'tablero-cocina.jpg', 'image/jpeg', 'mock://tablero-cocina.jpg', 284220, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM solicitud_archivos WHERE solicitud_id = 10 AND nombre = 'tablero-cocina.jpg');

INSERT INTO solicitud_estado_historial (solicitud_id, estado_anterior, estado_nuevo, actor_tipo, actor_id, motivo, created_at)
SELECT 10, NULL, 'CREADA', 'CLIENTE', 2, 'Solicitud enviada desde app cliente.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 20 MINUTE)
WHERE NOT EXISTS (SELECT 1 FROM solicitud_estado_historial WHERE solicitud_id = 10 AND estado_nuevo = 'CREADA');

INSERT INTO solicitud_estado_historial (solicitud_id, estado_anterior, estado_nuevo, actor_tipo, actor_id, motivo, created_at)
SELECT 10, 'CREADA', 'BUSCANDO_TECNICO', 'SISTEMA', NULL, 'Pendiente de asignacion externa.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 18 MINUTE)
WHERE NOT EXISTS (SELECT 1 FROM solicitud_estado_historial WHERE solicitud_id = 10 AND estado_nuevo = 'BUSCANDO_TECNICO');

INSERT INTO solicitud_estado_historial (solicitud_id, estado_anterior, estado_nuevo, actor_tipo, actor_id, motivo, created_at)
SELECT 11, NULL, 'CREADA', 'CLIENTE', 2, 'Solicitud enviada desde app cliente.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 3 HOUR)
WHERE NOT EXISTS (SELECT 1 FROM solicitud_estado_historial WHERE solicitud_id = 11 AND estado_nuevo = 'CREADA');

INSERT INTO solicitud_estado_historial (solicitud_id, estado_anterior, estado_nuevo, actor_tipo, actor_id, motivo, created_at)
SELECT 11, 'CREADA', 'CANCELADA', 'CLIENTE', 2, 'Se resolvio con tecnico de confianza.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 2 HOUR)
WHERE NOT EXISTS (SELECT 1 FROM solicitud_estado_historial WHERE solicitud_id = 11 AND estado_nuevo = 'CANCELADA');

INSERT INTO solicitud_cancelaciones (solicitud_id, motivo, cancelado_por_tipo, cancelado_por_id, created_at)
SELECT 11, 'Se resolvio con tecnico de confianza.', 'CLIENTE', 2, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 2 HOUR)
WHERE NOT EXISTS (SELECT 1 FROM solicitud_cancelaciones WHERE solicitud_id = 11);
