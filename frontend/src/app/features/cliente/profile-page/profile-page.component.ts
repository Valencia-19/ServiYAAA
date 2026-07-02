import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CustomerProfileService } from '../../../core/services/customer-profile.service';
import { ToastService } from '../../../core/services/toast.service';
import { CustomerProfile } from '../../../core/models/customer-profile.models';

@Component({
  selector: 'app-profile-page',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './profile-page.component.html',
  styleUrl: './profile-page.component.scss',
})
export class ProfilePageComponent {
  private readonly fb = inject(FormBuilder);
  private readonly profileService = inject(CustomerProfileService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly source = signal<'api' | 'mock' | null>(null);
  readonly profile = signal<CustomerProfile | null>(null);
  readonly customerId = computed(() => this.profile()?.id ?? 2);

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    nombres: [''],
    apellidos: [''],
    dni: [''],
    email: ['', [Validators.required, Validators.email]],
    emailContacto: ['', [Validators.required, Validators.email]],
    telefono: [''],
    direccion: [''],
    fotoPerfilUrl: [''],
    alias: ['Casa'],
    direccionLinea: ['', Validators.required],
    referencia: [''],
    distrito: [''],
    provincia: [''],
    departamento: [''],
    lat: [0],
    lng: [0],
    idioma: ['es', Validators.required],
    notificacionesPush: [true],
    aceptaTerminos: [true],
  });

  constructor() {
    const syncName = () => {
      const fullName = `${this.form.controls.nombres.value} ${this.form.controls.apellidos.value}`.trim();
      if (fullName) this.form.controls.nombre.setValue(fullName, { emitEvent: false });
    };
    this.form.controls.nombres.valueChanges.subscribe(syncName);
    this.form.controls.apellidos.valueChanges.subscribe(syncName);
    this.loadProfile();
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();
    this.saving.set(true);
    this.profileService
      .saveMyProfile({
        nombre: `${value.nombres} ${value.apellidos}`.trim() || value.nombre,
        nombres: value.nombres || null,
        apellidos: value.apellidos || null,
        dni: value.dni || null,
        email: value.email,
        emailContacto: value.emailContacto || value.email,
        telefono: value.telefono,
        direccion: value.direccion,
        fotoPerfilUrl: value.fotoPerfilUrl || null,
        estadoPerfil: 'COMPLETO',
        direcciones: [
          {
            alias: value.alias,
            direccionLinea: value.direccionLinea,
            referencia: value.referencia || null,
            distrito: value.distrito || null,
            provincia: value.provincia || null,
            departamento: value.departamento || null,
            lat: Number(value.lat) || null,
            lng: Number(value.lng) || null,
            esPrincipal: true,
            activo: true,
          },
        ],
        preferencia: {
          idioma: value.idioma,
          aceptaTerminos: value.aceptaTerminos,
          notificacionesPush: value.notificacionesPush,
        },
      })
      .subscribe({
        next: (profile) => {
          this.applyProfile(profile);
          this.source.set(profile.source ?? 'mock');
          this.toast.success('Perfil actualizado correctamente.');
          this.saving.set(false);
        },
        error: () => {
          this.toast.error('No se pudo guardar el perfil.');
          this.saving.set(false);
        },
      });
  }

  private loadProfile(): void {
    this.profileService.loadMyProfile().subscribe({
      next: (profile) => {
        this.applyProfile(profile);
        this.source.set(profile.source ?? 'mock');
        this.loading.set(false);
      },
      error: () => {
        this.toast.error('No se pudo cargar el perfil.');
        this.loading.set(false);
      },
    });
  }

  private applyProfile(profile: CustomerProfile): void {
    const principal = profile.direcciones.find((item) => item.esPrincipal) ?? profile.direcciones[0];
    this.profile.set(profile);
    this.form.patchValue({
      nombre: profile.nombre,
      nombres: profile.nombres ?? '',
      apellidos: profile.apellidos ?? '',
      dni: profile.dni ?? '',
      email: profile.email,
      emailContacto: profile.emailContacto ?? profile.email,
      telefono: profile.telefono ?? '',
      direccion: profile.direccion ?? '',
      fotoPerfilUrl: profile.fotoPerfilUrl ?? '',
      alias: principal?.alias ?? 'Casa',
      direccionLinea: principal?.direccionLinea ?? profile.direccion ?? '',
      referencia: principal?.referencia ?? '',
      distrito: principal?.distrito ?? '',
      provincia: principal?.provincia ?? '',
      departamento: principal?.departamento ?? '',
      lat: principal?.lat ?? 0,
      lng: principal?.lng ?? 0,
      idioma: profile.preferencia?.idioma ?? 'es',
      notificacionesPush: profile.preferencia?.notificacionesPush ?? true,
      aceptaTerminos: profile.preferencia?.aceptaTerminos ?? true,
    });
  }
}
