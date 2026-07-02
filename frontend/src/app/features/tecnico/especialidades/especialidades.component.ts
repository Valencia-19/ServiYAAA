import { Component, ElementRef, OnDestroy, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subscription, forkJoin } from 'rxjs';
import { TecnicoService } from '../../../core/services/tecnico.service';
import { ToastService } from '../../../core/services/toast.service';
import { ServiceCatalogService } from '../../../core/services/service-catalog.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { EspecialidadResponse } from '../../../core/models/tecnico.models';
import { ServiceCategory, ServiceOption } from '../../../core/models/service-request.models';

@Component({
  selector: 'app-especialidades',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './especialidades.component.html',
  styleUrl: './especialidades.component.scss',
})
export class EspecialidadesComponent implements OnInit, OnDestroy {
  @ViewChild('formCard') private formCard?: ElementRef<HTMLElement>;
  @ViewChild('catalogCard') private catalogCard?: ElementRef<HTMLElement>;

  private readonly fb = inject(FormBuilder);
  private readonly tecnicoService = inject(TecnicoService);
  private readonly catalogService = inject(ServiceCatalogService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly catalogLoading = signal(true);
  readonly saving = signal(false);
  readonly mostrarFormulario = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly catalogError = signal<string | null>(null);
  readonly categorias = signal<ServiceCategory[]>([]);
  readonly categoriaSeleccionadaCodigo = signal('');
  readonly serviciosSeleccionados = signal<string[]>([]);
  readonly especialidades = signal<EspecialidadResponse[]>([]);

  private tecnicoId: number | null = null;
  private readonly subscriptions = new Subscription();

  readonly totalActivas = computed(() => this.especialidades().filter((esp) => esp.activo).length);
  readonly totalInactivas = computed(() => this.especialidades().filter((esp) => !esp.activo).length);
  readonly categoriaSeleccionada = computed(() => {
    const codigo = this.categoriaSeleccionadaCodigo();
    return this.categorias().find((cat) => cat.codigo === codigo) || null;
  });
  readonly serviciosDisponibles = computed(() => {
    return (this.categoriaSeleccionada()?.servicios || []).filter((servicio) => servicio.activo);
  });
  readonly catalogoPreview = computed(() => {
    return this.categorias()
      .filter((cat) => cat.activo)
      .flatMap((cat) => (cat.servicios || []).filter((servicio) => servicio.activo).map((servicio) => ({ categoria: cat, servicio })))
      .slice(0, 8);
  });
  readonly experienciaPromedio = computed(() => {
    const list = this.especialidades();
    if (!list.length) return '0';
    const total = list.reduce((sum, esp) => sum + (esp.experienciaAnios || 0), 0);
    const avg = total / list.length;
    return Number.isInteger(avg) ? String(avg) : avg.toFixed(1);
  });
  readonly categoriasResumen = computed(() => {
    const list = this.especialidades();
    const total = Math.max(list.length, 1);
    const map = new Map<string, number>();
    for (const esp of list) {
      map.set(esp.categoriaCodigo, (map.get(esp.categoriaCodigo) || 0) + 1);
    }
    return Array.from(map.entries())
      .map(([codigo, cantidad]) => ({
        codigo,
        nombre: this.categoriaNombre(codigo),
        cantidad,
        porcentaje: Math.round((cantidad / total) * 100),
      }))
      .sort((a, b) => b.cantidad - a.cantidad)
      .slice(0, 4);
  });

  readonly form = this.fb.nonNullable.group({
    categoriaCodigo: ['', [Validators.required, Validators.maxLength(80)]],
    experienciaAnios: [0, [Validators.min(0), Validators.max(60)]],
    modalidadPrecio: ['FIJO' as 'FIJO' | 'HORA' | 'UNIDAD' | 'METRO' | 'COTIZACION', Validators.required],
    precioDesde: [0, [Validators.required, Validators.min(0)]],
    tarifaVisita: [0, [Validators.min(0)]],
  });

  ngOnInit(): void {
    this.cargarCatalogo();
    this.subscriptions.add(
      this.form.controls.categoriaCodigo.valueChanges.subscribe((codigo) => {
        this.categoriaSeleccionadaCodigo.set(codigo || '');
        this.serviciosSeleccionados.set([]);
      }),
    );

    this.tecnicoService.obtenerMiPerfil().subscribe({
      next: (t) => {
        this.tecnicoId = t.id;
        this.cargarEspecialidades();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No existe un perfil tecnico para el usuario autenticado'));
      },
    });
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }

  private cargarCatalogo(): void {
    this.catalogLoading.set(true);
    this.catalogService.listCategories().subscribe({
      next: (categorias) => {
        this.catalogLoading.set(false);
        this.categorias.set(categorias.filter((cat) => cat.activo));
      },
      error: (err) => {
        this.catalogLoading.set(false);
        this.catalogError.set(extractErrorMessage(err, 'No se pudo cargar el catalogo de MS4.'));
      },
    });
  }

  private cargarEspecialidades(): void {
    this.tecnicoService.listarEspecialidades(this.tecnicoId!).subscribe({
      next: (list) => {
        this.loading.set(false);
        this.especialidades.set(list);
        if (list.length === 0) {
          this.mostrarFormulario.set(true);
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err));
      },
    });
  }

