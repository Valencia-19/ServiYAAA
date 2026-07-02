import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { debounceTime, distinctUntilChanged, forkJoin, of, switchMap, map } from 'rxjs';
import { CustomerRequestService } from '../../../core/services/customer-request.service';
import { ServiceCatalogService } from '../../../core/services/service-catalog.service';
import { ToastService } from '../../../core/services/toast.service';
import { ServiceCategory, ServiceOption } from '../../../core/models/service-request.models';
import { CustomerProfileService } from '../../../core/services/customer-profile.service';
import { CustomerProfile } from '../../../core/models/customer-profile.models';
import { LocationSearchService, LocationSuggestion } from '../../../core/services/location-search.service';

@Component({
  selector: 'app-request-create',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './request-create.component.html',
  styleUrl: './request-create.component.scss',
})
export class RequestCreateComponent {
  private readonly fb = inject(FormBuilder);
  private readonly catalogService = inject(ServiceCatalogService);
  private readonly requestService = inject(CustomerRequestService);
  private readonly profileService = inject(CustomerProfileService);
  private readonly locationService = inject(LocationSearchService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly sanitizer = inject(DomSanitizer);

  readonly profile = signal<CustomerProfile | null>(null);
  readonly customerId = computed(() => this.profile()?.id ?? null);
  readonly categories = signal<ServiceCategory[]>([]);
  readonly services = signal<ServiceOption[]>([]);
  readonly attachments = signal<File[]>([]);
  readonly attachmentPreviews = signal<Array<{ file: File; url: string; image: boolean }>>([]);
  readonly locationResults = signal<LocationSuggestion[]>([]);
  readonly quickLocationSuggestions = signal<LocationSuggestion[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly locating = signal(false);
  readonly searchingLocation = signal(false);
  readonly mapUrl = signal<SafeResourceUrl | null>(null);
  readonly locationMessage = signal<string | null>(null);
  private readonly recentLocationsKey = 'serviya.recent-location-suggestions';

  readonly form = this.fb.nonNullable.group({
    categoriaId: [0, [Validators.required, Validators.min(1)]],
    servicioId: [0, [Validators.required, Validators.min(1)]],
    descripcion: ['', [Validators.required, Validators.maxLength(500)]],
    direccionTexto: ['', Validators.required],
    referencia: [''],
    prioridad: ['NORMAL', Validators.required],
    fechaProgramada: [''],
    lat: [-12.0464, [Validators.required, Validators.min(-90), Validators.max(90)]],
    lng: [-77.0428, [Validators.required, Validators.min(-180), Validators.max(180)]],
    locationQuery: [''],
    requiereCotizacion: [true, Validators.required],
    presupuestoCliente: [null as number | null, [Validators.min(0)]],
  });

  constructor() {
    this.form.controls.categoriaId.valueChanges.subscribe((value) => {
      const category = this.categories().find((item) => item.id === Number(value));
      const services = category?.servicios ?? [];
      this.services.set(services);
      this.form.controls.servicioId.setValue(services[0]?.id ?? 0);
    });

    this.form.controls.lat.valueChanges.subscribe(() => this.syncMap());
    this.form.controls.lng.valueChanges.subscribe(() => this.syncMap());
    this.form.controls.locationQuery.valueChanges
      .pipe(debounceTime(180), distinctUntilChanged())
      .subscribe((value) => this.updateQuickSuggestions(value ?? ''));

    this.profileService.loadMyProfile().subscribe({
      next: (profile) => {
        this.profile.set(profile);
        const principal = profile.direcciones.find((item) => item.esPrincipal) ?? profile.direcciones[0];
        this.form.patchValue({
          direccionTexto: principal?.direccionLinea ?? profile.direccion ?? '',
          referencia: principal?.referencia ?? '',
          lat: principal?.lat ?? -12.0464,
          lng: principal?.lng ?? -77.0428,
          locationQuery: principal?.direccionLinea ?? profile.direccion ?? '',
        });
        this.syncMap();
        this.updateQuickSuggestions(this.form.controls.locationQuery.getRawValue());
      },
    });

    this.catalogService.listCategories().subscribe({
      next: (categories) => {
        this.categories.set(categories);
        const firstCategory = categories[0];
        if (firstCategory) {
          this.services.set(firstCategory.servicios);
          this.form.patchValue({
            categoriaId: firstCategory.id,
            servicioId: firstCategory.servicios[0]?.id ?? 0,
          });
        }
        this.loading.set(false);
      },
      error: () => {
        this.toast.error('No se pudo cargar el catalogo.');
        this.loading.set(false);
      },
    });
  }

  onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.attachmentPreviews().forEach((item) => URL.revokeObjectURL(item.url));
    const files = Array.from(input.files ?? []);
    this.attachments.set(files);
    this.attachmentPreviews.set(files.map((file) => ({
      file,
      url: URL.createObjectURL(file),
      image: file.type.startsWith('image/'),
    })));
  }

  removeAttachment(index: number): void {
    const previews = [...this.attachmentPreviews()];
    const removed = previews.splice(index, 1)[0];
    if (removed) URL.revokeObjectURL(removed.url);
    this.attachmentPreviews.set(previews);
    this.attachments.set(previews.map((item) => item.file));
  }

  useMyLocation(): void {
    if (!navigator.geolocation) {
      const message = 'Tu navegador no soporta geolocalizacion.';
      this.locationMessage.set(message);
      this.toast.error(message);
      return;
    }

    this.locationMessage.set('Solicitando tu ubicacion actual...');
    this.locating.set(true);
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => {
        const lat = Number(coords.latitude.toFixed(6));
        const lng = Number(coords.longitude.toFixed(6));
        this.form.patchValue({ lat, lng });
        this.syncMap();
        this.locationService.reverseGeocode(lat, lng).subscribe({
          next: (result) => {
            this.applyLocation(result);
            this.locationMessage.set('Ubicacion actual aplicada correctamente.');
            this.locating.set(false);
          },
          error: () => {
            this.locating.set(false);
            this.locationMessage.set('Se detectaron coordenadas, pero no se pudo traducir la direccion. Puedes ajustarla manualmente.');
            this.toast.info('Ubicacion actual cargada. Completa la direccion si lo necesitas.');
          },
        });
      },
      (error) => {
        this.locating.set(false);
        const message = this.describeGeolocationError(error);
        this.locationMessage.set(message);
        this.toast.error(message);
      }
    );
  }

