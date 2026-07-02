import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { HttpErrorResponse } from '@angular/common/http';

@Component({
  selector: 'app-seguridad',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './seguridad.component.html',
})
export class SeguridadComponent {
  private readonly fb = inject(FormBuilder);
  readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);

  readonly changingPassword = signal(false);
  readonly requestingEmail = signal(false);
  readonly passwordError = signal<string | null>(null);
  readonly emailError = signal<string | null>(null);
  readonly emailRequested = signal(false);
  showCurrentPassword = false;
  showNewPassword = false;
  showConfirmPassword = false;

  readonly passwordForm = this.fb.nonNullable.group({
    currentPassword: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(100)]],
    newPassword: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(100)]],
    confirmPassword: ['', [Validators.required]],
  }, { validators: passwordsMatch });

  readonly emailForm = this.fb.nonNullable.group({
    newEmail: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    currentPassword: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(100)]],
  });

  changePassword(): void {
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }
    this.changingPassword.set(true);
    this.passwordError.set(null);
    const { currentPassword, newPassword } = this.passwordForm.getRawValue();
    this.auth.cambiarPassword(currentPassword, newPassword).subscribe({
      next: () => {
        this.changingPassword.set(false);
        this.toast.success('Contraseña actualizada. Inicia sesión nuevamente.');
        this.auth.clearSession();
        this.router.navigate(['/login']);
      },
      error: (err) => {
        this.changingPassword.set(false);
        const message = this.credentialError(err, 'No se pudo cambiar la contraseña.');
        this.passwordError.set(message);
        if (err instanceof HttpErrorResponse && err.status === 401) {
          this.passwordForm.controls.currentPassword.setErrors({ incorrect: true });
          this.passwordForm.controls.currentPassword.markAsTouched();
        }
      },
    });
  }

  requestEmailChange(): void {
    if (this.emailForm.invalid) {
      this.emailForm.markAllAsTouched();
      return;
    }
    this.requestingEmail.set(true);
    this.emailError.set(null);
    const { currentPassword, newEmail } = this.emailForm.getRawValue();
    this.auth.solicitarCambioEmail(currentPassword, newEmail).subscribe({
      next: () => {
        this.requestingEmail.set(false);
        this.emailRequested.set(true);
        this.emailForm.reset();
        this.toast.success('Solicitud enviada al administrador.');
      },
      error: (err) => {
        this.requestingEmail.set(false);
        this.emailError.set(this.credentialError(err, 'No se pudo solicitar el cambio de correo.'));
      },
    });
  }

  private credentialError(err: unknown, fallback: string): string {
    if (err instanceof HttpErrorResponse && err.status === 404) {
      return 'MS1 Auth está ejecutando una versión anterior. Reinicia MS1 y el Gateway para habilitar esta función.';
    }
    if (err instanceof HttpErrorResponse && err.status === 401) {
      return 'La contraseña actual es incorrecta. Verifícala y vuelve a intentarlo.';
    }
    return extractErrorMessage(err, fallback);
  }
}

function passwordsMatch(control: AbstractControl): ValidationErrors | null {
  const password = control.get('newPassword')?.value;
  const confirmation = control.get('confirmPassword')?.value;
  return password && confirmation && password !== confirmation ? { passwordMismatch: true } : null;
}