  agregar(): void {
    if (this.form.invalid || !this.tecnicoId) {
      this.form.markAllAsTouched();
      this.toast.error('Selecciona una categoria y revisa los valores antes de guardar.');
      return;
    }

    const raw = this.form.getRawValue();
    const categoriaCodigo = raw.categoriaCodigo;
    const serviciosDisponibles = this.serviciosDisponibles();
    const seleccionados = this.serviciosSeleccionados();

    if (serviciosDisponibles.length > 0 && seleccionados.length === 0) {
      this.toast.error('Marca al menos un servicio especifico para esta categoria.');
      return;
    }

    const payloads = (seleccionados.length ? seleccionados : ['']).map((servicioCodigo) => ({
      categoriaCodigo,
      servicioCodigo: servicioCodigo || undefined,
      experienciaAnios: raw.experienciaAnios,
      modalidadPrecio: raw.modalidadPrecio,
      precioDesde: raw.precioDesde,
      tarifaVisita: raw.tarifaVisita,
    }));

    const nuevos = payloads.filter((payload) => {
      return !this.especialidades().some((esp) => {
        return esp.categoriaCodigo === payload.categoriaCodigo && (esp.servicioCodigo || '') === (payload.servicioCodigo || '');
      });
    });

    if (nuevos.length === 0) {
      this.toast.error('Las especialidades seleccionadas ya estan registradas.');
      return;
    }

    this.saving.set(true);
    forkJoin(nuevos.map((payload) => this.tecnicoService.agregarEspecialidad(this.tecnicoId!, payload))).subscribe({
      next: (creadas) => {
        this.saving.set(false);
        this.especialidades.update((list) => [...list, ...creadas]);
        this.form.reset({ categoriaCodigo: '', experienciaAnios: 0, modalidadPrecio: 'FIJO', precioDesde: 0, tarifaVisita: 0 });
        this.categoriaSeleccionadaCodigo.set('');
        this.serviciosSeleccionados.set([]);
        this.mostrarFormulario.set(false);
        this.toast.success(creadas.length === 1 ? 'Especialidad agregada.' : `${creadas.length} especialidades agregadas.`);
      },
      error: (err) => {
        this.saving.set(false);
        this.toast.error(extractErrorMessage(err, 'No se pudo agregar la especialidad.'));
      },
    });
  }

  toggleServicio(servicioCodigo: string): void {
    this.serviciosSeleccionados.update((list) => {
      return list.includes(servicioCodigo) ? list.filter((codigo) => codigo !== servicioCodigo) : [...list, servicioCodigo];
    });
  }

  servicioEstaSeleccionado(servicioCodigo: string): boolean {
    return this.serviciosSeleccionados().includes(servicioCodigo);
  }

