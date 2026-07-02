import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Notificacion } from '../../core/models/notification.models';
import { NotificationService } from '../../core/services/notification.service';
import { ToastService } from '../../core/services/toast.service';

@Component({
  selector: 'app-notificaciones',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <section class="stack gap-5">
      <div class="row-between"><div><h1>Notificaciones</h1><p>Cotizaciones, pagos y novedades vinculadas a tu cuenta.</p></div><button class="btn btn-outline" type="button" (click)="cargar()" [disabled]="loading()">Actualizar</button></div>
      <div class="notification-summary"><article class="card"><span>Total</span><strong>{{ items().length }}</strong></article><article class="card"><span>Sin leer</span><strong>{{ unread() }}</strong></article></div>
      @if (loading()) { <div class="card">Cargando notificaciones...</div> }
      @else if (!items().length) { <div class="card"><h3>Tu bandeja está al día</h3><p>No tienes notificaciones todavía.</p></div> }
      @else {
        <div class="notification-list">
          @for (item of items(); track item.id) {
            <article class="notification" [class.unread]="!item.readAt" [class.important]="item.prioridad === 'ALTA'">
              <div class="notification-mark">{{ code(item.tipo) }}</div>
              <div><div class="row-between"><h3>{{ item.titulo }}</h3><span>{{ item.createdAt | date:'dd/MM/yyyy HH:mm' }}</span></div><p>{{ item.mensaje }}</p><small>{{ item.canal }} · {{ item.estado }}</small></div>
              <div class="notification-actions">@if (item.accionUrl) { <a class="btn btn-primary btn-sm" [routerLink]="item.accionUrl">Ver detalle</a> } @if (!item.readAt) { <button class="btn btn-outline btn-sm" type="button" (click)="marcarLeida(item)">Marcar leída</button> }</div>
            </article>
          }
        </div>
      }
    </section>
  `,
  styles: [`
    .notification-summary{display:grid;grid-template-columns:repeat(2,minmax(0,220px));gap:16px}.notification-summary span{color:var(--c-text-muted);font-size:.8rem;text-transform:uppercase;font-weight:800}.notification-summary strong{display:block;font-size:2rem;color:var(--c-primary-900)}.notification-list{display:grid;gap:12px}.notification{display:grid;grid-template-columns:auto 1fr auto;gap:16px;align-items:center;background:#fff;border:1px solid var(--c-border);border-radius:18px;padding:18px}.notification.unread{border-color:#a9d3fb;background:linear-gradient(90deg,#f4f9ff,#fff)}.notification-mark{width:46px;height:46px;display:grid;place-items:center;border-radius:14px;background:var(--c-primary-100);color:var(--c-primary-700);font-weight:800}.notification h3{margin:0}.notification p{margin:6px 0}.notification span,.notification small{font-size:.78rem;color:var(--c-text-muted)}@media(max-width:700px){.notification{grid-template-columns:auto 1fr}.notification .btn{grid-column:2}.notification-summary{grid-template-columns:1fr 1fr}}
    .notification.important{border-left:5px solid var(--c-accent-600)}.notification-actions{display:flex;gap:8px;flex-wrap:wrap}
  `],
})
export class NotificacionesComponent {
  private readonly notifications = inject(NotificationService);
  private readonly toast = inject(ToastService);
  readonly items = signal<Notificacion[]>([]);
  readonly loading = signal(true);
  readonly unread = computed(() => this.items().filter((item) => !item.readAt).length);

  constructor() { this.cargar(); }

  cargar(): void {
    this.loading.set(true);
    this.notifications.listarMias().subscribe({ next: (items) => { this.items.set(items); this.loading.set(false); }, error: () => { this.loading.set(false); this.toast.error('No se pudo cargar la bandeja.'); } });
  }

  marcarLeida(item: Notificacion): void {
    this.notifications.marcarLeida(item.id).subscribe({ next: (updated) => this.items.update((items) => items.map((current) => current.id === updated.id ? updated : current)), error: () => this.toast.error('No se pudo marcar la notificación.') });
  }

  code(tipo?: string | null): string { return tipo?.includes('PAGO') ? 'PA' : tipo?.includes('COTIZACION') ? 'CO' : 'NO'; }
}
