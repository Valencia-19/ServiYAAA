import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-pending-feature',
  standalone: true,
  template: `
    <div class="pending">
      <div class="pending-icon">
        <span class="pin-pulse"></span>
      </div>
      <h3>{{ titulo }}</h3>
      <p class="muted">{{ descripcion }}</p>
      <div class="badge badge-warning">Backend pendiente de integración</div>
      @if (endpoint) {
        <code class="pending-endpoint">{{ endpoint }}</code>
      }
    </div>
  `,
  styles: [
    `
      .pending {
        display: flex;
        flex-direction: column;
        align-items: flex-start;
        text-align: left;
        gap: var(--sp-3);
        padding: var(--sp-5);
        min-height: 218px;
        border: 1.5px dashed var(--c-border-strong);
        border-radius: var(--r-xl);
        background: var(--c-surface);
      }
      .pending-icon {
        width: 44px;
        height: 44px;
        border-radius: 50%;
        background: var(--c-accent-100);
        display: flex;
        align-items: center;
        justify-content: center;
        margin-bottom: var(--sp-1);
      }
      .pending h3 { margin: 0; }
      .pending p { max-width: 440px; margin: 0; }
      .pending-endpoint {
        margin-top: var(--sp-3);
        background: var(--c-surface-sunken);
        padding: 6px 14px;
        border-radius: var(--r-pill);
        font-size: 0.78rem;
        color: var(--c-text-muted);
      }
    `,
  ],
})
export class PendingFeatureComponent {
  @Input() titulo = 'Próximamente';
  @Input() descripcion = 'Esta sección estará disponible cuando el backend exponga el endpoint correspondiente.';
  @Input() endpoint?: string;
}
