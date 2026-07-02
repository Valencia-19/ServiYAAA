import { Component, EventEmitter, Input, Output, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';

interface NavItem {
  label: string;
  path: string;
  icon: string;
}

const CLIENTE_NAV: NavItem[] = [
  { label: 'Dashboard', path: '/app/cliente/dashboard', icon: 'DB' },
  { label: 'Mi perfil', path: '/app/cliente/perfil', icon: 'PE' },
  { label: 'Nueva solicitud', path: '/app/cliente/solicitudes/nueva', icon: 'NS' },
  { label: 'Mis solicitudes', path: '/app/cliente/solicitudes', icon: 'SO' },
  { label: 'Cotizaciones y pagos', path: '/app/cliente/finanzas', icon: 'PA' },
  { label: 'Mis técnicos y reseñas', path: '/app/cliente/resenas', icon: 'RE' },
  { label: 'Promociones', path: '/app/promociones', icon: 'PR' },
];

const TECNICO_NAV: NavItem[] = [
  { label: 'Dashboard', path: '/app/tecnico/dashboard', icon: 'DB' },
  { label: 'Perfil técnico', path: '/app/tecnico/mi-perfil', icon: 'PE' },
  { label: 'Especialidades', path: '/app/tecnico/especialidades', icon: 'ES' },
  { label: 'Disponibilidad', path: '/app/tecnico/disponibilidad', icon: 'DI' },
  { label: 'Ubicación', path: '/app/tecnico/ubicacion', icon: 'UB' },
  { label: 'Promociones', path: '/app/promociones', icon: 'PR' },
  { label: 'Ofertas', path: '/app/tecnico/ofertas', icon: 'OF' },
  { label: 'Mis trabajos', path: '/app/tecnico/trabajos', icon: 'TR' },
  { label: 'Mis pagos', path: '/app/tecnico/pagos', icon: 'PA' },
  { label: 'Postulación', path: '/app/estado-postulacion', icon: 'MP' },
];

const ADMIN_NAV: NavItem[] = [
  { label: 'Dashboard', path: '/app/admin/dashboard', icon: 'DB' },
  { label: 'Usuarios', path: '/app/admin/usuarios', icon: 'US' },
  { label: 'Finanzas', path: '/app/admin/finanzas', icon: 'FI' },
  { label: 'Personal y planilla', path: '/app/admin/personal', icon: 'RH' },
  { label: 'Crear trabajador', path: '/app/admin/trabajadores/nuevo', icon: 'CT' },
  { label: 'Postulaciones', path: '/app/admin/postulaciones', icon: 'PO' },
  { label: 'Catálogo', path: '/app/admin/catalogo', icon: 'CA' },
  { label: 'Promociones', path: '/app/promociones', icon: 'PR' },
];

const TRABAJADOR_NAV: NavItem[] = [
  { label: 'Panel de solicitudes', path: '/app/trabajador/dashboard', icon: 'TR' },
  { label: 'Desembolsos', path: '/app/trabajador/desembolsos', icon: 'PA' },
  { label: 'Mi asistencia', path: '/app/trabajador/asistencia', icon: 'AS' },
  { label: 'Seguridad de la cuenta', path: '/app/cuenta/seguridad', icon: 'SE' },
];

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  template: `
    <aside class="sidebar" [class.is-open]="open">
      <nav>
        @for (item of navItems(); track item.path) {
          <a [routerLink]="item.path" routerLinkActive="active" class="nav-item" (click)="closeRequested.emit()">
            <span class="nav-icon">{{ navCode(item.path) }}</span>
            <span>{{ item.label }}</span>
          </a>
        }
      </nav>

      <a routerLink="/app/notificaciones" routerLinkActive="active" class="nav-item nav-item-secondary">
        <span class="nav-icon">NO</span><span>Notificaciones</span>
      </a>
    </aside>
    @if (open) {
      <div class="backdrop" (click)="closeRequested.emit()"></div>
    }
  `,
  styles: [
    `
      .sidebar {
        width: var(--sidebar-w);
        background:
          radial-gradient(circle at 18% 8%, rgba(30, 136, 229, 0.2), transparent 28%),
          linear-gradient(180deg, #061d32 0%, #082845 58%, #0a3155 100%);
        color: #cfe1f7;
        display: flex;
        flex-direction: column;
        justify-content: space-between;
        padding: var(--sp-5) var(--sp-4);
        position: fixed;
        top: var(--topbar-h);
        height: calc(100dvh - var(--topbar-h));
        overflow-y: auto;
        left: 0;
        bottom: 0;
        z-index: 45;
      }
      nav { display: flex; flex-direction: column; gap: 4px; }
      .nav-item {
        display: flex;
        align-items: center;
        gap: var(--sp-3);
        padding: 11px 12px;
        border-radius: 14px;
        color: #cfe1f7;
        font-weight: 500;
        font-size: 0.92rem;
        transition: var(--transition);
      }
      .nav-item:hover { background: rgba(255, 255, 255, 0.08); text-decoration: none; }
      .nav-item.active {
        background: linear-gradient(135deg, #176bc2, #238fe4);
        color: #fff;
        box-shadow: var(--sh-primary);
      }
      .nav-icon {
        width: 30px;
        height: 30px;
        flex: 0 0 30px;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        border-radius: 9px;
        background: rgba(255, 255, 255, 0.09);
        color: #9dd1ff;
        font-size: 0.66rem;
        font-weight: 800;
        letter-spacing: 0.04em;
      }
      .nav-item.active .nav-icon { background: rgba(255, 255, 255, 0.18); color: #fff; }
      .nav-item-secondary { margin-top: var(--sp-5); border-top: 1px solid rgba(255, 255, 255, 0.1); padding-top: var(--sp-4); }
      .backdrop { display: none; }

      @media (max-width: 900px) {
        .sidebar {
          position: fixed;
          left: -100%;
          top: var(--topbar-h);
          height: calc(100dvh - var(--topbar-h));
          z-index: 90;
          transition: left var(--transition);
          box-shadow: var(--sh-lg);
        }
        .sidebar.is-open { left: 0; }
        .backdrop {
          display: block;
          position: fixed;
          inset: var(--topbar-h) 0 0 0;
          background: rgba(10, 18, 32, 0.4);
          z-index: 80;
        }
      }
    `,
  ],
})
export class SidebarComponent {
  private readonly auth = inject(AuthService);

