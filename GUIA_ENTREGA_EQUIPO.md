# Guía de entrega y arranque local de ServiYa

Esta guía contiene únicamente lo necesario para levantar y probar ServiYa en Windows usando el perfil `dev`.

## 1. Requisitos

- Java 17.
- Node.js 18 o superior.
- Docker Desktop con Docker Compose.
- Git.
- PowerShell 5.1 o superior.

Comprobar instalaciones:

```powershell
java -version
node --version
npm --version
docker version
docker compose version
git --version
```

No es obligatorio instalar Maven globalmente: el proyecto incluye Maven Wrapper. MS8 reutiliza el wrapper de MS6.

## 2. Variables de seguridad locales

Todos los microservicios y el Gateway deben usar el mismo `JWT_SECRET`, `JWT_ISSUER` e `INTERNAL_SERVICE_TOKEN`.

Ejecutar una sola vez en PowerShell:

```powershell
function New-RandomSecret([int]$Size = 48) {
    $bytes = New-Object byte[] $Size
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    [Convert]::ToBase64String($bytes)
}

[Environment]::SetEnvironmentVariable("JWT_SECRET", (New-RandomSecret 48), "User")
[Environment]::SetEnvironmentVariable("JWT_ISSUER", "serviya", "User")
[Environment]::SetEnvironmentVariable("INTERNAL_SERVICE_TOKEN", (New-RandomSecret 32), "User")
```

Después se deben cerrar y volver a abrir todas las terminales. Nunca se deben subir estos valores a Git.

En `dev` existen valores de respaldo, pero es preferible configurar secretos propios para evitar diferencias entre Gateway y microservicios.

## 3. Token opcional para consulta DNI

La consulta automática de DNI pertenece a MS6 y utiliza Decolecta. Los pagos, cotizaciones y comprobantes funcionan sin este token; solamente se desactiva el botón de búsqueda automática y los datos pueden completarse manualmente.

Procedimiento:

