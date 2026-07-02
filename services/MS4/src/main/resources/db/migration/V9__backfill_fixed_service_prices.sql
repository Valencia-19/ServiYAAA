UPDATE solicitudes_servicio
SET precio_estimado = (
  SELECT sc.precio_base_referencial
  FROM servicios_catalogo sc
  WHERE sc.id = solicitudes_servicio.servicio_id
)
WHERE requiere_cotizacion = FALSE
  AND precio_estimado IS NULL
  AND EXISTS (
    SELECT 1
    FROM servicios_catalogo sc
    WHERE sc.id = solicitudes_servicio.servicio_id
      AND sc.precio_base_referencial IS NOT NULL
  );