  seleccionarCategoria(categoria: ServiceCategory): void {
    this.mostrarFormulario.set(true);
    this.form.patchValue({ categoriaCodigo: categoria.codigo });
    this.categoriaSeleccionadaCodigo.set(categoria.codigo);
    this.serviciosSeleccionados.set([]);
    this.focusFormAsync();
  }

  seleccionarServicio(categoria: ServiceCategory, servicio: ServiceOption): void {
    this.mostrarFormulario.set(true);
    this.form.patchValue({ categoriaCodigo: categoria.codigo });
    this.categoriaSeleccionadaCodigo.set(categoria.codigo);
    this.serviciosSeleccionados.set([servicio.codigo]);
    this.focusFormAsync();
  }

  usarComoBase(esp: EspecialidadResponse): void {
    this.mostrarFormulario.set(true);
    this.form.patchValue({
      categoriaCodigo: esp.categoriaCodigo,
      experienciaAnios: esp.experienciaAnios || 0,
      modalidadPrecio: (esp.modalidadPrecio || 'FIJO') as 'FIJO',
      precioDesde: esp.precioDesde || 0,
      tarifaVisita: esp.tarifaVisita || 0,
    });
    this.categoriaSeleccionadaCodigo.set(esp.categoriaCodigo);
    this.serviciosSeleccionados.set(esp.servicioCodigo ? [esp.servicioCodigo] : []);
    this.focusFormAsync();
    this.toast.success('Datos cargados en el formulario.');
  }

  limpiar(): void {
    this.form.reset({ categoriaCodigo: '', experienciaAnios: 0, modalidadPrecio: 'FIJO', precioDesde: 0, tarifaVisita: 0 });
    this.categoriaSeleccionadaCodigo.set('');
    this.serviciosSeleccionados.set([]);
  }

  abrirFormulario(): void {
    this.mostrarFormulario.set(true);
    this.focusFormAsync();
  }

  cerrarFormulario(): void {
    this.limpiar();
    this.mostrarFormulario.set(false);
  }

  focusForm(): void {
    this.formCard?.nativeElement.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  focusCatalogo(): void {
    this.catalogCard?.nativeElement.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  private focusFormAsync(): void {
    setTimeout(() => this.focusForm(), 0);
  }

  eliminar(esp: EspecialidadResponse): void {
    if (!this.tecnicoId) return;
    this.tecnicoService.eliminarEspecialidad(this.tecnicoId, esp.id).subscribe({
      next: () => {
        this.especialidades.update((list) => list.filter((e) => e.id !== esp.id));
        this.toast.success('Especialidad eliminada.');
      },
      error: (err) => this.toast.error(extractErrorMessage(err)),
    });
  }

  categoriaNombre(codigo: string): string {
    const categoria = this.categorias().find((cat) => cat.codigo === codigo);
    if (categoria) return categoria.nombre;
    const normalized = codigo.replaceAll('_', ' ').toLowerCase();
    return normalized.charAt(0).toUpperCase() + normalized.slice(1);
  }

  servicioNombre(codigo?: string | null): string {
    if (!codigo) return 'Servicio general';
    for (const categoria of this.categorias()) {
      const servicio = (categoria.servicios || []).find((item) => item.codigo === codigo);
      if (servicio) return servicio.nombre;
    }
    const normalized = codigo.replaceAll('_', ' ').toLowerCase();
    return normalized.charAt(0).toUpperCase() + normalized.slice(1);
  }

  iconoCategoria(codigo: string): string {
    const value = codigo.toUpperCase();
    if (value.includes('ELECT') || value.includes('EL')) return 'EL';
    if (value.includes('ILUMIN')) return 'LU';
    if (value.includes('GAS')) return 'GA';
    if (value.includes('LIMPI')) return 'LI';
    if (value.includes('TRANS')) return 'TR';
    if (value.includes('CARP')) return 'CA';
    return codigo.slice(0, 2).toUpperCase();
  }
}
