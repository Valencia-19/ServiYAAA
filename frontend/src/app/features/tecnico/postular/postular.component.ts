import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { PostulacionService } from '../../../core/services/postulacion.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { PostulacionDocumentoResponse, PostulacionResponse } from '../../../core/models/tecnico.models';

type PostulacionStep = 1 | 2 | 3 | 4 | 5;

interface DocumentoRequerido {
  tipo: string;
  titulo: string;
  descripcion: string;
  requerido: boolean;
}

const DOCUMENTOS_REQUERIDOS: DocumentoRequerido[] = [
  {
    tipo: 'DNI',
    titulo: 'Documento de identidad',
    descripcion: 'DNI, carnet o documento oficial por ambos lados.',
    requerido: true,
  },
  {
    tipo: 'CERTIFICADO_TECNICO',
    titulo: 'Certificado tecnico',
    descripcion: 'Documento que acredite tu experiencia o capacitacion.',
    requerido: true,
  },
  {
    tipo: 'ANTECEDENTES_PENALES',
    titulo: 'Antecedentes penales',
    descripcion: 'Certificado vigente para revision administrativa.',
    requerido: true,
  },
  {
    tipo: 'FOTO_PERFIL',
    titulo: 'Foto de perfil',
    descripcion: 'Imagen clara para tu perfil publico.',
    requerido: false,
  },
  {
    tipo: 'OTRO',
    titulo: 'Otro documento',
    descripcion: 'Agrega cualquier respaldo adicional.',
    requerido: false,
  },
];


