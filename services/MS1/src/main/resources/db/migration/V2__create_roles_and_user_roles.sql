CREATE TABLE roles (
  id BIGINT NOT NULL AUTO_INCREMENT,
  codigo VARCHAR(30) NOT NULL,
  nombre VARCHAR(80) NOT NULL,
  activo BIT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_role_codigo (codigo)
);

CREATE TABLE auth_user_roles (
  id BIGINT NOT NULL AUTO_INCREMENT,
  auth_user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_user_role (auth_user_id, role_id),
  CONSTRAINT fk_user_roles_auth_user FOREIGN KEY (auth_user_id) REFERENCES auth_users (id),
  CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
);

INSERT INTO roles (codigo, nombre, activo) VALUES
  ('CLIENTE', 'Cliente', 1),
  ('TECNICO', 'Tecnico', 1),
  ('ADMIN', 'Administrador', 1);

-- Backfill: cada usuario existente conserva el rol que tenia en auth_users.role
INSERT INTO auth_user_roles (auth_user_id, role_id, assigned_at)
SELECT u.id, r.id, CURRENT_TIMESTAMP
FROM auth_users u
JOIN roles r ON r.codigo = UPPER(u.role)
WHERE NOT EXISTS (
  SELECT 1 FROM auth_user_roles aur WHERE aur.auth_user_id = u.id AND aur.role_id = r.id
);
