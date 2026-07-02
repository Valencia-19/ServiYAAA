# Microservicio MS8 - Notification

MS8 administra la bandeja de notificaciones internas de ServiYa. La primera entrega prioriza avisos dentro de la aplicacion; email, SMS, push y WhatsApp quedan como canales externos pendientes de proveedor.

## Funciones implementadas

- Creacion interna protegida mediante `X-Internal-Token`.
- Asociación opcional mediante `authUserId`.
- Bandeja segura del usuario autenticado.
- Notificaciones `APP` disponibles inmediatamente.
- Canales externos almacenados como `PENDIENTE`, sin afirmar falsamente que fueron enviados.
- Marcado de notificaciones como leidas.
- Integracion actual con MS1 y MS6.

## Endpoints

| Metodo | Ruta | Descripcion |
|---|---|---|
| POST | `/api/v1/notificaciones` | Crea un aviso interno; reservado para ADMIN o servicio interno. |
| GET | `/api/v1/notificaciones/me` | Bandeja del usuario identificado por el claim `uid`. |
| GET | `/api/v1/notificaciones/{id}` | Consulta por ID. |
| GET | `/api/v1/notificaciones?destinatario=...` | Compatibilidad; un usuario solo puede consultar su propio destinatario. |
| PATCH | `/api/v1/notificaciones/{id}/leida` | Marca como leida una notificacion propia. |

Ejemplo de llamada interna:

```json
{
  "authUserId": 101,
  "destinatario": "auth-user-101",
  "canal": "APP",
  "tipo": "COTIZACION_RECIBIDA",
  "titulo": "Nueva cotizacion",
  "mensaje": "ServiYa registro una cotizacion para tu solicitud"
}
```

## Estados

- `PENDIENTE`: espera que un proveedor externo procese el mensaje.
- `ENVIADA`: aviso APP disponible en la bandeja.
- `LEIDA`: el usuario abrio o marco el aviso.
- `FALLIDA` y `CANCELADA`: reservados para la futura integracion de proveedores.

## Ejecucion

MS8 utiliza Java 17, MySQL 8.4, Flyway, Config Server y Eureka.

```powershell
cd services/MS8
..\MS6\mvnw.cmd test
..\MS6\mvnw.cmd spring-boot:run
```

El ZIP original no incluye `mvnw.cmd` en MS8; mientras se normaliza el repositorio se puede reutilizar el wrapper de MS6 como muestran los comandos.

## Migraciones nuevas

- `V3__extend_notificaciones_in_app.sql`: agrega identidad del usuario, tipo, fecha de envio y fecha de lectura.

## Pendientes compartidos

- MS1 debe emitir el rol `TRABAJADOR`.
- El Gateway debe permitir las rutas de cotizaciones y los permisos de trabajador.
- El frontend debe consumir `/api/v1/notificaciones/me`.
- Kafka/outbox/inbox y proveedores externos se implementaran en una fase posterior.
