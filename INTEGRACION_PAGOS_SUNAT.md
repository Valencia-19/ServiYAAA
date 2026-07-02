# Integración real de pagos y SUNAT

## Estado actual

El checkout de ServiYa funciona en modo de prueba con una experiencia cercana a producción. Registra operaciones, retiene el pago, genera un comprobante interno e impide almacenar el número completo de tarjeta o el CVV.

El comprobante generado todavía no es un comprobante electrónico aceptado por SUNAT.

## Para activar pagos reales

- Contratar una pasarela o adquirente con tokenización y ambiente sandbox.
- Usar formularios alojados o SDK de la pasarela para que ServiYa nunca procese datos sensibles de tarjeta.
- Configurar webhooks firmados, idempotencia y conciliación.
- Para QR Yape con confirmación automática, contratar una solución comercial compatible, por ejemplo POS/pasarela o Yape Empresa según disponibilidad contractual.

## Para emitir boletas y facturas electrónicas válidas

- ServiYa debe contar con RUC activo y condición de emisor electrónico.
- Elegir SEE SOL, Facturador SUNAT, sistema del contribuyente o un PSE/OSE.
- Configurar Clave SOL y, cuando corresponda, certificado digital.
- Generar el XML en el formato exigido, firmarlo y conservar la CDR de aceptación.
- Mantener series, correlativos, notas de crédito y comunicaciones de baja.

## Consulta de identidad

RENIEC no ofrece una consulta pública libre para autocompletar datos personales. Su servicio de Consulta en Línea requiere acceso autorizado y convenio. Hasta contar con ese acceso, DNI, nombres y dirección deben ser ingresados o confirmados por el cliente.

Como apoyo para el prototipo, MS6 incluye un adaptador opcional para Decolecta/APIS.NET.PE. Configuración:

```text
DECOLECTA_API_BASE_URL=https://api.decolecta.com
DECOLECTA_API_TOKEN=token-generado-en-decolecta
```

El navegador nunca recibe el token. Si el proveedor no está configurado o falla, el cliente puede continuar completando los datos manualmente.
