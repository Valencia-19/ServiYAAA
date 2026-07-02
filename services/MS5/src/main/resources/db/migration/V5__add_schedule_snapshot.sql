ALTER TABLE asignaciones
  ADD COLUMN fecha_programada_snapshot TIMESTAMP NULL AFTER fecha_asignacion;

CREATE INDEX idx_asignacion_tecnico_agenda
  ON asignaciones (tecnico_id, fecha_programada_snapshot, estado);