1. Registrarse o iniciar sesión en [Decolecta](https://decolecta.com/profile/).
2. Solicitar u obtener el token de acceso. El sitio oficial indica que el token se recibe por correo y puede regenerarse.
3. No compartirlo por chat ni incluirlo en archivos del proyecto.
4. Iniciar MS6 con el script seguro:

```powershell
cd .\services\MS6
Set-ExecutionPolicy -Scope Process Bypass
.\start-dev-con-dni.ps1
```

El script solicita el token sin mostrarlo y lo conserva únicamente durante la ejecución de MS6.

Importante: la [página oficial del servicio DNI](https://decolecta.com/services/1-api-reniec-dni.html) informa que la consulta pública fue descontinuada y que actualmente puede requerir un acuerdo privado y una finalidad legítima. Por ello, tener una cuenta general no garantiza acceso al endpoint DNI. Si Decolecta responde `401` o `403`, se debe contactar con el proveedor; ServiYa permite continuar ingresando los datos manualmente.

No se necesitan tokens de Culqi, Mercado Pago, Yape ni bancos porque los métodos de pago actuales son simulados.

## 4. Levantar las ocho bases MySQL

Abrir PowerShell en la carpeta raíz `ServiYaa` y ejecutar:

```powershell
docker compose -f .\services\MS1\docker-compose-dev.yml up -d
docker compose -f .\services\MS2\docker-compose-dev.yml up -d
docker compose -f .\services\MS3\docker-compose-dev.yml up -d
docker compose -f .\services\MS4\docker-compose-dev.yml up -d
docker compose -f .\services\MS5\docker-compose-dev.yml up -d
docker compose -f .\services\MS6\docker-compose-dev.yml up -d
docker compose -f .\services\MS7\docker-compose-dev.yml up -d
docker compose -f .\services\MS8\docker-compose-dev.yml up -d

docker ps
```

Esperar hasta que MySQL termine de iniciar. Flyway crea y actualiza las tablas al levantar cada microservicio.

No usar `docker compose down -v` salvo que se quiera borrar definitivamente toda la información local.

## 5. Levantar la infraestructura

Usar tres terminales separadas y respetar el orden.

Terminal 1 — Config Server:

```powershell
cd .\infra\config-server
.\mvnw.cmd spring-boot:run
```

Comprobar `http://localhost:7071/actuator/health`.

Terminal 2 — Eureka:

```powershell
cd .\infra\registry-server
.\mvnw.cmd spring-boot:run
```

Comprobar `http://localhost:7081/actuator/health` y `http://localhost:7081`.

Terminal 3 — Gateway:

```powershell
cd .\infra\gateway
.\mvnw.cmd spring-boot:run
```

Comprobar `http://localhost:7091/actuator/health`.

## 6. Levantar los microservicios

Abrir una terminal por microservicio desde la raíz `ServiYaa`:

```powershell
cd .\services\MS1
.\mvnw.cmd spring-boot:run
```

Repetir el mismo comando en `MS2`, `MS3`, `MS4`, `MS5` y `MS7`.

Para MS6 sin consulta DNI:

```powershell
cd .\services\MS6
.\mvnw.cmd spring-boot:run
```

Para MS6 con consulta DNI, usar `start-dev-con-dni.ps1` como se explicó anteriormente.

MS8 no contiene `mvnw.cmd`; desde su carpeta se reutiliza el wrapper de MS6:

```powershell
cd .\services\MS8
..\MS6\mvnw.cmd spring-boot:run
```

## 7. Levantar Angular

En otra terminal:

```powershell
cd .\frontend
npm install
npm start
```

Abrir `http://localhost:4200`. El frontend consume exclusivamente `http://localhost:7091/api/v1` mediante el Gateway.

Si PowerShell bloquea `npm`, utilizar `npm.cmd install` y `npm.cmd start`.

## 8. Puertos

| Componente | Puerto |
|---|---:|
| Config Server | 7071 |
| Eureka | 7081 |
| Gateway | 7091 |
| MS1 Auth | 8081 |
| MS2 User | 8082 |
| MS3 Technician | 8083 |
| MS4 Service Request | 8084 |
| MS5 Assignment | 8085 |
| MS6 Payment | 8086 |
| MS7 Review | 8087 |
| MS8 Notification | 8088 |
| Angular | 4200 |
| MySQL MS1 | 3310 |
| MySQL MS2 | 3312 |
| MySQL MS3 | 3313 |
| MySQL MS4 | 3314 |
| MySQL MS5 | 3307 |
| MySQL MS6 | 3316 |
| MySQL MS7 | 3317 |
| MySQL MS8 | 3318 |

## 9. Verificación rápida

Con todos los procesos iniciados:

```powershell
$ports = 7071,7081,7091,8081,8082,8083,8084,8085,8086,8087,8088

foreach ($port in $ports) {
    try {
        $health = Invoke-RestMethod "http://localhost:$port/actuator/health" -TimeoutSec 5
        "Puerto $port : $($health.status)"
    }
    catch {
        "Puerto $port : ERROR"
    }
}
```

Todos deben responder `UP`. En Eureka deben aparecer los ocho microservicios y el Gateway.

Compilación del frontend:

```powershell
cd .\frontend
npm run build
```

Pruebas de un microservicio:

```powershell
cd .\services\MS6
.\mvnw.cmd test
```

## 10. Cuentas disponibles en una base limpia

MS1 crea estas cuentas únicamente con el perfil `dev`:

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@serviya.local` | `admin123` |
| Cliente | `cliente@serviya.local` | `cliente123` |
| Cliente + rol técnico | `tecnico@serviya.local` | `tecnico123` |

La cuenta `tecnico@serviya.local` posee el rol, pero una base MS3 completamente limpia puede no contener todavía su perfil técnico vinculado. El flujo correcto para crear técnicos completos es:

1. Registrar o usar una cuenta cliente.
2. Enviar la postulación con documento.
3. Ingresar como administrador y aprobarla.
4. Cerrar sesión e ingresar nuevamente para recibir el JWT con rol `TECNICO`.
5. Completar especialidad, ubicación, disponibilidad y cuenta de desembolso.

Los trabajadores se crean desde el apartado administrativo **Crear trabajador**. Su contraseña inicial es temporal y deben cambiarla en el primer ingreso.

Los seis técnicos y las cuentas de trabajador creadas durante nuestras pruebas estaban almacenados en el MySQL local original. No forman parte del código ni aparecerán en una instalación limpia.

## 11. Prueba funcional mínima

1. Ingresar como administrador y crear un trabajador.
2. Registrar un cliente y completar su perfil y dirección.
3. Crear una solicitud sin cotización, buscar y seleccionar un técnico; o crear una solicitud con cotización para que la revise el trabajador.
4. Aceptar la asignación como técnico.
5. Realizar el pago anticipado como cliente.
6. Confirmar el trabajo terminado; la solicitud debe pasar a `FINALIZADA` y el pago a `DESEMBOLSO_PENDIENTE`.
7. Ingresar como trabajador, tomar el desembolso y verificar los datos bancarios o Yape del técnico. ServiYa genera automáticamente el número de operación y el comprobante.
8. Verificar que el pago quede `LIQUIDADO`, que se genere el comprobante y que el técnico reciba la notificación.
9. Ingresar como técnico y abrir el comprobante desde **Mis pagos**.

Pruebas adicionales recomendadas:

1. Como trabajador, abrir **Mi asistencia** y marcar entrada; volver a marcar para registrar salida. El horario configurado es de 08:00 a 18:00.
2. Como administrador, abrir **Personal y planilla**, definir el sueldo mensual, revisar tardanzas/horas extra y registrar cada pago quincenal. El importe de cada quincena es la mitad del sueldo mensual.
3. Como técnico, crear una promoción con fechas vigentes.
4. Como administrador, aprobarla desde **Promociones**. La publicación debe aparecer para los clientes y generar una notificación para cada uno.
5. Como cliente, confirmar que solo se muestren promociones aprobadas y vigentes.

## 12. Pruebas automatizadas completas

Desde la raíz `ServiYaa`, ejecutar cada módulo por separado. MS8 reutiliza el wrapper de MS6:

```powershell
cd .\services\MS1; .\mvnw.cmd test; cd ..\..
cd .\services\MS2; .\mvnw.cmd test; cd ..\..
cd .\services\MS3; .\mvnw.cmd test; cd ..\..
cd .\services\MS4; .\mvnw.cmd test; cd ..\..
cd .\services\MS5; .\mvnw.cmd test; cd ..\..
cd .\services\MS6; .\mvnw.cmd test; cd ..\..
cd .\services\MS7; .\mvnw.cmd test; cd ..\..
cd .\services\MS8; ..\MS6\mvnw.cmd test; cd ..\..
cd .\infra\gateway; .\mvnw.cmd test; cd ..\..
cd .\frontend; npm run build; cd ..
```

La versión entregada el 2 de julio de 2026 pasó 29 pruebas de microservicios, 1 prueba del Gateway y la compilación de Angular, sin fallos.

## 13. Errores frecuentes

- **`mvnw.cmd no se reconoce`**: la terminal está en una carpeta incorrecta. Entrar al módulo correspondiente antes de ejecutar el wrapper.
- **Puerto ocupado**: localizar el proceso con `Get-NetTCPConnection -LocalPort PUERTO -State Listen` y cerrar solamente el proceso correspondiente.
- **MS6 devuelve 503 al buscar DNI**: se inició sin token. Reiniciarlo mediante `start-dev-con-dni.ps1`.
- **Decolecta devuelve 401/403**: token vencido, revocado o sin autorización privada para DNI.
- **Un microservicio no conecta con MySQL**: verificar `docker ps`, el puerto de su base y esperar a que el contenedor termine de iniciar.
- **El Gateway devuelve 503**: comprobar Eureka y confirmar que el microservicio solicitado figure registrado.
- **Cambios del frontend no aparecen**: recargar con `Ctrl + F5`.

## 14. Observabilidad opcional

```powershell
cd .\observability
docker compose -f .\docker-compose-dev.yml up -d
```

- Prometheus: `http://localhost:19090`
- Loki: `http://localhost:13100`
- Grafana: `http://localhost:13000` — usuario `admin`, contraseña `admin`.

La observabilidad no es obligatoria para probar el flujo funcional.
