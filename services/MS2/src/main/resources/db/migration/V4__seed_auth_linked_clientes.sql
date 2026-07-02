INSERT INTO clientes (id, nombre, email, telefono, direccion, foto_perfil_url, created_at, updated_at)
VALUES
  (2, 'Cliente Demo', 'cliente@serviya.local', '999888777', 'Av. Los Olivos 145, Lima', NULL, CURRENT_TIMESTAMP, NULL),
  (3, 'Tecnico Demo', 'tecnico@serviya.local', '988777666', 'Jr. Los Pinos 220, Lima', NULL, CURRENT_TIMESTAMP, NULL)
ON DUPLICATE KEY UPDATE
  nombre = VALUES(nombre),
  email = VALUES(email),
  telefono = VALUES(telefono),
  direccion = VALUES(direccion),
  foto_perfil_url = VALUES(foto_perfil_url);

INSERT INTO cliente_direcciones (cliente_id, alias, direccion_linea, referencia, distrito, provincia, departamento, lat, lng, es_principal, activo, created_at, updated_at)
SELECT 2, 'Casa', 'Av. Los Olivos 145', 'Frente al parque principal', 'Los Olivos', 'Lima', 'Lima', -12.0137000, -77.0752000, TRUE, TRUE, CURRENT_TIMESTAMP, NULL
WHERE NOT EXISTS (SELECT 1 FROM cliente_direcciones WHERE cliente_id = 2 AND alias = 'Casa');

INSERT INTO cliente_preferencias (cliente_id, idioma, acepta_terminos, notificaciones_push, created_at, updated_at)
SELECT 2, 'es', TRUE, TRUE, CURRENT_TIMESTAMP, NULL
WHERE NOT EXISTS (SELECT 1 FROM cliente_preferencias WHERE cliente_id = 2);
