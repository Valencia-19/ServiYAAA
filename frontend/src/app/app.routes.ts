import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { guestGuard } from './core/guards/guest.guard';
import { roleGuard } from './core/guards/role.guard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/landing/landing.component').then((m) => m.LandingComponent),
  },
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'registro',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/register/register.component').then((m) => m.RegisterComponent),
  },
  {
    path: 'recuperar-password',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/forgot-password/forgot-password.component').then((m) => m.ForgotPasswordComponent),
  },
  {
    path: 'restablecer-password',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/reset-password/reset-password.component').then((m) => m.ResetPasswordComponent),
  },
  {
    path: 'app',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/app-shell/app-shell.component').then((m) => m.AppShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () =>
          import('./features/dashboard/dashboard-redirect.component').then((m) => m.DashboardRedirectComponent),
      },
      {
        path: 'cliente/dashboard',
        canActivate: [roleGuard(['CLIENTE'])],
        loadComponent: () =>
          import('./features/cliente/cliente-dashboard/cliente-dashboard.component').then(
            (m) => m.ClienteDashboardComponent
          ),
      },
      {
        path: 'cliente/perfil',
        canActivate: [roleGuard(['CLIENTE'])],
        loadComponent: () =>
          import('./features/cliente/profile-page/profile-page.component').then((m) => m.ProfilePageComponent),
      },
      {
        path: 'cliente/solicitudes/nueva',
        canActivate: [roleGuard(['CLIENTE'])],
        loadComponent: () =>
          import('./features/cliente/request-create/request-create.component').then((m) => m.RequestCreateComponent),
      },
      {
        path: 'cliente/solicitudes',
        canActivate: [roleGuard(['CLIENTE'])],
        loadComponent: () =>
          import('./features/cliente/request-status/request-status.component').then((m) => m.RequestStatusComponent),
      },
      {
        path: 'cliente/solicitudes/:id/buscar-tecnico',
        canActivate: [roleGuard(['CLIENTE'])],
        loadComponent: () =>
          import('./features/cliente/tecnico-search/tecnico-search.component').then(
            (m) => m.TecnicoSearchComponent
          ),
      },
      {
        path: 'cliente/solicitudes/:id',
        canActivate: [roleGuard(['CLIENTE'])],
        loadComponent: () =>
          import('./features/cliente/request-detail/request-detail.component').then((m) => m.RequestDetailComponent),
      },
      {
        path: 'cliente/finanzas',
        canActivate: [roleGuard(['CLIENTE'])],
        loadComponent: () => import('./features/cliente/finanzas/finanzas.component').then((m) => m.FinanzasComponent),
      },
      {
        path: 'cliente/resenas',
        canActivate: [roleGuard(['CLIENTE'])],
        loadComponent: () => import('./features/cliente/resenas/resenas.component').then((m) => m.ResenasComponent),
      },
      {
        path: 'trabajador/dashboard',
        canActivate: [roleGuard(['TRABAJADOR'])],
        loadComponent: () =>
          import('./features/trabajador/trabajador-dashboard/trabajador-dashboard.component').then(
            (m) => m.TrabajadorDashboardComponent
          ),
      },
      {
        path: 'trabajador/desembolsos',
        canActivate: [roleGuard(['TRABAJADOR'])],
        loadComponent: () => import('./features/trabajador/desembolsos/desembolsos.component').then((m) => m.DesembolsosComponent),
      },
      { path: 'trabajador/asistencia', canActivate: [roleGuard(['TRABAJADOR'])], loadComponent: () => import('./features/trabajador/asistencia/asistencia.component').then(m => m.AsistenciaComponent) },
      {
        path: 'cuenta/seguridad',
        loadComponent: () =>
          import('./features/cuenta/seguridad/seguridad.component').then((m) => m.SeguridadComponent),
      },
      {
        path: 'tecnico/dashboard',
        canActivate: [roleGuard(['TECNICO'])],
        loadComponent: () =>
          import('./features/tecnico/tecnico-dashboard/tecnico-dashboard.component').then(
            (m) => m.TecnicoDashboardComponent
          ),
      },
      {
        path: 'tecnico/mi-perfil',
        canActivate: [roleGuard(['TECNICO'])],
        loadComponent: () =>
          import('./features/tecnico/mi-perfil/mi-perfil.component').then((m) => m.MiPerfilComponent),
      },
      {
        path: 'tecnico/especialidades',
        canActivate: [roleGuard(['TECNICO'])],
        loadComponent: () =>
          import('./features/tecnico/especialidades/especialidades.component').then(
            (m) => m.EspecialidadesComponent
          ),
      },
      {
        path: 'tecnico/disponibilidad',
        canActivate: [roleGuard(['TECNICO'])],
        loadComponent: () =>
          import('./features/tecnico/disponibilidad/disponibilidad.component').then(
            (m) => m.DisponibilidadComponent
          ),
      },
      {
        path: 'tecnico/ubicacion',
        canActivate: [roleGuard(['TECNICO'])],
        loadComponent: () =>
          import('./features/tecnico/ubicacion/ubicacion.component').then((m) => m.UbicacionComponent),
      },
      {
        path: 'tecnico/ofertas',
        canActivate: [roleGuard(['TECNICO'])],
        loadComponent: () => import('./features/tecnico/ofertas/ofertas.component').then((m) => m.OfertasComponent),
      },
      {
        path: 'tecnico/trabajos',
        canActivate: [roleGuard(['TECNICO'])],
        loadComponent: () => import('./features/tecnico/trabajos/trabajos.component').then((m) => m.TrabajosComponent),
      },
      {
        path: 'tecnico/pagos',
        canActivate: [roleGuard(['TECNICO'])],
        loadComponent: () => import('./features/tecnico/pagos/pagos.component').then((m) => m.PagosComponent),
      },
      {
        path: 'postularme',
        canActivate: [roleGuard(['CLIENTE'])],
        loadComponent: () => import('./features/tecnico/postular/postular.component').then((m) => m.PostularComponent),
      },
      {
        path: 'estado-postulacion',
        canActivate: [roleGuard(['CLIENTE', 'TECNICO'])],
        loadComponent: () =>
          import('./features/tecnico/estado-postulacion/estado-postulacion.component').then(
            (m) => m.EstadoPostulacionComponent
          ),
      },
      {
        path: 'admin/dashboard',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () =>
          import('./features/admin/admin-dashboard/admin-dashboard.component').then((m) => m.AdminDashboardComponent),
      },
      {
        path: 'admin/catalogo',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () =>
          import('./features/admin/catalogo-servicios/catalogo-servicios.component').then(
            (m) => m.CatalogoServiciosComponent
          ),
      },
      {
        path: 'admin/usuarios',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () => import('./features/admin/usuarios/usuarios.component').then((m) => m.UsuariosComponent),
      },
      {
        path: 'admin/finanzas',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () => import('./features/admin/finanzas/finanzas-admin.component').then((m) => m.FinanzasAdminComponent),
      },
      { path: 'admin/personal', canActivate: [roleGuard(['ADMIN'])], loadComponent: () => import('./features/admin/personal/personal.component').then(m => m.PersonalComponent) },
      {
        path: 'admin/trabajadores/nuevo',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () =>
          import('./features/admin/trabajador-create/trabajador-create.component').then(
            (m) => m.TrabajadorCreateComponent
          ),
      },
      {
        path: 'admin/postulaciones',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () =>
          import('./features/admin/postulaciones-list/postulaciones-list.component').then(
            (m) => m.PostulacionesListComponent
          ),
      },
      {
        path: 'admin/postulaciones/:id',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () =>
          import('./features/admin/postulacion-detalle/postulacion-detalle.component').then(
            (m) => m.PostulacionDetalleComponent
          ),
      },
      {
        path: 'promociones',
        canActivate: [roleGuard(['CLIENTE', 'TECNICO', 'ADMIN'])],
        loadComponent: () => import('./features/promociones/promociones.component').then((m) => m.PromocionesComponent),
      },
      {
        path: 'notificaciones',
        loadComponent: () =>
          import('./features/notificaciones/notificaciones.component').then((m) => m.NotificacionesComponent),
      },
    ],
  },
  {
    path: '**',
    loadComponent: () => import('./features/not-found/not-found.component').then((m) => m.NotFoundComponent),
  },
];
