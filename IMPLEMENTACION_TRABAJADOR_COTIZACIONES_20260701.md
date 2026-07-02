# ServiYa — implementación del flujo de trabajadores y selección de técnicos

Fecha: 1 de julio de 2026

## Funciones implementadas

### Administración de trabajadores (MS1)

- El administrador puede crear, listar, activar y desactivar trabajadores.
- La contraseña temporal puede mostrarse u ocultarse durante la creación.
- El trabajador debe cambiar la contraseña temporal al iniciar sesión.
- El administrador puede restablecer una contraseña temporal.
- El cambio de correo se realiza mediante solicitud y aprobación administrativa.
- El administrador recibe una notificación cuando se solicita el cambio.
- Los trabajadores se desactivan; no se eliminan físicamente.

### Solicitudes y decisión de cotización (MS4)

- El cliente indica si requiere cotización.
- Las solicitudes con cotización pasan a revisión del trabajador.
- Las solicitudes sin cotización pasan a búsqueda de técnico por el cliente.
- La descripción y la dirección muestran validación y alerta si faltan.
- Se agregó un presupuesto referencial opcional.

### Favoritos (MS2)

- El cliente puede listar, agregar y retirar técnicos favoritos.
- La interfaz habilita guardar como favorito a un técnico que ya realizó un trabajo para ese cliente.

### Búsqueda, selección y control de agenda (MS5)

- Búsqueda paginada con texto, especialidad, distancia y calificación.
- Orden por cercanía y prioridad visual para favoritos.
- Comparación de hasta tres técnicos.
- Historial público de trabajos finalizados, sin datos privados del cliente.
- El cliente puede enviar una oferta directa en solicitudes sin cotización.
- El técnico debe aceptar o rechazar la oferta.
- Se impide aceptar dos asignaciones en la misma fecha y hora.
- El cliente puede reportar problemas con el técnico de una asignación propia.
- Trabajadores y administradores pueden revisar los reportes.

### Evaluación para cotizaciones (MS5)

- El trabajador puede buscar cotizadores compatibles y cercanos.
- Puede enviar una evaluación virtual o presencial.
- El técnico cotizador puede aceptar o rechazar la evaluación.
- La evaluación virtual lleva la solicitud a cotización pendiente.
- La evaluación presencial lleva la solicitud a visita requerida.

### Frontend y Gateway

- Paneles y rutas protegidas para administración, trabajador, cliente y técnico.
- Panel de seguridad para cambio obligatorio de contraseña y solicitud de correo.
- Formularios con aviso global, mensajes en línea y enfoque del primer campo inválido.
- Rutas y permisos agregados para trabajadores, favoritos, búsqueda, reportes y evaluaciones.
- Correcciones ortográficas en las pantallas involucradas.

### Pago anticipado y confirmación del cliente (MS4 y MS6)

- El pago total se habilita cuando el técnico acepta la asignación, antes de realizar el servicio.
- ServiYa registra el dinero como `RETENIDO`; no se liquida automáticamente por tiempo.
- El cliente confirma que el técnico realizó y solucionó el trabajo.
- La confirmación cambia el pago a `LIQUIDADO` y la solicitud a `FINALIZADA`.
- Los servicios sin cotización usan el precio fijo publicado en el catálogo de MS4.
- Se evita registrar más de un pago total activo para la misma solicitud.
- Yape, tarjeta y transferencia se muestran sin etiquetas de simulación en la interfaz.
- MS1, MS4 y MS6 fueron reiniciados y sus endpoints de salud respondieron `UP`.

### Checkout y comprobantes

- Los métodos de pago aparecen únicamente después de seleccionar una operación por pagar.
- Yape genera un QR con código de pago, solicitud, moneda y monto exacto.
- Tarjeta valida número mediante Luhn, vencimiento y CVV; el backend no recibe ni almacena el número completo ni el CVV.
- Transferencia solicita banco, titular y número de operación.
- El cliente elige boleta o factura y completa DNI/RUC, nombre o razón social, dirección y correo.
- Cada pago nuevo genera un comprobante ServiYa con serie y correlativo, imprimible o guardable como PDF.
- Las versiones antiguas de una cotización ya no reutilizan los controles del pago vigente.
- La emisión tributaria ante SUNAT queda separada hasta contar con RUC emisor, Clave SOL, certificado digital y la modalidad SEE/PSE/OSE elegida.
- El checkout incluye consulta opcional de DNI mediante Decolecta/APIS.NET.PE desde MS6; el token permanece exclusivamente en el backend.

