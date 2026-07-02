import { Component, inject } from '@angular/core';
import { ToastService } from '../../../core/services/toast.service';

@Component({
  selector: 'app-toast-container',
  standalone: true,
  template: `
    <div class="toast-stack">
      @for (toast of toastService.toasts(); track toast.id) {
        <div class="toast" [class]="'toast-' + toast.type" (click)="toastService.dismiss(toast.id)">
          <span class="toast-icon">
            @switch (toast.type) {
              @case ('success') { ✓ }
              @case ('error') { ✕ }
              @default { ℹ }
            }
          </span>
          <span class="toast-text">{{ toast.text }}</span>
        </div>
      }
    </div>
  `,
  styles: [
    `
      .toast-stack {
        position: fixed;
        top: var(--sp-4);
        right: var(--sp-4);
        z-index: 1000;
        display: flex;
        flex-direction: column;
        gap: var(--sp-2);
        max-width: 360px;
      }
      .toast {
        display: flex;
        align-items: center;
        gap: var(--sp-3);
        padding: var(--sp-3) var(--sp-4);
        border-radius: var(--r-md);
        background: var(--c-surface);
        box-shadow: var(--sh-lg);
        font-size: 0.9rem;
        font-weight: 500;
        cursor: pointer;
        animation: toast-in 220ms ease;
        border-left: 4px solid var(--c-text-faint);
      }
      .toast-success { border-left-color: var(--c-success); }
      .toast-error { border-left-color: var(--c-danger); }
      .toast-info { border-left-color: var(--c-info); }
      .toast-icon { font-weight: 800; }
      .toast-success .toast-icon { color: var(--c-success); }
      .toast-error .toast-icon { color: var(--c-danger); }
      .toast-info .toast-icon { color: var(--c-info); }
      @keyframes toast-in {
        from { opacity: 0; transform: translateY(-8px); }
        to { opacity: 1; transform: translateY(0); }
      }
      @media (max-width: 640px) {
        .toast-stack { left: var(--sp-4); right: var(--sp-4); max-width: none; }
      }
    `,
  ],
})
export class ToastContainerComponent {
  readonly toastService = inject(ToastService);
}
