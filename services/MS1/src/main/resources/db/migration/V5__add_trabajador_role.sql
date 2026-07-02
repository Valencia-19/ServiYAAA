INSERT INTO roles (codigo, nombre, activo)
SELECT 'TRABAJADOR', 'Trabajador de ServiYa', 1
WHERE NOT EXISTS (
  SELECT 1 FROM roles WHERE codigo = 'TRABAJADOR'
);
