import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthLayoutComponent } from '../../../layout/auth-layout/auth-layout.component';
import { AuthService } from '../../../core/services/auth.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { defaultRouteForRole } from '../../../core/util/role-routing.util';
import { AppRole } from '../../../core/models/auth.models';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, AuthLayoutComponent],
  templateUrl: './login.component.html',
})
export class LoginComponent {
  private readonly fb     = inject(FormBuilder);
  private readonly auth   = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route  = inject(ActivatedRoute);

  readonly loading      = signal(false);
  readonly errorMessage = signal<string | null>(null);

  /** Controla la visibilidad de la contraseña */
  showPassword = false;

  readonly form = this.fb.nonNullable.group({
    email:    ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
    remember: [false],
  });

  // ── Alternar visibilidad de contraseña ────────────────────────────────────
  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  // ── Login con email / contraseña ──────────────────────────────────────────
  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.errorMessage.set(null);
    this.loading.set(true);

    const { email, password, remember } = this.form.getRawValue();

    this.auth.login({ email, password }, remember).subscribe({
      next: (res) => {
        this.loading.set(false);
        if (res.mustChangePassword) {
          this.router.navigateByUrl('/app/cuenta/seguridad');
          return;
        }
        const redirectTo = this.route.snapshot.queryParamMap.get('redirectTo');
        this.router.navigateByUrl(redirectTo ?? defaultRouteForRole(res.role as AppRole));
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'Email o contraseña incorrectos.'));
      },
    });
  }

  loginWithGoogle(): void {
    this.errorMessage.set(null);
    this.loading.set(true);


    console.warn('[LoginComponent] loginWithGoogle: pendiente configurar GoogleLoginProvider');
    this.loading.set(false);
  }

  loginWithFacebook(): void {
    this.errorMessage.set(null);
    this.loading.set(true);

    console.warn('[LoginComponent] loginWithFacebook: pendiente configurar FacebookLoginProvider');
    this.loading.set(false);
  }
}
