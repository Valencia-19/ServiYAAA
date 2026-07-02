DELETE FROM solicitud_archivos;
DELETE FROM solicitud_estado_historial;
DELETE FROM solicitud_cancelaciones;
DELETE FROM outbox_events;
DELETE FROM solicitudes_servicio;
DELETE FROM servicios_catalogo;
DELETE FROM categorias_servicio;

ALTER TABLE categorias_servicio AUTO_INCREMENT = 1;
ALTER TABLE servicios_catalogo AUTO_INCREMENT = 1;
ALTER TABLE solicitudes_servicio AUTO_INCREMENT = 1;

INSERT INTO categorias_servicio (id, codigo, nombre, descripcion, activo, created_at)
VALUES
  (1, 'ELECTRICIDAD', 'Electricidad', 'Instalaciones, cortocircuitos y mantenimiento electrico.', TRUE, CURRENT_TIMESTAMP),
  (2, 'GASFITERIA', 'Gasfiteria', 'Fugas, tuberias y conexiones sanitarias.', TRUE, CURRENT_TIMESTAMP),
  (3, 'LIMPIEZA', 'Limpieza', 'Servicios de limpieza para hogar y oficina.', TRUE, CURRENT_TIMESTAMP);

INSERT INTO servicios_catalogo (id, categoria_id, codigo, nombre, descripcion, precio_base_referencial, requiere_foto, activo, created_at)
VALUES
  (1, 1, 'REVISION_TABLERO', 'Revision de tablero', 'Diagnostico y mantenimiento del tablero electrico.', 90.00, TRUE, TRUE, CURRENT_TIMESTAMP),
  (2, 1, 'INSTALACION_ILUMINACION', 'Instalacion de iluminacion', 'Montaje o reemplazo de luminarias.', 70.00, FALSE, TRUE, CURRENT_TIMESTAMP),
  (3, 2, 'REPARACION_FUGA', 'Reparacion de fuga', 'Correccion de fuga de agua visible o interna.', 85.00, TRUE, TRUE, CURRENT_TIMESTAMP),
  (4, 2, 'CAMBIO_GRIFO', 'Cambio de grifo', 'Instalacion de grifo o repuesto sanitario.', 55.00, FALSE, TRUE, CURRENT_TIMESTAMP),
  (5, 3, 'LIMPIEZA_SOFA', 'Limpieza de muebles', 'Limpieza especializada de sofa y tapiceria.', 120.00, TRUE, TRUE, CURRENT_TIMESTAMP),
  (6, 3, 'LIMPIEZA_GENERAL', 'Limpieza general', 'Limpieza integral por ambientes.', 140.00, FALSE, TRUE, CURRENT_TIMESTAMP);

INSERT INTO solicitudes_servicio (id, codigo, cliente_id, categoria_id, servicio_id, descripcion, direccion_texto, referencia, lat, lng, estado, prioridad, tecnico_asignado_id, fecha_programada, fecha_finalizacion, motivo_cancelacion, created_at, updated_at)
VALUES
  (1, 'SOL-1001', 101, 1, 1, 'El tablero principal hace chispas cuando enciendo la cocina.', 'Av. Los Olivos 145', 'Casa azul frente al parque', -12.0137000, -77.0752000, 'BUSCANDO_TECNICO', 'ALTA', NULL, DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 2 HOUR), NULL, NULL, CURRENT_TIMESTAMP, NULL),
  (2, 'SOL-1002', 101, 2, 3, 'Fuga de agua en el lavadero de la cocina.', 'Av. Los Olivos 145', 'Tocar timbre 2', -12.0137000, -77.0752000, 'CANCELADA', 'NORMAL', NULL, NULL, NULL, 'Se resolvio con tecnico de confianza.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (3, 'SOL-1003', 102, 3, 6, 'Necesito limpieza general antes del fin de semana.', 'Jr. Las Flores 889', 'Torre B dpto 302', -16.3989000, -71.5350000, 'EN_PROCESO', 'NORMAL', 7, DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 1 DAY), NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO solicitud_archivos (solicitud_id, nombre, tipo, archivo_url, tamano_bytes, created_at)
VALUES
  (1, 'tablero-cocina.jpg', 'image/jpeg', 'mock://tablero-cocina.jpg', 284220, CURRENT_TIMESTAMP),
  (2, 'fuga-lavadero.png', 'image/png', 'mock://fuga-lavadero.png', 198550, CURRENT_TIMESTAMP);

INSERT INTO solicitud_estado_historial (solicitud_id, estado_anterior, estado_nuevo, actor_tipo, actor_id, motivo, created_at)
VALUES
  (1, NULL, 'CREADA', 'CLIENTE', 101, 'Solicitud enviada desde app cliente.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 20 MINUTE)),
  (1, 'CREADA', 'BUSCANDO_TECNICO', 'SISTEMA', NULL, 'Pendiente de asignacion externa.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 18 MINUTE)),
  (2, NULL, 'CREADA', 'CLIENTE', 101, 'Solicitud enviada desde app cliente.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 3 HOUR)),
  (2, 'CREADA', 'CANCELADA', 'CLIENTE', 101, 'Se resolvio con tecnico de confianza.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 2 HOUR)),
  (3, NULL, 'CREADA', 'CLIENTE', 102, 'Solicitud programada.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 1 DAY)),
  (3, 'CREADA', 'ASIGNADA', 'SISTEMA', 7, 'Stub temporal de asignacion MS5.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 20 HOUR)),
  (3, 'ASIGNADA', 'EN_PROCESO', 'TECNICO', 7, 'Servicio iniciado.', DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 2 HOUR));

INSERT INTO solicitud_cancelaciones (solicitud_id, motivo, cancelado_por_tipo, cancelado_por_id, created_at)
VALUES
  (2, 'Se resolvio con tecnico de confianza.', 'CLIENTE', 101, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 2 HOUR));
