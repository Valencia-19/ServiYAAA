import { CommonModule, DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CustomerRequestService } from '../../../core/services/customer-request.service';
import { ToastService } from '../../../core/services/toast.service';
import { ServiceRequest } from '../../../core/models/service-request.models';
import { CustomerProfileService } from '../../../core/services/customer-profile.service';

@Component({
  selector: 'app-request-status',
  standalone: true,
  imports: [CommonModule, RouterLink, DatePipe],
  templateUrl: './request-status.component.html',
  styleUrl: './request-status.component.scss',
})
export class RequestStatusComponent {
  private readonly requestService = inject(CustomerRequestService);
  private readonly profileService = inject(CustomerProfileService);
  private readonly toast = inject(ToastService);

  readonly customerId = signal<number | null>(null);
  readonly loading = signal(true);
  readonly requests = signal<ServiceRequest[]>([]);
  readonly activeCount = computed(() => this.requests().filter((r) => !['FINALIZADA', 'CANCELADA'].includes(r.estado)).length);
  readonly completedCount = computed(() => this.requests().filter((r) => r.estado === 'FINALIZADA').length);
  readonly steps = ['CREADA', 'BUSCANDO_TECNICO', 'ASIGNADA', 'EN_CAMINO', 'EN_PROCESO', 'FINALIZADA'];

  constructor() {
    this.profileService.loadMyProfile().subscribe({
      next: (profile) => {
        this.customerId.set(profile.id);
        this.refresh();
      },
      error: () => {
        this.toast.error('No se pudo identificar al cliente.');
        this.loading.set(false);
      },
    });
  }

  refresh(): void {
    if (!this.customerId()) {
      return;
    }
    this.loading.set(true);
    this.requestService.listRequestsByClient(this.customerId()!).subscribe({
      next: (requests) => {
        this.requests.set(requests);
        this.loading.set(false);
      },
      error: () => {
        this.toast.error('No se pudo cargar el estado de las solicitudes.');
        this.loading.set(false);
      },
    });
  }

  trackProgress(request: ServiceRequest): number {
    const currentIndex = this.steps.indexOf(request.estado);
    if (currentIndex < 0) {
      return 8;
    }
    return Math.max(14, Math.round(((currentIndex + 1) / this.steps.length) * 100));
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
}
