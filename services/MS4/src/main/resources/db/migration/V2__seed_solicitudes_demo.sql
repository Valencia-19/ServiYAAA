INSERT INTO solicitudes_servicio (cliente_id, descripcion, lat, lng, estado, tecnico_asignado_id, created_at, updated_at)
VALUES
  (101, 'Instalacion de luminaria', -12.0453000, -77.0311000, 'ASIGNADA', 1, CURRENT_TIMESTAMP, NULL),
  (102, 'Reparacion de griferia', -12.0478000, -77.0359000, 'CREADA', NULL, CURRENT_TIMESTAMP, NULL),
  (103, 'Mantenimiento electrico', -12.0415000, -77.0299000, 'ASIGNADA', 2, CURRENT_TIMESTAMP, NULL);
