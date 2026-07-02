ALTER TABLE clientes
  ADD COLUMN auth_user_id BIGINT NULL AFTER id,
  ADD COLUMN nombres VARCHAR(120) NULL AFTER nombre,
  ADD COLUMN apellidos VARCHAR(120) NULL AFTER nombres,
  ADD COLUMN dni VARCHAR(20) NULL AFTER apellidos,
  ADD COLUMN email_contacto VARCHAR(255) NULL AFTER email,
  ADD COLUMN estado_perfil VARCHAR(30) NOT NULL DEFAULT 'COMPLETO' AFTER foto_perfil_url;

UPDATE clientes
SET
  nombres = COALESCE(NULLIF(nombres, ''), SUBSTRING_INDEX(nombre, ' ', 1)),
  apellidos = COALESCE(NULLIF(apellidos, ''), NULLIF(TRIM(SUBSTRING(nombre, LENGTH(SUBSTRING_INDEX(nombre, ' ', 1)) + 1)), '')),
  email_contacto = COALESCE(NULLIF(email_contacto, ''), email),
  estado_perfil = COALESCE(NULLIF(estado_perfil, ''), 'COMPLETO')
WHERE 1 = 1;

UPDATE clientes
SET auth_user_id = 2
WHERE email = 'cliente@serviya.local' AND auth_user_id IS NULL;

UPDATE clientes
SET auth_user_id = 3
WHERE email = 'tecnico@serviya.local' AND auth_user_id IS NULL;

UPDATE clientes
SET auth_user_id = id
WHERE auth_user_id IS NULL;

ALTER TABLE clientes
  ADD UNIQUE KEY uq_cliente_auth_user_id (auth_user_id);
