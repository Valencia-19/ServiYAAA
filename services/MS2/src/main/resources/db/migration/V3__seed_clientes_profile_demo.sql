INSERT INTO clientes (id, nombre, email, telefono, direccion, foto_perfil_url, created_at, updated_at)
VALUES
  (101, 'Mayda Cliente', 'mayda@serviya.app', '987654321', 'Av. Los Olivos 145, Lima', NULL, CURRENT_TIMESTAMP, NULL),
  (102, 'Carla Navarro', 'carla@serviya.app', '955112233', 'Jr. Las Flores 889, Arequipa', NULL, CURRENT_TIMESTAMP, NULL)
ON DUPLICATE KEY UPDATE
  nombre = VALUES(nombre),
  telefono = VALUES(telefono),
  direccion = VALUES(direccion),
  foto_perfil_url = VALUES(foto_perfil_url);

INSERT INTO cliente_direcciones (cliente_id, alias, direccion_linea, referencia, distrito, provincia, departamento, lat, lng, es_principal, activo, created_at, updated_at)
SELECT 101, 'Casa', 'Av. Los Olivos 145', 'Frente al parque principal', 'Los Olivos', 'Lima', 'Lima', -12.0137000, -77.0752000, TRUE, TRUE, CURRENT_TIMESTAMP, NULL
WHERE NOT EXISTS (SELECT 1 FROM cliente_direcciones WHERE cliente_id = 101 AND alias = 'Casa');

INSERT INTO cliente_direcciones (cliente_id, alias, direccion_linea, referencia, distrito, provincia, departamento, lat, lng, es_principal, activo, created_at, updated_at)
SELECT 102, 'Departamento', 'Jr. Las Flores 889', 'Torre B dpto 302', 'Cercado', 'Arequipa', 'Arequipa', -16.3989000, -71.5350000, TRUE, TRUE, CURRENT_TIMESTAMP, NULL
WHERE NOT EXISTS (SELECT 1 FROM cliente_direcciones WHERE cliente_id = 102 AND alias = 'Departamento');

INSERT INTO cliente_preferencias (cliente_id, idioma, acepta_terminos, notificaciones_push, created_at, updated_at)
SELECT 101, 'es', TRUE, TRUE, CURRENT_TIMESTAMP, NULL
WHERE NOT EXISTS (SELECT 1 FROM cliente_preferencias WHERE cliente_id = 101);

INSERT INTO cliente_preferencias (cliente_id, idioma, acepta_terminos, notificaciones_push, created_at, updated_at)
SELECT 102, 'es', TRUE, FALSE, CURRENT_TIMESTAMP, NULL
WHERE NOT EXISTS (SELECT 1 FROM cliente_preferencias WHERE cliente_id = 102);
