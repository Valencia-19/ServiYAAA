import { Component, EventEmitter, Output, computed, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { AppRole } from '../../../core/models/auth.models';
import { defaultRouteForRole } from '../../../core/util/role-routing.util';

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [RouterLink],
  template: `
    <header class="topbar">
      <button class="menu-btn" type="button" (click)="toggleSidebar.emit()" aria-label="Abrir menú">
        <span></span><span></span><span></span>
      </button>

      <a routerLink="/app" class="brand">
        <span class="brand-mark" aria-hidden="true">S</span>
        <span class="brand-name">ServiYa</span>
      </a>

      <div class="flex-1"></div>

      @if (switchableModes().length > 1) {
        <div class="mode-switch">
          @for (role of switchableModes(); track role) {
            <button
              type="button"
              class="mode-pill"
              [class.active]="auth.activeMode() === role"
              (click)="switchMode(role)"
            >
              {{ roleLabel(role) }}
            </button>
          }
        </div>
      }

      <div class="user-chip">
        <div class="avatar">{{ initials() }}</div>
        <div class="user-info">
          <span class="user-email">{{ auth.currentUser()?.email }}</span>
          <span class="user-role">{{ roleLabel(auth.activeMode()) }}</span>
        </div>
        <button type="button" class="btn btn-ghost btn-sm" (click)="logout()">Salir</button>
      </div>
    </header>
  `,
  styles: [
    `
      .topbar {
        height: var(--topbar-h);
        display: flex;
        align-items: center;
        gap: clamp(8px, 1.2vw, 16px);
        padding: 0 clamp(16px, 2vw, 24px);
        background: rgba(255, 255, 255, 0.94);
        backdrop-filter: blur(14px);
        border-bottom: 1px solid var(--c-border);
        box-shadow: 0 2px 12px rgba(10, 37, 64, 0.04);
        position: fixed;
        inset: 0 0 auto 0;
        width: 100%;
        box-sizing: border-box;
        z-index: 100;
      }
      .menu-btn {
        display: none;
        flex-direction: column;
        gap: 4px;
        background: none;
        border: none;
        cursor: pointer;
        padding: 8px;
      }
      .menu-btn span { width: 20px; height: 2px; background: var(--c-text); border-radius: 2px; }
      .brand {
        display: flex;
        align-items: center;
        width: 154px;
        height: 46px;
        gap: 10px;
        color: var(--c-primary-900);
        font-family: var(--f-display);
        font-weight: 800;
      }
      .brand-mark {
        width: 40px;
        height: 40px;
        flex: 0 0 40px;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        border-radius: 12px;
        background: linear-gradient(145deg, var(--c-primary-500), var(--c-primary-700));
        box-shadow: 0 7px 18px rgba(21, 101, 192, 0.22);
        color: #fff;
        font-family: var(--f-display);
        font-size: 1.2rem;
        font-weight: 800;
        position: relative;
      }
      .brand-mark::after {
        content: '';
        position: absolute;
        right: -3px;
        bottom: -3px;
        width: 10px;
        height: 10px;
        border: 3px solid #fff;
        border-radius: 50%;
        background: var(--c-accent-500);
      }
      .brand-name { font-size: 1.18rem; letter-spacing: -0.03em; }
      .mode-switch {
        display: flex;
        background: var(--c-surface-sunken);
        border-radius: var(--r-pill);
        padding: 4px;
        gap: 2px;
      }
      .mode-pill {
        border: none;
        background: transparent;
        padding: 6px 16px;
        border-radius: var(--r-pill);
        font-size: 0.82rem;
        font-weight: 600;
        color: var(--c-text-muted);
        cursor: pointer;
        transition: var(--transition);
      }
      .mode-pill.active {
        background: var(--c-surface);
        color: var(--c-primary-700);
        box-shadow: var(--sh-sm);
      }
      .user-chip {
        display: flex;
        align-items: center;
        gap: var(--sp-3);
        padding-left: var(--sp-3);
        border-left: 1px solid var(--c-border);
      }
      .avatar {
        width: 38px;
        height: 38px;
        border-radius: 50%;
        background: linear-gradient(135deg, var(--c-primary-600), var(--c-accent-500));
        color: #fff;
        display: flex;
        align-items: center;
        justify-content: center;
        font-weight: 700;
        font-size: 0.85rem;
      }
      .user-info { display: flex; flex-direction: column; line-height: 1.2; }
      .user-email { max-width: 220px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 0.85rem; font-weight: 600; color: var(--c-text); }
      .user-role { font-size: 0.72rem; color: var(--c-text-faint); text-transform: uppercase; letter-spacing: 0.04em; }

      @media (max-width: 1180px) {
        .user-email { max-width: 150px; }
      }
      @media (max-width: 900px) {
        .menu-btn { display: flex; }
        .user-info { display: none; }
      }
      @media (max-width: 640px) {
      .topbar { gap: var(--sp-2); padding: 0 var(--sp-3); }
        .brand { width: 42px; height: 40px; }
        .brand-mark { width: 38px; height: 38px; flex-basis: 38px; }
        .brand-name { display: none; }
        .mode-pill { padding: 6px 10px; font-size: 0.74rem; }
        .avatar { display: none; }
        .user-chip { gap: var(--sp-1); padding-left: var(--sp-1); border-left: 0; }
        .user-chip .btn { padding: 0 10px; }
      }
    `,
  ],
})
export class TopbarComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly switchableModes = computed<AppRole[]>(() =>
    this.auth.roles()
  );

  @Output() toggleSidebar = new EventEmitter<void>();

  initials(): string {
    const email = this.auth.currentUser()?.email ?? '';
    return email.slice(0, 2).toUpperCase();
  }

  roleLabel(role?: AppRole | null): string {
    switch (role) {
      case 'ADMIN':
        return 'Administrador';
      case 'TECNICO':
        return 'Técnico';
      case 'TRABAJADOR':
        return 'Trabajador';
      case 'CLIENTE':
        return 'Cliente';
      default:
        return '';
    }
  }

  switchMode(role: AppRole): void {
    this.auth.setActiveMode(role);
    this.router.navigateByUrl(defaultRouteForRole(role));
  }

  logout(): void {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
