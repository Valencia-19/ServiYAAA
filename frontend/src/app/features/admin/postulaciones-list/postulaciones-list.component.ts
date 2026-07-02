import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { PostulacionService } from '../../../core/services/postulacion.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { PostulacionResponse } from '../../../core/models/tecnico.models';

const ESTADOS = ['PENDIENTE', 'OBSERVADA', 'APROBADA', 'RECHAZADA'];

@Component({
  selector: 'app-postulaciones-list',
  standalone: true,
  imports: [RouterLink, DatePipe],
  templateUrl: './postulaciones-list.component.html',
  styles: [
    `
      .filter-tabs { display: flex; gap: var(--sp-2); flex-wrap: wrap; }
      .filter-tab {
        border: 1.5px solid var(--c-border);
        background: var(--c-surface);
        padding: 8px 18px;
        border-radius: var(--r-pill);
        font-weight: 600;
        font-size: 0.85rem;
        cursor: pointer;
        color: var(--c-text-muted);
        transition: var(--transition);
      }
      .filter-tab:hover { border-color: var(--c-primary-400); }
      .filter-tab.active {
        background: linear-gradient(135deg, var(--c-primary-600), var(--c-primary-500));
        border-color: transparent;
        color: #fff;
      }
      .postulaciones-table { width: 100%; border-collapse: collapse; }
      .postulaciones-table th, .postulaciones-table td { text-align: left; padding: var(--sp-3) var(--sp-4); border-bottom: 1px solid var(--c-border); font-size: 0.9rem; }
      .postulaciones-table th { color: var(--c-text-faint); font-weight: 600; font-size: 0.74rem; text-transform: uppercase; letter-spacing: 0.03em; }
    `,
  ],
})
export class PostulacionesListComponent implements OnInit {
  private readonly postulacionService = inject(PostulacionService);

  readonly estados = ESTADOS;
  readonly estadoSeleccionado = signal('PENDIENTE');
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly postulaciones = signal<PostulacionResponse[]>([]);

  ngOnInit(): void {
    this.cargar();
  }

  cambiarEstado(estado: string): void {
    this.estadoSeleccionado.set(estado);
    this.cargar();
  }

  private cargar(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.postulacionService.listar(this.estadoSeleccionado()).subscribe({
      next: (list) => {
        this.loading.set(false);
        this.postulaciones.set(list);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No se pudieron cargar las postulaciones.'));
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
}
