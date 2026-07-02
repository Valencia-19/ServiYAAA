import { Component, ElementRef, OnDestroy, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { PostulacionService } from '../../../core/services/postulacion.service';
import { TecnicoService } from '../../../core/services/tecnico.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { PostulacionDocumentoResponse, PostulacionResponse, TecnicoResponse } from '../../../core/models/tecnico.models';

@Component({
  selector: 'app-mi-perfil',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './mi-perfil.component.html',
  styleUrl: './mi-perfil.component.scss',
})
export class MiPerfilComponent implements OnInit, OnDestroy {
  @ViewChild('fotoInput') private fotoInput?: ElementRef<HTMLInputElement>;
  @ViewChild('documentoInput') private documentoInput?: ElementRef<HTMLInputElement>;
  @ViewChild('documentosCard') private documentosCard?: ElementRef<HTMLElement>;

  private readonly fb = inject(FormBuilder);
  private readonly tecnicoService = inject(TecnicoService);
  private readonly postulacionService = inject(PostulacionService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly tecnico = signal<TecnicoResponse | null>(null);
  readonly postulacionAprobada = signal<PostulacionResponse | null>(null);
  readonly fotoPerfilUrl = signal<string | null>(null);
  readonly uploadingTipo = signal<string | null>(null);

  private documentoTipoSeleccionado: string | null = null;

  readonly perfilCompleto = computed(() => {
    const tecnico = this.tecnico();
    if (!tecnico) return 0;
    const checks = [
      Boolean(tecnico.nombre?.trim()),
      Boolean(tecnico.telefono?.trim()),
      Boolean(tecnico.descripcion?.trim()),
      tecnico.lat != null && tecnico.lng != null,
      Boolean(this.postulacionAprobada()?.documentos.length),
    ];
    return Math.round((checks.filter(Boolean).length / checks.length) * 100);
  });

  readonly form = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(200)]],
    telefono: ['', [Validators.maxLength(50)]],
    descripcion: ['', [Validators.maxLength(2000)]],
    activo: [true],
  });

  ngOnInit(): void {
    this.cargar();
  }

  ngOnDestroy(): void {
    this.limpiarFotoTemporal();
  }

  private cargar(): void {
    this.loading.set(true);
    this.tecnicoService.obtenerMiPerfil().subscribe({
      next: (t) => {
        this.loading.set(false);
        this.errorMessage.set(null);
        this.tecnico.set(t);
        this.form.patchValue({
          nombre: t.nombre,
          telefono: t.telefono ?? '',
          descripcion: t.descripcion ?? '',
          activo: t.activo,
        });
        this.cargarPostulacionAprobada(t.postulacionId);
      },
      error: (err) => {
        this.loading.set(false);
        this.tecnico.set(null);
        this.postulacionAprobada.set(null);
        this.errorMessage.set(extractErrorMessage(err, 'No existe un perfil tecnico para el usuario autenticado'));
      },
    });
  }

  private cargarPostulacionAprobada(postulacionId: number | null): void {
    if (!postulacionId) {
      this.postulacionAprobada.set(null);
      return;
    }
    this.postulacionService.obtener(postulacionId).subscribe({
      next: (postulacion) => {
        this.postulacionAprobada.set(postulacion);
        this.cargarFotoPerfil(postulacion.documentos);
      },
      error: () => {
        this.postulacionAprobada.set(null);
        this.limpiarFotoTemporal();
      },
    });
  }

  private cargarFotoPerfil(documentos: PostulacionDocumentoResponse[]): void {
    const foto = [...documentos]
      .sort((a, b) => new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime())
      .reverse()
      .find((doc) => doc.tipoDocumento === 'FOTO_PERFIL');
    if (!foto?.archivoUrl) {
      this.limpiarFotoTemporal();
      return;
    }
    this.postulacionService.descargarDocumentoArchivo(foto.archivoUrl).subscribe({
      next: (blob) => {
        this.limpiarFotoTemporal();
        this.fotoPerfilUrl.set(URL.createObjectURL(blob));
      },
      error: () => this.limpiarFotoTemporal(),
    });
  }

  private limpiarFotoTemporal(): void {
    const url = this.fotoPerfilUrl();
    if (url) {
      URL.revokeObjectURL(url);
      this.fotoPerfilUrl.set(null);
    }
  }

  guardar(): void {
    if (this.form.invalid || !this.tecnico()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.tecnicoService.actualizarPerfil(this.tecnico()!.id, this.form.getRawValue()).subscribe({
      next: (t) => {
        this.saving.set(false);
        this.tecnico.set(t);
        this.toast.success('Perfil actualizado.');
      },
      error: (err) => {
        this.saving.set(false);
        this.toast.error(extractErrorMessage(err, 'No se pudo guardar el perfil.'));
      },
    });
  }

  abrirSelectorFoto(): void {
    if (!this.postulacionAprobada()) {
      this.toast.error('No hay una postulacion aprobada para asociar la foto.');
      return;
    }
    this.fotoInput?.nativeElement.click();
  }

  onFotoSeleccionada(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    if (!file.type.startsWith('image/')) {
      this.toast.error('Selecciona una imagen para tu foto de perfil.');
      return;
    }
    this.subirArchivoPerfil('FOTO_PERFIL', file, 'Foto de perfil actualizada.');
  }

  irADocumentos(): void {
    this.documentosCard?.nativeElement.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  abrirSelectorDocumento(tipoDocumento: string): void {
    if (!this.postulacionAprobada()) {
      this.toast.error('No hay una postulacion aprobada para asociar documentos.');
      return;
    }
    this.documentoTipoSeleccionado = tipoDocumento;
    this.documentoInput?.nativeElement.click();
  }

  onDocumentoSeleccionado(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file || !this.documentoTipoSeleccionado) return;
    this.subirArchivoPerfil(this.documentoTipoSeleccionado, file, 'Documento actualizado.');
  }

  private subirArchivoPerfil(tipoDocumento: string, file: File, successMessage: string): void {
    const postulacion = this.postulacionAprobada();
    if (!postulacion) return;
    this.uploadingTipo.set(tipoDocumento);
    this.postulacionService.subirDocumentoArchivo(postulacion.id, tipoDocumento, file).subscribe({
      next: () => {
        this.uploadingTipo.set(null);
        if (tipoDocumento === 'FOTO_PERFIL') {
          this.limpiarFotoTemporal();
          this.fotoPerfilUrl.set(URL.createObjectURL(file));
        }
        this.toast.success(successMessage);
        this.cargarPostulacionAprobada(postulacion.id);
      },
      error: (err) => {
        this.uploadingTipo.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo subir el archivo.'));
      },
    });
  }

  initials(): string {
    return (this.tecnico()?.nombre ?? 'TE').slice(0, 2).toUpperCase();
  }

  ubicacionTexto(): string {
    const tecnico = this.tecnico();
    if (!tecnico || tecnico.lat == null || tecnico.lng == null) {
      return 'Sin ubicacion configurada';
    }
    return `${tecnico.lat}, ${tecnico.lng}`;
  }

  experienciaTexto(): string {
    const anios = this.postulacionAprobada()?.experienciaAnios;
    return anios == null ? 'Pendiente' : `${anios} anios`;
  }

  documentosTexto(): string {
    const total = this.postulacionAprobada()?.documentos.length ?? 0;
    return total ? `${total} documento(s)` : 'Sin documentos';
  }

  documentosVisibles(): PostulacionDocumentoResponse[] {
    const documentos = this.postulacionAprobada()?.documentos ?? [];
    const ultimos = new Map<string, PostulacionDocumentoResponse>();
    [...documentos]
      .sort((a, b) => new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime())
      .forEach((doc) => {
        if (doc.tipoDocumento !== 'FOTO_PERFIL') {
          ultimos.set(doc.tipoDocumento, doc);
        }
      });
    return Array.from(ultimos.values());
  }

  documentoNombre(tipo: string): string {
    const labels: Record<string, string> = {
      DNI: 'Documento de identidad',
      CERTIFICADO_TECNICO: 'Certificado tecnico',
      ANTECEDENTES_PENALES: 'Antecedentes penales',
      FOTO_PERFIL: 'Foto de perfil',
      OTRO: 'Documento adicional',
    };
    return labels[tipo] ?? tipo.replaceAll('_', ' ');
  }

  checklist(): { label: string; done: boolean }[] {
    const tecnico = this.tecnico();
    return [
      { label: 'Nombre publico', done: Boolean(tecnico?.nombre?.trim()) },
      { label: 'Telefono', done: Boolean(tecnico?.telefono?.trim()) },
      { label: 'Descripcion profesional', done: Boolean(tecnico?.descripcion?.trim()) },
      { label: 'Ubicacion exacta', done: tecnico?.lat != null && tecnico?.lng != null },
      { label: 'Documentos cargados', done: Boolean(this.postulacionAprobada()?.documentos.length) },
    ];
  }
}