### Detalle seguro para técnicos

- El botón `Ver detalles` de las ofertas consulta información real de MS4 mediante MS5.
- MS5 verifica que la oferta pertenezca al técnico autenticado.
- Se muestran servicio, categoría, descripción del problema, prioridad, presupuesto, fecha, distancia y archivos.
- La dirección exacta, referencia y coordenadas solo se muestran después de aceptar la oferta.
- La apertura queda registrada mediante `vistaAt`.
- La prueba integrada con la oferta 1 y solicitud 12 confirmó que el detalle y la descripción están disponibles.

## Verificación

- MS1: 5 pruebas aprobadas.
- MS2: 1 prueba aprobada.
- MS3: 3 pruebas aprobadas.
- MS4: 2 pruebas aprobadas.
- MS5: 1 prueba aprobada.
- MS6: 12 pruebas aprobadas.
- MS7: 1 prueba aprobada.
- MS8: 4 pruebas aprobadas.
- Gateway: 1 prueba aprobada.
- Total: 30 pruebas, 0 fallos y 0 errores.
- Angular 17: compilación de producción aprobada.
- Las migraciones nuevas de MS1, MS2, MS4 y MS5 fueron validadas en una instancia limpia de MySQL 8.4.

## Límites que no se inventaron

- El presupuesto del cliente es referencial. No se filtra por tarifa porque el modelo actual de técnicos no contiene una tarifa comparable.
- El bloqueo de agenda usa coincidencia exacta de fecha y hora. No se asumió una duración del servicio que el negocio aún no ha definido.
- MS3 y MS7 no fueron modificados para estas funciones.
- Aún falta una prueba integral con toda la infraestructura y los ocho microservicios activos simultáneamente.

## Desembolso verificado al técnico

- El pago anticipado permanece `RETENIDO` hasta que el cliente confirme que el trabajo fue solucionado.
- La confirmación actualiza la solicitud a `FINALIZADA` y cambia el pago a `DESEMBOLSO_PENDIENTE`; ya no se liquida automáticamente.
- Los trabajadores activos reciben una notificación. El primero que toma el caso queda registrado como responsable.
- Solo el trabajador responsable o un administrador puede registrar el número de operación y adjuntar el comprobante.
- Al finalizar, el pago cambia a `LIQUIDADO` y cliente y técnico reciben notificaciones.
- El técnico dispone de una vista **Mis pagos** con cuenta Yape o bancaria, movimientos y descarga del comprobante.
- Se agregó la migración Flyway V7 de MS6.

## Mejoras del cliente

- Favoritos permite guardar cualquier técnico visible y se corrigió el permiso de la ruta en MS2.
- **Nueva solicitud** y **Mis solicitudes** ahora muestran pasos, resumen, métricas y textos orientados al cliente.

## Verificación adicional del 2 de julio de 2026

- MS1: 5 pruebas aprobadas.
- MS2: 1 prueba aprobada.
- MS5: 1 prueba aprobada.
- MS6: 12 pruebas aprobadas.
- Gateway: 1 prueba aprobada.
- Total ejecutado en esta entrega: 20 pruebas backend, sin fallos.
- Angular: compilación de producción correcta.
- MySQL local de MS6 actualizado correctamente a Flyway V7.
- Favorito agregado mediante Gateway con un cliente autenticado.
- Cuentas Yape ficticias registradas para los seis técnicos de prueba.

## Corrección final de desembolsos

- La pantalla del trabajador muestra nombre e ID del técnico, método, destino, titular y documento antes del pago.
- El comprobante ya no se adjunta antes del desembolso: ServiYa lo genera automáticamente al liquidar.
- El técnico puede abrir, imprimir o guardar el comprobante desde **Mis pagos**.
- El pago de prueba #4 fue liquidado con el comprobante `DES-00000004` y la notificación se verificó en MS8.
- Se agregó Flyway V8 a MS6 para identificar comprobantes automáticos.
- La consulta DNI fue diagnosticada: MS6 no tiene `DECOLECTA_API_TOKEN` configurado. Se añadió `start-dev-con-dni.ps1` para solicitarlo de forma segura sin incluir secretos en Git.
