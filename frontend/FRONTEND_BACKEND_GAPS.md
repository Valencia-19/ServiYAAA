# Brechas entre frontend y backend

Este archivo registra funcionalidades visibles que todavia dependen de contratos incompletos
entre frontend y microservicios.

## MS2 User: identidad del cliente autenticado

MS2 expone operaciones por `clienteId`, pero no permite resolver de forma autenticada el perfil
asociado al JWT. Esto bloquea un flujo 100% confiable para perfil de cliente y pantallas que
necesitan ese ID.

Pantallas afectadas:

- Nueva solicitud.
- Perfil del cliente.
- Mis solicitudes.
- Historial de pagos.
- Resenas del cliente.

Contrato pendiente: una operacion autenticada que devuelva el cliente asociado al `uid` del JWT.
La ruta y la respuesta deben ser definidas por MS2 antes de eliminar los fallbacks locales.

## MS4 Service Request: listado del cliente

MS4 ya permite listar solicitudes con `GET /api/v1/solicitudes?clienteId=...`, pero el frontend
todavia necesita resolver con seguridad el `clienteId` asociado al JWT. Mientras MS2 no exponga
ese contrato autenticado, el historial depende de un ID local o de fallback.

Contrato pendiente: endpoint seguro para obtener el cliente autenticado y usar ese ID contra MS4.

## MS5 Assignment: flujo orientado al tecnico

MS5 ya dispone de un contrato minimo para el modulo tecnico:

- `GET /api/v1/asignaciones/ofertas/tecnico/{tecnicoId}`
- `GET /api/v1/asignaciones/tecnico/{tecnicoId}`
- `POST /api/v1/asignaciones/ofertas/{ofertaId}/aceptar`
- `POST /api/v1/asignaciones/ofertas/{ofertaId}/rechazar`

Pantallas conectadas:

- Ofertas de trabajo.
- Mis trabajos.
- Dashboard tecnico, para conteos y ofertas recientes.

Pendiente: enriquecer las respuestas con cliente, servicio, direccion, distrito, urgencia y pago
estimado, o crear un BFF/endpoint compuesto que una MS4 + MS5 + MS2 para la vista del tecnico.

## Funciones no priorizadas

- Notificaciones: MS8 tiene consulta, pero la UI completa quedo fuera de esta fase.
- Gestion administrativa de usuarios, pagos y estadisticas: no hay contrato acordado dentro del
  alcance MS1/MS3.

## Funciones conectadas

- Registro, login, refresh, logout, recuperacion de contrasena y sesion actual.
- Postulacion de tecnico, consulta de postulaciones propias y documentos por URL.
- Perfil tecnico, ubicacion, especialidades y disponibilidad.
- Ofertas y trabajos del tecnico desde MS5.
- Listado, detalle, aprobacion y rechazo de postulaciones por ADMIN.
