import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { PostulacionService } from '../../../core/services/postulacion.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { PostulacionDocumentoResponse, PostulacionResponse } from '../../../core/models/tecnico.models';

@Component({
  selector: 'app-postulacion-detalle',
  standalone: true,
  imports: [RouterLink, DatePipe, ReactiveFormsModule],
  templateUrl: './postulacion-detalle.component.html',
  styles: [
    `
      .detalle-wrap { max-width: 760px; margin: 0 auto; }
      .detalle-grid { display: grid; grid-template-columns: 1fr 1fr; gap: var(--sp-4); margin: 0; }
      .detalle-grid div { display: flex; flex-direction: column; gap: 4px; }
      .detalle-grid dt { font-size: 0.78rem; color: var(--c-text-faint); text-transform: uppercase; letter-spacing: 0.03em; }
      .detalle-grid dd { margin: 0; font-weight: 600; }
      .doc-list { list-style: none; margin: var(--sp-2) 0 0; padding: 0; display: flex; flex-direction: column; gap: var(--sp-2); }
      .doc-list li { display: flex; align-items: center; gap: var(--sp-3); padding: var(--sp-3); background: var(--c-surface-sunken); border-radius: var(--r-md); font-size: 0.85rem; }
      .doc-open { min-width: 0; border: 0; padding: 0; background: transparent; color: var(--c-primary); cursor: pointer; font: inherit; font-weight: 700; text-align: left; overflow: hidden; text-overflow: ellipsis; }
      .doc-open:disabled { cursor: wait; opacity: 0.7; }
      @media (max-width: 600px) { .detalle-grid { grid-template-columns: 1fr; } }
    `,
  ],
})
export class PostulacionDetalleComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly postulacionService = inject(PostulacionService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly procesando = signal(false);
  readonly downloadingDoc = signal<number | null>(null);
  readonly errorMessage = signal<string | null>(null);
  readonly postulacion = signal<PostulacionResponse | null>(null);

  readonly form = this.fb.nonNullable.group({
    observacion: [''],
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isSafeInteger(id) || id <= 0) {
      this.loading.set(false);
      this.errorMessage.set('El identificador de la postulación no es válido.');
      return;
    }
    this.postulacionService.obtener(id).subscribe({
      next: (p) => {
        this.loading.set(false);
        this.postulacion.set(p);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No se pudo cargar la postulación.'));
      },
    });
  }

  get esRevisable(): boolean {
    const estado = this.postulacion()?.estado;
    return estado === 'PENDIENTE' || estado === 'OBSERVADA';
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

  aprobar(): void {
    if (!this.postulacion()) return;
    this.procesando.set(true);
    this.postulacionService.aprobar(this.postulacion()!.id, this.form.getRawValue()).subscribe({
      next: (p) => {
        this.procesando.set(false);
        this.postulacion.set(p);
        this.toast.success('Postulación aprobada. El usuario ya tiene el rol TÉCNICO.');
      },
      error: (err) => {
        this.procesando.set(false);
        this.toast.error(extractErrorMessage(err, 'No se pudo aprobar la postulación.'));
      },
    });
  }

  rechazar(): void {
    if (!this.postulacion()) return;
    this.procesando.set(true);
    this.postulacionService.rechazar(this.postulacion()!.id, this.form.getRawValue()).subscribe({
      next: (p) => {
        this.procesando.set(false);
        this.postulacion.set(p);
        this.toast.info('Postulación rechazada.');
      },
      error: (err) => {
        this.procesando.set(false);
        this.toast.error(extractErrorMessage(err, 'No se pudo rechazar la postulación.'));
      },
    });
  }

  volver(): void {
    this.router.navigate(['/app/admin/postulaciones']);
  }
}