@Component({
  selector: 'app-postular',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './postular.component.html',
  styleUrl: './postular.component.scss',
})
export class PostularComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly postulacionService = inject(PostulacionService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);

  readonly documentosRequeridos = DOCUMENTOS_REQUERIDOS;

  readonly step = signal<PostulacionStep>(1);
  readonly loading = signal(false);
  readonly uploadingDoc = signal<string | null>(null);
  readonly downloadingDoc = signal<number | null>(null);
  readonly deletingDoc = signal<number | null>(null);
  readonly localPreviewUrls = signal<Record<string, string>>({});
  readonly errorMessage = signal<string | null>(null);
  readonly yaTienePendiente = signal(false);

  readonly postulacion = signal<PostulacionResponse | null>(null);
  readonly documentos = signal<PostulacionDocumentoResponse[]>([]);

  readonly datosForm = this.fb.nonNullable.group({
    nombrePublico: ['', [Validators.required, Validators.maxLength(150)]],
    telefonoTrabajo: ['', [Validators.required, Validators.maxLength(50)]],
    nombreComercial: ['', [Validators.maxLength(150)]],
    experienciaAnios: [0, [Validators.required, Validators.min(0), Validators.max(60)]],
    descripcionExperiencia: ['', [Validators.required, Validators.minLength(50), Validators.maxLength(2000)]],
  });

  ngOnInit(): void {
    this.cargarPostulacionActiva(false);
  }

  readonly documentosRequeridosCompletos = computed(() =>
    DOCUMENTOS_REQUERIDOS
      .filter((doc) => doc.requerido)
      .every((doc) => this.documentos().some((uploaded) => uploaded.tipoDocumento === doc.tipo)),
  );

  readonly progreso = computed(() => {
    const stepProgress = (this.step() - 1) * 20;
    const requiredUploaded = DOCUMENTOS_REQUERIDOS
      .filter((doc) => doc.requerido)
      .filter((doc) => this.documentos().some((uploaded) => uploaded.tipoDocumento === doc.tipo)).length;
    return Math.min(100, stepProgress + requiredUploaded * 7);
  });

  readonly numeroPostulacion = computed(() => {
    const id = this.postulacion()?.id ?? 0;
    return `POS-${new Date().getFullYear()}-${String(id).padStart(6, '0')}`;
  });

  docPorTipo(tipo: string): PostulacionDocumentoResponse | undefined {
    return this.documentos().find((doc) => doc.tipoDocumento === tipo);
  }

  abrirDocumento(doc: PostulacionDocumentoResponse): void {
    if (this.downloadingDoc()) {
      return;
    }

    const viewer = window.open('', '_blank');
    this.downloadingDoc.set(doc.id);
    this.postulacionService.descargarDocumentoArchivo(doc.archivoUrl).subscribe({
      next: (blob) => {
        this.downloadingDoc.set(null);
        const objectUrl = URL.createObjectURL(blob);
        if (viewer) {
          viewer.location.href = objectUrl;
        } else {
          const link = document.createElement('a');
          link.href = objectUrl;
          link.target = '_blank';
          link.rel = 'noopener';
          link.click();
        }
        setTimeout(() => URL.revokeObjectURL(objectUrl), 60_000);
      },
      error: (err) => {
        this.downloadingDoc.set(null);
        viewer?.close();
        this.toast.error(extractErrorMessage(err, 'No se pudo abrir el documento.'));
      },
    });
  }

  irPaso(step: PostulacionStep): void {
    if (step < this.step() || (this.postulacion() && step <= 5)) {
      this.step.set(step);
    }
  }


  continuarExperiencia(): void {
    if (this.datosForm.invalid) {
      this.datosForm.markAllAsTouched();
      this.toast.error('Describe tus categorias, servicios y experiencia con al menos 50 caracteres antes de continuar.');
      return;
    }
    if (this.postulacion()) {
      this.step.set(3);
      return;
    }
    this.enviarDatos(3);
  }

  enviarDatos(nextStep: PostulacionStep = 3): void {
    if (this.datosForm.invalid) {
      this.datosForm.markAllAsTouched();
      return;
    }
    this.errorMessage.set(null);
    this.yaTienePendiente.set(false);
    this.loading.set(true);

    this.postulacionService.postular(this.datosForm.getRawValue()).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.postulacion.set(res);
        this.documentos.set(res.documentos ?? []);
        this.step.set(nextStep);
        this.toast.success('Postulacion creada. Ahora sube tus documentos.');
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        if (err.status === 409) {
          this.cargarPostulacionActiva(true);
          return;
        }
        this.errorMessage.set(extractErrorMessage(err, 'No se pudo crear la postulacion.'));
      },
    });
  }

  private cargarPostulacionActiva(mostrarAviso: boolean): void {
    this.postulacionService.misPostulaciones().subscribe({
      next: (postulaciones) => {
        const activa = postulaciones.find((item) => item.estado === 'PENDIENTE' || item.estado === 'OBSERVADA');
        if (!activa) {
          if (mostrarAviso) {
            this.yaTienePendiente.set(true);
          }
          return;
        }

        this.yaTienePendiente.set(false);
        this.postulacion.set(activa);
        this.documentos.set(activa.documentos ?? []);
        this.datosForm.patchValue({
          nombrePublico: activa.nombrePublico ?? '',
          telefonoTrabajo: activa.telefonoTrabajo ?? '',
          nombreComercial: activa.nombreComercial ?? '',
          experienciaAnios: activa.experienciaAnios ?? 0,
          descripcionExperiencia: activa.descripcionExperiencia ?? '',
        });
        this.step.set(this.documentosRequeridosCompletos() ? 4 : 3);
        if (mostrarAviso) {
          this.toast.success('Ya tenias una postulacion abierta. Continuamos desde documentos.');
        }
      },
      error: () => {
        if (mostrarAviso) {
          this.yaTienePendiente.set(true);
        }
      },
    });
  }

  subirArchivo(tipoDocumento: string, event: Event): void {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0];
    if (!archivo || !this.postulacion()) {
      return;
    }
    if (archivo.size > 10 * 1024 * 1024) {
      this.toast.error('El archivo no debe superar 10 MB.');
      input.value = '';
      return;
    }
    const permitidos = ['application/pdf', 'image/jpeg', 'image/png', 'image/webp'];
    if (!permitidos.includes(archivo.type)) {
      this.toast.error('Solo puedes subir PDF, JPG, PNG o WEBP.');
      input.value = '';
      return;
    }

    this.uploadingDoc.set(tipoDocumento);
    const previewUrl = archivo.type.startsWith('image/') ? URL.createObjectURL(archivo) : '';
    this.postulacionService.subirDocumentoArchivo(this.postulacion()!.id, tipoDocumento, archivo).subscribe({
      next: (doc) => {
        this.uploadingDoc.set(null);
        this.documentos.update((list) => [
          ...list.filter((item) => item.tipoDocumento !== tipoDocumento),
          doc,
        ]);
        if (previewUrl) {
          const previous = this.localPreviewUrls()[tipoDocumento];
          if (previous) URL.revokeObjectURL(previous);
          this.localPreviewUrls.update((items) => ({ ...items, [tipoDocumento]: previewUrl }));
        }
        this.toast.success('Documento subido correctamente.');
        input.value = '';
      },
      error: (err) => {
        if (previewUrl) URL.revokeObjectURL(previewUrl);
        this.uploadingDoc.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo subir el documento.'));
        input.value = '';
      },
    });
  }

  eliminarDocumento(doc: PostulacionDocumentoResponse): void {
    if (!this.postulacion() || !confirm('¿Deseas eliminar este documento?')) return;
    this.deletingDoc.set(doc.id);
    this.postulacionService.eliminarDocumento(this.postulacion()!.id, doc.id).subscribe({
      next: () => {
        this.documentos.update((items) => items.filter((item) => item.id !== doc.id));
        const preview = this.localPreviewUrls()[doc.tipoDocumento];
        if (preview) URL.revokeObjectURL(preview);
        this.localPreviewUrls.update((items) => {
          const next = { ...items }; delete next[doc.tipoDocumento]; return next;
        });
        this.deletingDoc.set(null);
        this.toast.success('Documento eliminado. Puedes cargar uno nuevo.');
      },
      error: (err) => {
        this.deletingDoc.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo eliminar el documento.'));
      },
    });
  }

  continuarRevision(): void {
    if (!this.documentosRequeridosCompletos()) {
      this.toast.error('Sube los documentos obligatorios antes de continuar.');
      return;
    }
    this.step.set(4);
  }

  enviarRevision(): void {
    this.step.set(5);
    this.toast.success('Postulacion enviada a revision administrativa.');
  }

  finalizar(): void {
    this.router.navigate(['/app/estado-postulacion']);
  }
}