  searchLocation(): void {
    const query = this.form.controls.locationQuery.getRawValue().trim();
    if (!query) {
      return;
    }
    this.locationMessage.set('Buscando direccion...');
    this.searchingLocation.set(true);
    this.locationService.searchAddress(query).subscribe({
      next: (results) => {
        this.searchingLocation.set(false);
        if (!results.length) {
          const fallback = this.buildManualSuggestion(query);
          this.locationResults.set(fallback ? [fallback] : []);
          this.quickLocationSuggestions.set(fallback ? [fallback] : []);
          this.locationMessage.set(
            fallback
              ? 'No encontramos una coincidencia exacta. Puedes usar la direccion escrita con las coordenadas actuales.'
              : 'No encontramos esa direccion exacta. Prueba con avenida, distrito o una referencia mas general.'
          );
          this.toast.info('No se encontraron resultados para esa direccion.');
          return;
        }
        this.locationResults.set(results);
        this.quickLocationSuggestions.set(results.slice(0, 5));
        this.locationMessage.set(`Se encontraron ${results.length} resultado(s). Elige el punto mas cercano.`);
      },
      error: () => {
        this.searchingLocation.set(false);
        this.locationMessage.set('No se pudo consultar el servicio de ubicacion.');
        this.toast.error('No se pudo buscar la direccion.');
      },
    });
  }

  pickLocation(result: LocationSuggestion): void {
    this.applyLocation(result);
    this.locationResults.set([]);
    this.quickLocationSuggestions.set([]);
    this.locationMessage.set('Ubicacion aplicada al formulario.');
    this.saveRecentLocation(result);
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();
    this.saving.set(true);
    this.requestService
      .createRequest({
        clienteId: this.customerId() ?? undefined,
        categoriaId: Number(value.categoriaId),
        servicioId: Number(value.servicioId),
        descripcion: value.descripcion,
        direccionTexto: value.direccionTexto,
        referencia: value.referencia || null,
        prioridad: value.prioridad,
        fechaProgramada: value.fechaProgramada ? new Date(value.fechaProgramada).toISOString() : null,
        lat: Number(value.lat),
        lng: Number(value.lng),
        requiereCotizacion: value.requiereCotizacion,
        presupuestoCliente: value.presupuestoCliente == null ? null : Number(value.presupuestoCliente),
        archivos: [],
      })
      .pipe(
        switchMap((request) => this.attachments().length
          ? forkJoin(this.attachments().map((file) => this.requestService.uploadAttachment(request.id, file))).pipe(map(() => request))
          : of(request))
      )
      .subscribe({
        next: (request) => {
          this.toast.success('Solicitud creada correctamente.');
          this.saving.set(false);
          this.router.navigate(value.requiereCotizacion
            ? ['/app/cliente/solicitudes', request.id]
            : ['/app/cliente/solicitudes', request.id, 'buscar-tecnico']);
        },
        error: () => {
          this.toast.error('No se pudo crear la solicitud.');
          this.saving.set(false);
        },
      });
  }

