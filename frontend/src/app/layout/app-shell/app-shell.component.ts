import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterOutlet } from '@angular/router';
import { TopbarComponent } from './topbar/topbar.component';
import { SidebarComponent } from './sidebar/sidebar.component';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, TopbarComponent, SidebarComponent],
  template: `
    <app-topbar (toggleSidebar)="sidebarOpen.set(!sidebarOpen())" />
    <div class="shell-body">
      <app-sidebar [open]="sidebarOpen()" (closeRequested)="sidebarOpen.set(false)" />
      <main class="shell-content">
        <router-outlet />
      </main>
    </div>
  `,
  styles: [
    `
      :host {
        display: block;
        padding-top: var(--topbar-h);
      }

      .shell-body {
        min-height: calc(100dvh - var(--topbar-h));
        background: var(--c-bg);
      }
      .shell-content {
        min-width: 0;
        min-height: calc(100dvh - var(--topbar-h));
        margin-left: var(--sidebar-w);
        padding: var(--sp-5) clamp(18px, 2.2vw, 40px) var(--sp-7);
        overflow-x: clip;
      }
      @media (max-width: 900px) {
        .shell-content { margin-left: 0; }
      }
      @media (max-width: 640px) {
        .shell-content { padding: var(--sp-4); }
      }    `,
  ],
})
export class AppShellComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly sidebarOpen = signal(false);

  ngOnInit(): void {
    this.auth.me().subscribe({
      next: (user) => {
        if (user.mustChangePassword && !this.router.url.startsWith('/app/cuenta/seguridad')) {
          this.router.navigateByUrl('/app/cuenta/seguridad');
        }
      },
      error: () => {
        this.auth.clearSession();
        this.router.navigate(['/login']);
      },
    });
  }
}
