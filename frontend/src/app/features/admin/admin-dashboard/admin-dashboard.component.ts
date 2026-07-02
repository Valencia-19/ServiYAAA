import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { TecnicoAdminResumenResponse, TecnicoResponse } from '../../../core/models/tecnico.models';
import { TecnicoService } from '../../../core/services/tecnico.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { PendingFeatureComponent } from '../../../shared/ui/pending-feature/pending-feature.component';

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [RouterLink, DatePipe, PendingFeatureComponent],
  templateUrl: './admin-dashboard.component.html',
})
export class AdminDashboardComponent implements OnInit {
  private readonly tecnicoService = inject(TecnicoService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly resumen = signal<TecnicoAdminResumenResponse | null>(null);
  readonly tecnicos = signal<TecnicoResponse[]>([]);
  readonly procesandoTecnicoId = signal<number | null>(null);

  ngOnInit(): void {
    this.tecnicoService.resumenAdmin().subscribe({
      next: (resumen) => {
        this.resumen.set(resumen);
        this.cargarTecnicos();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No se pudo cargar el resumen tecnico de MS3.'));
      },
    });
  }

  private cargarTecnicos(): void {
    this.tecnicoService.listarTecnicos().subscribe({
      next: (tecnicos) => {
        this.tecnicos.set(tecnicos.slice(0, 5));
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No se pudo cargar el listado de tecnicos.'));
      },
    });
  }

  deshabilitarTecnico(tecnico: TecnicoResponse): void {
    if (!confirm(`Deshabilitar la funcionalidad tecnica de ${tecnico.nombre}?`)) return;
    this.procesandoTecnicoId.set(tecnico.id);
    this.tecnicoService.deshabilitarTecnico(tecnico.id).subscribe({
      next: (actualizado) => {
        this.procesandoTecnicoId.set(null);
        this.actualizarTecnicoEnLista(actualizado);
        this.refrescarResumen();
        this.toast.info('Tecnico deshabilitado. El usuario conserva su cuenta de cliente.');
      },
      error: (err) => {
        this.procesandoTecnicoId.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo deshabilitar el tecnico.'));
      },
    });
  }

  habilitarTecnico(tecnico: TecnicoResponse): void {
    this.procesandoTecnicoId.set(tecnico.id);
    this.tecnicoService.habilitarTecnico(tecnico.id).subscribe({
      next: (actualizado) => {
        this.procesandoTecnicoId.set(null);
        this.actualizarTecnicoEnLista(actualizado);
        this.refrescarResumen();
        this.toast.success('Tecnico habilitado nuevamente.');
      },
      error: (err) => {
        this.procesandoTecnicoId.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo habilitar el tecnico.'));
      },
    });
  }

  private actualizarTecnicoEnLista(actualizado: TecnicoResponse): void {
    this.tecnicos.update((items) => items.map((item) => item.id === actualizado.id ? actualizado : item));
  }

  private refrescarResumen(): void {
    this.tecnicoService.resumenAdmin().subscribe({
      next: (resumen) => this.resumen.set(resumen),
      error: () => undefined,
    });
  }
  badgeActivo(tecnico: TecnicoResponse): string {
    return tecnico.activo ? 'badge-success' : 'badge-neutral';
  }
}