  selectedServiceName(): string {
    return this.services().find((item) => item.id === Number(this.form.controls.servicioId.value))?.nombre ?? '-';
  }

  selectedCategoryName(): string {
    return this.categories().find((item) => item.id === Number(this.form.controls.categoriaId.value))?.nombre ?? '-';
  }

  selectedCategoryDescription(): string {
    return (
      this.categories().find((item) => item.id === Number(this.form.controls.categoriaId.value))?.descripcion ??
      'Selecciona la categoria que mejor coincida con tu solicitud.'
    );
  }

  private applyLocation(result: LocationSuggestion): void {
    this.form.patchValue({
      direccionTexto: result.label,
      lat: result.lat,
      lng: result.lng,
      locationQuery: result.label,
    });
    this.syncMap();
  }

  private updateQuickSuggestions(query: string): void {
    const normalized = query.trim().toLowerCase();
    if (normalized.length < 3) {
      this.quickLocationSuggestions.set([]);
      return;
    }

    const profileSuggestions = (this.profile()?.direcciones ?? [])
      .map((address) => ({
        label: address.direccionLinea,
        lat: address.lat ?? Number(this.form.controls.lat.getRawValue()),
        lng: address.lng ?? Number(this.form.controls.lng.getRawValue()),
        distrito: address.distrito ?? null,
        provincia: address.provincia ?? null,
        departamento: address.departamento ?? null,
      }))
      .filter((item) => item.label.toLowerCase().includes(normalized));

    const recentSuggestions = this.loadRecentLocations().filter((item) => item.label.toLowerCase().includes(normalized));
    const manualSuggestion = this.buildManualSuggestion(query);
    const combined = [...profileSuggestions, ...recentSuggestions, ...(manualSuggestion ? [manualSuggestion] : [])];
    const unique = combined.filter(
      (item, index, array) => array.findIndex((candidate) => candidate.label === item.label) === index
    );
    this.quickLocationSuggestions.set(unique.slice(0, 6));
  }

  private describeGeolocationError(error: GeolocationPositionError): string {
    switch (error.code) {
      case error.PERMISSION_DENIED:
        return 'El navegador bloqueo tu ubicacion. Habilita el permiso o usa la busqueda manual.';
      case error.POSITION_UNAVAILABLE:
        return 'No se pudo determinar tu ubicacion actual.';
      case error.TIMEOUT:
        return 'La ubicacion tardo demasiado en responder. Intenta otra vez.';
      default:
        return 'No se pudo obtener tu ubicacion actual.';
    }
  }

  private syncMap(): void {
    const lat = Number(this.form.controls.lat.getRawValue());
    const lng = Number(this.form.controls.lng.getRawValue());
    if (Number.isNaN(lat) || Number.isNaN(lng)) {
      this.mapUrl.set(null);
      return;
    }
    const bbox = `${lng - 0.01}%2C${lat - 0.01}%2C${lng + 0.01}%2C${lat + 0.01}`;
    const url = `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${lat}%2C${lng}`;
    this.mapUrl.set(this.sanitizer.bypassSecurityTrustResourceUrl(url));
  }

  private buildManualSuggestion(query: string): LocationSuggestion | null {
    const lat = Number(this.form.controls.lat.getRawValue());
    const lng = Number(this.form.controls.lng.getRawValue());
    if (Number.isNaN(lat) || Number.isNaN(lng)) {
      return null;
    }
    return {
      label: `${query} (usar coordenadas actuales)`,
      lat,
      lng,
    };
  }

  private saveRecentLocation(result: LocationSuggestion): void {
    const current = this.loadRecentLocations();
    const next = [result, ...current.filter((item) => item.label !== result.label)].slice(0, 8);
    localStorage.setItem(this.recentLocationsKey, JSON.stringify(next));
  }

  private loadRecentLocations(): LocationSuggestion[] {
    const raw = localStorage.getItem(this.recentLocationsKey);
    if (!raw) {
      return [];
    }
    try {
      return JSON.parse(raw) as LocationSuggestion[];
    } catch {
      return [];
    }
  }
}
