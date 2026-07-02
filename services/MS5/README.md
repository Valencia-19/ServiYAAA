# Microservicio MS5 - Assignment (ms-assignment)

MS5 gestiona la autoasignacion de tecnicos a solicitudes de servicio. Consulta a `MS3` para obtener tecnicos cercanos y actualiza el estado de la solicitud en `MS4`.

---

## Estado actual

- API REST para autoasignacion de solicitudes.
- Persistencia en MySQL con Spring Data JPA.
- Migraciones con Flyway.
- Configuracion externa con Config Server.
- Registro y descubrimiento con Eureka.
- Enrutamiento por API Gateway mediante `lb://MS-ASSIGNMENT`.
- OpenFeign para llamadas a otros microservicios.
- Circuit Breaker con Resilience4j para llamadas Feign.
- Actuator con endpoint Prometheus.
- Logging con archivo local y trazabilidad por `X-Correlation-Id`.
- Documentacion OpenAPI con SpringDoc Swagger UI.

---

## Stack

- Java 17
- Spring Boot 3.5.x
- Spring Cloud 2025.x
- Maven
- MySQL 8.4
- Docker / Docker Compose
- Flyway
- OpenFeign
- Resilience4j Circuit Breaker
- Actuator + Micrometer Prometheus
- SpringDoc OpenAPI

---

## Puertos

| Componente | Puerto |
|---|---:|
| MS5 Assignment DEV | 8085 |
| MS5 Assignment PROD | 8087 |
| MySQL Assignment DEV | 3307 |
| MySQL Assignment PROD | 3308 |
| Config Server DEV | 7071 |
| Eureka DEV | 7081 |
| Gateway DEV | 7091 |

---

## Dependencias entre servicios

| Dependencia | Uso | Comportamiento si falla |
|---|---|---|
| MS3 `ms-technician` | Obtiene tecnicos cercanos para una solicitud. | Circuit Breaker devuelve lista vacia y puede disparar `AsignacionNoDisponibleException`. |
| MS4 `ms-service-request` | Actualiza el estado de la solicitud luego de asignar tecnico. | Circuit Breaker evita romper por completo la transaccion, pero la solicitud puede quedar sin sincronizar. |

---

## Endpoints

Base path:

```text
/api/v1/asignaciones
```

| Metodo | Ruta | Descripcion |
|---|---|---|
| POST | `/api/v1/asignaciones/auto/{solicitudId}` | Autoasigna un tecnico a la solicitud. |
| GET | `/api/v1/asignaciones/instancia` | Devuelve datos de la instancia actual registrada en Eureka. |

Ejemplos:

```text
POST http://localhost:7091/api/v1/asignaciones/auto/1
GET  http://localhost:7091/api/v1/asignaciones/instancia
```

---

## Circuit Breaker

El Circuit Breaker esta habilitado para OpenFeign:

```yaml
spring:
  cloud:
    openfeign:
      circuitbreaker:
        enabled: true
```

Instancias protegidas:

- `msTechnician`
- `msServiceRequest`

Configuracion principal:

- Ventana de llamadas: `10`
- Minimo de llamadas: `5`
- Umbral de fallos: `50%`
- Tiempo abierto: `10s`
- Half-open: `3` llamadas permitidas
- Timeout: `3s`

---

## Observabilidad

Actuator expone:

```text
http://localhost:8085/actuator/health
http://localhost:8085/actuator/prometheus
http://localhost:8085/actuator/metrics
```

Logs locales:

```text
./logs/ms-assignment.log
```

Header de trazabilidad:

```text
X-Correlation-Id
```

---

## Enlaces utiles en DEV

```text
Config MS5:       http://localhost:7071/ms-assignment/dev
Eureka:           http://localhost:7081/
Gateway:          http://localhost:7091/
Swagger MS5:      http://localhost:8085/swagger-ui/index.html
Swagger Gateway:  http://localhost:7091/swagger-ui/index.html?urls.primaryName=MS5%20Assignment
OpenAPI MS5:      http://localhost:8085/v3/api-docs
OpenAPI Gateway:  http://localhost:7091/docs/ms5/v3/api-docs
Health MS5:       http://localhost:8085/actuator/health
Metrics MS5:      http://localhost:8085/actuator/prometheus
```

---

## Ejecucion en DEV

1. Levantar Config Server, Registry Server y Gateway desde `infra`.

2. Levantar MySQL de MS5:

```bash
cd services/MS5
docker compose -f docker-compose-dev.yml up -d
```

3. Levantar MS5:

```bash
cd services/MS5
mvn spring-boot:run
```

4. Abrir Swagger:

```text
http://localhost:8085/swagger-ui/index.html
```

---

## Ejecucion en PROD

1. Crear o revisar `.env` desde `.env.example`.

2. Levantar infraestructura:

```bash
cd infra
docker compose up -d
```

3. Levantar MS5:

```bash
cd services/MS5
docker compose up -d
```

Variables principales:

```text
SPRING_PROFILES_ACTIVE=prod
CONFIG_SERVER_URL=http://config-server:7072
ASSIGNMENT_MYSQL_ROOT_PASSWORD=change-me-root-password
ASSIGNMENT_MYSQL_DATABASE=db_asignacion
ASSIGNMENT_DB_HOST=mysql-asignacion
ASSIGNMENT_DB_PORT=3306
ASSIGNMENT_DB_NAME=db_asignacion
ASSIGNMENT_DB_USERNAME=serviya_user
ASSIGNMENT_DB_PASSWORD=change-me-db-password
```

---

## Configuracion externa

Archivos en Config Server:

```text
infra/config-repo/ms-assignment-dev.yml
infra/config-repo/ms-assignment-prod.yml
```

---

## Verificacion rapida

Compilar:

```bash
mvn -DskipTests compile
```

Probar salud:

```bash
curl http://localhost:8085/actuator/health
```

Probar Swagger/OpenAPI:

```bash
curl http://localhost:8085/v3/api-docs
```

---

## Estado de avance

- [x] API REST de autoasignacion
- [x] Persistencia MySQL
- [x] Flyway
- [x] Config Server
- [x] Registry Server (Eureka)
- [x] API Gateway
- [x] Enrutamiento `lb://MS-ASSIGNMENT`
- [x] OpenFeign
- [x] Circuit Breaker con Resilience4j
- [x] Actuator + Prometheus
- [x] CorrelationIdFilter
- [ ] Integracion de seguridad real
JWT_SECRET=change-me-to-a-long-random-256-bit-secret
INTERNAL_SERVICE_TOKEN=change-me-internal-service-token