import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { PostulacionService } from '../../../core/services/postulacion.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { EstadoPostulacion, PostulacionDocumentoResponse, PostulacionResponse } from '../../../core/models/tecnico.models';

@Component({
  selector: 'app-estado-postulacion',
  standalone: true,
  imports: [RouterLink, DatePipe],
  templateUrl: './estado-postulacion.component.html',
  styleUrl: './estado-postulacion.component.scss',
})
export class EstadoPostulacionComponent implements OnInit {
  private readonly postulacionService = inject(PostulacionService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly downloadingDoc = signal<number | null>(null);
  readonly postulaciones = signal<PostulacionResponse[]>([]);
  readonly postulacionActual = computed(() => this.postulaciones()[0] ?? null);
  readonly progreso = computed(() => this.progressFor(this.postulacionActual()?.estado));
  readonly numeroPostulacion = computed(() => {
    const id = this.postulacionActual()?.id ?? 0;
    return `POS-${new Date().getFullYear()}-${String(id).padStart(6, '0')}`;
  });
  readonly puedeNuevaPostulacion = computed(() => {
    const actual = this.postulacionActual();
    return !actual || ['RECHAZADA', 'OBSERVADA'].includes(actual.estado);
  });

  ngOnInit(): void {
    this.postulacionService.misPostulaciones().subscribe({
      next: (list) => {
        this.loading.set(false);
        this.postulaciones.set([...list].sort((a, b) => b.id - a.id));
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No se pudo cargar tus postulaciones.'));
      },
    });
  }

  badgeClass(estado: string): string {
    switch (estado) {
      case 'APROBADA':
        return 'badge-success';
      case 'RECHAZADA':
        return 'badge-danger';
      case 'OBSERVADA':
        return 'badge-warning';
      default:
        return 'badge-info';
    }
  }

  estadoTexto(estado?: EstadoPostulacion): string {
    switch (estado) {
      case 'APROBADA':
        return 'Aprobada';
      case 'RECHAZADA':
        return 'Rechazada';
      case 'OBSERVADA':
        return 'Observada';
      default:
        return 'En revision';
    }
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

  stepClass(index: number, estado?: EstadoPostulacion): string {
    if (!estado) return '';
    const active = this.activeStep(estado);
    if (index < active) return 'done';
    if (index === active) return 'active';
    return '';
  }

  private activeStep(estado: EstadoPostulacion): number {
    if (estado === 'APROBADA') return 3;
    if (estado === 'RECHAZADA' || estado === 'OBSERVADA') return 1;
    return 1;
  }

  private progressFor(estado?: EstadoPostulacion): number {
    if (!estado) return 0;
    if (estado === 'APROBADA') return 100;
    if (estado === 'RECHAZADA') return 50;
    if (estado === 'OBSERVADA') return 60;
    return 70;
  }
}
