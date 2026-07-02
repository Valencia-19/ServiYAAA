# Mejoras integrales incluidas

Documento breve para identificar lo que debe validarse al integrar esta entrega.

## Seguridad y administración

- Contraseñas con opción mostrar/ocultar en registro y creación de trabajadores.
- El cambio de contraseña se detiene si la contraseña actual es incorrecta.
- Directorio administrativo de clientes, técnicos y trabajadores con activación/desactivación; las contraseñas nunca se muestran.
- Contraseña temporal obligatoria para trabajadores y solicitud controlada de cambio de correo.

## Clientes y técnicos

- Perfil y ubicación simplificados: latitud y longitud ya no se muestran al cliente.
- Vista previa, reemplazo y eliminación de archivos antes de enviar solicitudes o postulaciones.
- Seguimiento de postulaciones con aprobación, rechazo y observaciones.
- Búsqueda paginada, favoritos, comparación con distancia, precio, reseñas e historial.
- Reseñas vinculadas únicamente a solicitudes finalizadas del cliente.

## Cotizaciones y pagos

- El técnico ve el alcance, evidencias y cotización antes de aceptar.
- Se exige una cuenta de desembolso activa antes de aceptar trabajos.
- Visita técnica pagada primero y pago total anticipado después de aceptar la cotización.
- El número de operación del desembolso y el comprobante se generan automáticamente.
- Paneles de pagos para cliente, técnico, trabajador y control financiero para administrador.

## Personal y promociones

- Sueldo mensual definido por el administrador y pago quincenal equivalente a la mitad del sueldo.
- Horario de 08:00 a 18:00, registro de entrada/salida, tardanzas y horas extra.
- Promociones creadas por técnicos, aprobadas por el administrador y notificadas a todos los clientes.
- Notificaciones con prioridad visual y acceso directo a la sección correspondiente.

## Base de datos

- MS1 Flyway V7: personal, asistencia y planilla.
- MS3 Flyway V7: precios por especialidad.
- MS3 Flyway V8: promociones de técnicos.
- MS4 migración para evidencias reales.
- MS7 Flyway V3: una reseña por solicitud.
- MS8 Flyway V4: prioridad y enlace de acción de notificaciones.