  @Input() open = false;
  @Output() closeRequested = new EventEmitter<void>();

  readonly navItems = computed<NavItem[]>(() => {
    switch (this.auth.activeMode()) {
      case 'ADMIN':
        return ADMIN_NAV;
      case 'TECNICO':
        return TECNICO_NAV;
      case 'TRABAJADOR':
        return TRABAJADOR_NAV;
      case 'CLIENTE':
      default:
        return CLIENTE_NAV;
    }
  });

  navCode(path: string): string {
    if (path.includes('/cliente/perfil')) return 'PE';
    if (path.includes('/solicitudes/nueva')) return 'NS';
    if (path.includes('/cliente/solicitudes')) return 'SO';
    if (path.includes('/cliente/finanzas')) return 'PA';
    if (path.includes('/cliente/resenas')) return 'RE';
    if (path.includes('/trabajador')) return 'TR';
    if (path.includes('/cuenta/seguridad')) return 'SE';
    if (path.includes('/dashboard')) return 'DB';
    if (path.includes('/estado-postulacion')) return 'MP';
    if (path.includes('/mi-perfil')) return 'PE';
    if (path.includes('/especialidades')) return 'ES';
    if (path.includes('/disponibilidad')) return 'DI';
    if (path.includes('/ubicacion')) return 'UB';
    if (path.includes('/ofertas')) return 'OF';
    if (path.includes('/trabajos')) return 'TR';
    if (path.includes('/pagos') || path.includes('/desembolsos')) return 'PA';
    if (path.includes('/postulaciones')) return 'PO';
    if (path.includes('/trabajadores/nuevo')) return 'CT';
    if (path.includes('/admin/catalogo')) return 'CA';
    if (path.includes('/admin/usuarios')) return 'US';
    if (path.includes('/admin/finanzas')) return 'FI';
    if (path.includes('/admin/personal')) return 'RH';
    if (path.includes('/trabajador/asistencia')) return 'AS';
    if (path.includes('/promociones')) return 'PR';
    return 'SY';
  }
}
