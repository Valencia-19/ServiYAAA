# ServiYa — Frontend (Angular 17, standalone)

Frontend de ServiYa construido contra el backend real (MS1 Auth + MS3 Technician, vía Gateway).
Ver `FRONTEND_BACKEND_GAPS.md` para las secciones que están a la espera de endpoints que aún
no existen en el backend.

## Requisitos

- Node.js 18+ (probado con Node 22)
- El backend completo corriendo (Gateway en `http://localhost:7091` por defecto)

## Instalación y ejecución

```bash
cd frontend
npm install
npm start
```

La app queda disponible en `http://localhost:4200`. El `apiBaseUrl` para desarrollo está en
`src/environments/environment.development.ts` y apunta a `http://localhost:7091/api/v1`
(el Gateway). Si tu Gateway corre en otro puerto, edita ese archivo.

## Build de producción

```bash
npm run build:prod
```

Genera los archivos en `dist/serviya-frontend`. En producción, `apiBaseUrl` es `/api/v1`
(relativo), pensado para servirse detrás del mismo dominio que el Gateway o un reverse proxy.

## Usuarios de prueba (sembrados por `DataInitializer`, perfil `dev`, en MS1)

| Email | Password | Rol |
|---|---|---|
| `admin@serviya.local` | `admin123` | ADMIN |
| `cliente@serviya.local` | `cliente123` | CLIENTE |
| `tecnico@serviya.local` | `tecnico123` | CLIENTE + TECNICO |

## Arquitectura

- **Standalone components** en toda la app (sin NgModules).
- **Signals** para estado de sesión (`AuthService`), toasts y estado local de componentes.
- **Lazy loading** de cada pantalla vía `loadComponent` en `app.routes.ts`.
- **Interceptores funcionales**: `authInterceptor` (adjunta JWT) y `refreshOn401Interceptor`
  (comparte una sola renovación ante 401 concurrentes y reintenta cada petición una vez).
- **Guards funcionales**: `authGuard`, `guestGuard`, `roleGuard(roles[])`.
- Sin Angular Material: el sistema de diseño es CSS propio (`src/styles.scss`) basado en
  tokens (colores, radios, sombras, espaciados) derivados del logo de ServiYa, para tener
  control total del look & feel sin el peso de una librería de componentes genérica.

## Estructura de carpetas

```
src/app/
  core/            servicios HTTP, modelos (DTOs espejo del backend), guards, interceptores
  layout/          shells de layout (app-shell con topbar+sidebar, auth-layout split-screen)
  shared/ui/       componentes reutilizables (toast, pending-feature)
  features/
    landing/       landing pública
    auth/          login, registro, recuperar/restablecer contraseña
    dashboard/     redirección por rol
    cliente/       dashboard cliente
    tecnico/       postulación, estado, perfil, especialidades, disponibilidad, ubicación
    admin/         dashboard admin, listado y detalle de postulaciones
    pending/       pantalla genérica "backend pendiente de integración"
```

## Próximos pasos sugeridos

1. Resolver los 3 gaps de `FRONTEND_BACKEND_GAPS.md` con los equipos de MS2/MS4/MS5.
2. Conectar las pantallas `PendingPageComponent` correspondientes en cuanto cada endpoint
   exista (cada una ya indica qué endpoint espera, vía `route.data`).
3. Evaluar Angular Material o un visor de mapas real (Leaflet/Google Maps) para la pantalla
   de Ubicación, hoy resuelta con inputs numéricos + geolocalización del navegador.

## Validación

```bash
npm install
npm run build
npm start
```

En Windows PowerShell con ejecución de scripts restringida se puede usar `npm.cmd` en lugar de
`npm`.

Checklist manual:

1. Registrar una cuenta CLIENTE e iniciar sesión.
2. Confirmar redirección al dashboard del rol y respuesta de `GET /api/v1/auth/me`.
3. Crear una postulación y agregar un documento mediante una URL válida.
4. Consultar el estado en **Mi postulación**.
5. Como ADMIN, listar, abrir y aprobar o rechazar la postulación.
6. Volver a iniciar sesión con el usuario aprobado para obtener `CLIENTE + TECNICO`.
7. Cambiar entre Cliente y Técnico desde la barra superior, también en pantalla móvil.
8. Editar el perfil técnico, ubicación, especialidades y disponibilidad.
9. Dejar vencer o invalidar el access token y comprobar renovación o cierre seguro de sesión.
