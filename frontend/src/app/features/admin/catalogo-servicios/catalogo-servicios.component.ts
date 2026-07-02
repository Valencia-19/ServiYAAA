import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable } from 'rxjs';
import { ServiceCategory, ServiceOption } from '../../../core/models/service-request.models';
import { ServiceCatalogService } from '../../../core/services/service-catalog.service';

@Component({
  selector: 'app-catalogo-servicios',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './catalogo-servicios.component.html',
  styleUrl: './catalogo-servicios.component.scss',
})
export class CatalogoServiciosComponent implements OnInit {
  private readonly catalog = inject(ServiceCatalogService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly categories = signal<ServiceCategory[]>([]);
  readonly selectedCategoryId = signal<number | null>(null);
  readonly editingCategoryId = signal<number | null>(null);
  readonly editingServiceId = signal<number | null>(null);

  readonly categoryForm = this.fb.nonNullable.group({
    codigo: ['', [Validators.maxLength(80)]],
    nombre: ['', [Validators.required, Validators.maxLength(120)]],
    descripcion: ['', [Validators.maxLength(500)]],
    activo: [true],
  });

  readonly serviceForm = this.fb.nonNullable.group({
    codigo: ['', [Validators.maxLength(80)]],
    nombre: ['', [Validators.required, Validators.maxLength(150)]],
    descripcion: ['', [Validators.maxLength(800)]],
    precioBaseReferencial: [0, [Validators.min(0)]],
    requiereFoto: [false],
    activo: [true],
  });

  readonly selectedCategory = computed(() =>
    this.categories().find((category) => category.id === this.selectedCategoryId()) ?? null
  );

  readonly activeCategories = computed(() => this.categories().filter((category) => category.activo).length);
  readonly activeServices = computed(() =>
    this.categories().reduce((total, category) => total + category.servicios.filter((service) => service.activo).length, 0)
  );
  readonly inactiveItems = computed(() => {
    const inactiveCategories = this.categories().filter((category) => !category.activo).length;
    const inactiveServices = this.categories().reduce(
      (total, category) => total + category.servicios.filter((service) => !service.activo).length,
      0
    );
    return inactiveCategories + inactiveServices;
  });

  ngOnInit(): void {
    this.loadCatalog();
  }

  loadCatalog(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.catalog.listCategoriesForAdmin().subscribe({
      next: (categories) => {
        this.categories.set(categories);
        if (!this.selectedCategoryId() && categories.length > 0) {
          this.selectedCategoryId.set(categories[0].id);
        }
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set('No se pudo cargar el catalogo desde MS4.');
        this.loading.set(false);
      },
    });
  }

  selectCategory(category: ServiceCategory): void {
    this.selectedCategoryId.set(category.id);
    this.cancelServiceEdit();
  }

  onCategorySelect(value: string): void {
    const id = Number(value);
    this.selectedCategoryId.set(Number.isFinite(id) ? id : null);
  }

  editCategory(category: ServiceCategory): void {
    this.editingCategoryId.set(category.id);
    this.categoryForm.setValue({
      codigo: category.codigo,
      nombre: category.nombre,
      descripcion: category.descripcion ?? '',
      activo: category.activo,
    });
  }

  cancelCategoryEdit(): void {
    this.editingCategoryId.set(null);
    this.categoryForm.reset({ codigo: '', nombre: '', descripcion: '', activo: true });
  }

  saveCategory(): void {
    if (this.categoryForm.invalid) {
      this.categoryForm.markAllAsTouched();
      return;
    }
    const raw = this.categoryForm.getRawValue();
    const payload = { ...raw, codigo: raw.codigo || this.normalizarCodigo(raw.nombre) };
    const editingId = this.editingCategoryId();
    const request$ = editingId
      ? this.catalog.updateCategory(editingId, payload)
      : this.catalog.createCategory(payload);

    this.persist(request$, editingId ? 'Categoria actualizada.' : 'Categoria creada.', () => this.cancelCategoryEdit());
  }

  editService(service: ServiceOption): void {
    this.editingServiceId.set(service.id);
    this.serviceForm.setValue({
      codigo: service.codigo,
      nombre: service.nombre,
      descripcion: service.descripcion ?? '',
      precioBaseReferencial: service.precioBaseReferencial ?? 0,
      requiereFoto: service.requiereFoto,
      activo: service.activo,
    });
  }

  cancelServiceEdit(): void {
    this.editingServiceId.set(null);
    this.serviceForm.reset({
      codigo: '',
      nombre: '',
      descripcion: '',
      precioBaseReferencial: 0,
      requiereFoto: false,
      activo: true,
    });
  }

  saveService(): void {
    if (!this.selectedCategoryId()) {
      this.errorMessage.set('Selecciona una categoria antes de crear servicios.');
      return;
    }
    if (this.serviceForm.invalid) {
      this.serviceForm.markAllAsTouched();
      return;
    }
    const categoryId = this.selectedCategoryId()!;
    const editingId = this.editingServiceId();
    const raw = this.serviceForm.getRawValue();
    const payload = { ...raw, codigo: raw.codigo || this.normalizarCodigo(raw.nombre) };
    const request$ = editingId
      ? this.catalog.updateService(categoryId, editingId, payload)
      : this.catalog.createService(categoryId, payload);

    this.persist(request$, editingId ? 'Servicio actualizado.' : 'Servicio agregado.', () => this.cancelServiceEdit());
  }

  deactivateCategory(category: ServiceCategory): void {
    if (!confirm(`Desactivar la categoria ${category.nombre}? Tambien ocultara sus servicios.`)) return;
    this.persist(this.catalog.deactivateCategory(category.id), 'Categoria desactivada.');
  }

  deactivateService(service: ServiceOption): void {
    const categoryId = this.selectedCategoryId();
    if (!categoryId) return;
    if (!confirm(`Desactivar el servicio ${service.nombre}?`)) return;
    this.persist(this.catalog.deactivateService(categoryId, service.id), 'Servicio desactivado.');
  }

  codigoCategoriaPreview(): string {
    const raw = this.categoryForm.getRawValue();
    return raw.codigo || this.normalizarCodigo(raw.nombre);
  }

  codigoServicioPreview(): string {
    const raw = this.serviceForm.getRawValue();
    return raw.codigo || this.normalizarCodigo(raw.nombre);
  }

  private normalizarCodigo(value: string): string {
    const normalized = value
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toUpperCase()
      .replace(/[^A-Z0-9]+/g, '_')
      .replace(/^_+|_+$/g, '');
    return normalized || 'SE_GENERARA_AL_GUARDAR';
  }
  private persist<T>(request$: Observable<T>, success: string, afterSuccess?: () => void): void {
    this.saving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);
    request$.subscribe({
      next: () => {
        this.successMessage.set(success);
        afterSuccess?.();
        this.loadCatalog();
        this.saving.set(false);
      },
      error: (error: unknown) => {
        this.errorMessage.set(this.extractError(error));
        this.saving.set(false);
      },
    });
  }

  private extractError(error: unknown): string {
    if (typeof error === 'object' && error && 'error' in error) {
      const body = (error as { error?: { message?: string; detail?: string } }).error;
      return body?.message ?? body?.detail ?? 'No se pudo guardar el catalogo.';
    }
    return 'No se pudo guardar el catalogo.';
  }
}