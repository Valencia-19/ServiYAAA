import { Component, HostListener, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ToastContainerComponent } from './shared/ui/toast/toast-container.component';
import { ToastService } from './core/services/toast.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, ToastContainerComponent],
  template: `
    <router-outlet />
    <app-toast-container />
  `,
})
export class AppComponent {
  private readonly toast = inject(ToastService);

  @HostListener('document:submit', ['$event'])
  onFormSubmit(event: Event): void {
    const form = event.target;
    if (!(form instanceof HTMLFormElement)) return;
    setTimeout(() => {
      if (!form.classList.contains('ng-invalid')) return;
      this.toast.error('Completa los campos obligatorios señalados antes de continuar.');
      const firstInvalid = form.querySelector<HTMLElement>('input.ng-invalid, select.ng-invalid, textarea.ng-invalid');
      firstInvalid?.focus();
    });
  }
}
