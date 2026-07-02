import { Component, OnInit, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { EmailChangeRequestResponse, TrabajadorAdminResponse, TrabajadorCreadoResponse } from '../../../core/models/auth.models';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';

@Component({
  selector: 'app-trabajador-create',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './trabajador-create.component.html',
})
export class TrabajadorCreateComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly creado = signal<TrabajadorCreadoResponse | null>(null);
  readonly trabajadores = signal<TrabajadorAdminResponse[]>([]);
  readonly cambiosEmail = signal<EmailChangeRequestResponse[]>([]);
  readonly loadingList = signal(true);
  readonly processingId = signal<number | null>(null);
  showPassword = false;
  showConfirmation = false;

  readonly form = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(200)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    password: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(100)]],
    confirmPassword: ['', [Validators.required]],
  }, { validators: passwordsMatch });

  ngOnInit(): void {
    this.loadData();
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);
    this.creado.set(null);
    const { nombre, email, password } = this.form.getRawValue();

    this.auth.crearTrabajador({ nombre, email, password }).subscribe({
      next: (trabajador) => {
        this.loading.set(false);
        this.creado.set(trabajador);
        this.form.reset();
        this.loadWorkers();
        this.toast.success('Trabajador creado correctamente.');
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No se pudo crear el trabajador.'));
      },
    });
  }

  toggleWorker(worker: TrabajadorAdminResponse): void {
    this.processingId.set(worker.id);
    this.auth.cambiarEstadoTrabajador(worker.id, !worker.enabled).subscribe({
      next: () => {
        this.processingId.set(null);
        this.loadWorkers();
        this.toast.success(worker.enabled ? 'Trabajador desactivado.' : 'Trabajador reactivado.');
      },
      error: (err) => {
        this.processingId.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo cambiar el estado del trabajador.'));
      },
    });
  }

  resetPassword(worker: TrabajadorAdminResponse): void {
    const temporaryPassword = prompt(`Nueva contraseña temporal para ${worker.email}:`);
    if (!temporaryPassword) return;
    if (temporaryPassword.length < 6 || temporaryPassword.length > 100) {
      this.toast.error('La contraseña temporal debe tener entre 6 y 100 caracteres.');
      return;
    }
    this.processingId.set(worker.id);
    this.auth.restablecerPasswordTrabajador(worker.id, temporaryPassword).subscribe({
      next: () => {
        this.processingId.set(null);
        this.loadWorkers();
        this.toast.success('Contraseña temporal restablecida.');
      },
      error: (err) => {
        this.processingId.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo restablecer la contraseña.'));
      },
    });
  }

  resolveEmail(request: EmailChangeRequestResponse, approve: boolean): void {
    this.processingId.set(request.id);
    this.auth.resolverCambioEmail(request.id, approve).subscribe({
      next: () => {
        this.processingId.set(null);
        this.loadData();
        this.toast.success(approve ? 'Cambio de correo aprobado.' : 'Cambio de correo rechazado.');
      },
      error: (err) => {
        this.processingId.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo resolver la solicitud.'));
      },
    });
  }

  private loadData(): void {
    this.loadingList.set(true);
    this.loadWorkers();
    this.auth.listarCambiosEmail().subscribe({
      next: (requests) => this.cambiosEmail.set(requests),
      error: () => this.cambiosEmail.set([]),
    });
  }

  private loadWorkers(): void {
    this.auth.listarTrabajadores().subscribe({
      next: (workers) => {
        this.trabajadores.set(workers);
        this.loadingList.set(false);
      },
      error: (err) => {
        this.loadingList.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No se pudo cargar la lista de trabajadores.'));
      },
    });
  }
}

function passwordsMatch(control: AbstractControl): ValidationErrors | null {
  const password = control.get('password')?.value;
  const confirmPassword = control.get('confirmPassword')?.value;
  return password && confirmPassword && password !== confirmPassword ? { passwordMismatch: true } : null;
}
