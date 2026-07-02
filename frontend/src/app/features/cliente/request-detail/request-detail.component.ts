import { CommonModule, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CustomerRequestService } from '../../../core/services/customer-request.service';
import { ToastService } from '../../../core/services/toast.service';
import { ServiceRequest } from '../../../core/models/service-request.models';
import { AsignacionService } from '../../../core/services/asignacion.service';
import { CandidatoDto } from '../../../core/models/asignacion.models';
import { TecnicoService } from '../../../core/services/tecnico.service';

@Component({
  selector: 'app-request-detail',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './request-detail.component.html',
  styleUrl: './request-detail.component.scss',
})
export class RequestDetailComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);
  private readonly requestService = inject(CustomerRequestService);
  private readonly toast = inject(ToastService);
  private readonly asignacionService = inject(AsignacionService);
  private readonly tecnicoService = inject(TecnicoService);

  readonly request = signal<ServiceRequest | null>(null);
  readonly loading = signal(true);
  readonly canceling = signal(false);
  readonly cancelForm = this.fb.nonNullable.group({
    motivo: ['', [Validators.required, Validators.maxLength(255)]],
  });

  readonly candidatos = signal<CandidatoDto[]>([]);
  readonly buscandoCandidatos = signal(false);
  readonly asignandoTecnico = signal(false);
  readonly reporting = signal(false);
  readonly reportSent = signal(false);
  readonly reportForm = this.fb.nonNullable.group({
    motivo: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(1000)]],
  });

  constructor() {
    const requestId = Number(this.route.snapshot.paramMap.get('id'));
    this.load(requestId);
  }

  canCancel(): boolean {
    return !['CANCELADA', 'FINALIZADA'].includes(this.request()?.estado ?? '');
  }

  canSelectTechnician(): boolean {
    // La seleccion manual pertenece al rol TRABAJADOR despues de aceptar la cotizacion.
    return false;
  }

  buscarTecnicos(): void {
    const reqId = this.request()?.id;
    if (!reqId) return;

    this.buscandoCandidatos.set(true);
    this.asignacionService.obtenerCandidatos(reqId).subscribe({
      next: (candidatos) => {
        // Obtenemos los nombres de cada tecnico
        candidatos.forEach(c => {
          this.tecnicoService.obtenerPorId(c.tecnicoId).subscribe({
            next: (tecnico) => c.nombre = tecnico.nombre,
            error: () => c.nombre = 'Desconocido'
          });
        });

        this.candidatos.set(candidatos);
        this.buscandoCandidatos.set(false);
        if (candidatos.length === 0) {
          this.toast.info('No se encontraron técnicos cercanos disponibles.');
        } else {
          this.toast.success(`Se encontraron ${candidatos.length} técnicos.`);
        }
      },
      error: () => {
        this.toast.error('Error al buscar técnicos.');
        this.buscandoCandidatos.set(false);
      }
    });
  }

  seleccionarTecnico(tecnicoId: number): void {
    const reqId = this.request()?.id;
    if (!reqId) return;

    this.asignandoTecnico.set(true);
    this.asignacionService.asignarManualmente(reqId, tecnicoId).subscribe({
      next: () => {
        this.toast.success('Oferta enviada al técnico. Esperando confirmación.');
        this.asignandoTecnico.set(false);
        this.candidatos.set([]); // limpiar lista
        this.load(reqId); // recargar
      },
      error: () => {
        this.toast.error('Error al enviar oferta al técnico.');
        this.asignandoTecnico.set(false);
      }
    });
  }

  reportTechnician(): void {
    const current = this.request();
    if (!current?.tecnicoAsignadoId || this.reportForm.invalid) {
      this.reportForm.markAllAsTouched();
      return;
    }
    this.reporting.set(true);
    this.asignacionService.reportarTecnico(
      current.id, current.tecnicoAsignadoId, this.reportForm.getRawValue().motivo
    ).subscribe({
      next: () => {
        this.reporting.set(false);
        this.reportSent.set(true);
        this.reportForm.reset();
        this.toast.success('Reporte enviado a ServiYa.');
      },
      error: () => {
        this.reporting.set(false);
        this.toast.error('No se pudo enviar el reporte.');
      },
    });
  }

  cancel(): void {
    if (!this.request() || this.cancelForm.invalid) {
      this.cancelForm.markAllAsTouched();
      return;
    }

    this.canceling.set(true);
    this.requestService.cancelRequest(this.request()!.id, this.cancelForm.getRawValue().motivo, this.request()!.clienteId).subscribe({
      next: (request) => {
        this.request.set(request);
        this.toast.success('Solicitud cancelada.');
        this.canceling.set(false);
      },
      error: () => {
        this.toast.error('No se pudo cancelar la solicitud.');
        this.canceling.set(false);
      },
    });
  }

  statusTone(status: string): string {
    switch (status) {
      case 'FINALIZADA':
        return 'badge-success';
      case 'CANCELADA':
        return 'badge-danger';
      case 'BUSCANDO_TECNICO':
      case 'ASIGNADA':
      case 'EN_CAMINO':
      case 'EN_PROCESO':
        return 'badge-info';
      default:
        return 'badge-warning';
    }
  }

  statusLabel(status: string): string {
    return status.replace(/_/g, ' ');
  }

  private load(requestId: number): void {
    this.loading.set(true);
    this.requestService.getRequest(requestId).subscribe({
      next: (request) => {
        this.request.set(request);
        this.loading.set(false);
        
        if (this.canSelectTechnician()) {
          this.buscarTecnicos();
        }
      },
      error: () => {
        this.toast.error('No se pudo cargar el detalle.');
        this.loading.set(false);
      },
    });
  }
}
