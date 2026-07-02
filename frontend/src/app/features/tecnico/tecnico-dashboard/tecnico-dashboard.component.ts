import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { TecnicoService } from '../../../core/services/tecnico.service';
import { TecnicoResponse } from '../../../core/models/tecnico.models';
import { TecnicoWorkspaceService } from '../../../core/services/tecnico-workspace.service';
import { AsignacionService } from '../../../core/services/asignacion.service';
import { AsignacionOfertaResponse, AsignacionResponse } from '../../../core/models/asignacion.models';

@Component({
  selector: 'app-tecnico-dashboard',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './tecnico-dashboard.component.html',
  styleUrl: './tecnico-dashboard.component.scss',
})
export class TecnicoDashboardComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly tecnicoService = inject(TecnicoService);
  private readonly asignacionService = inject(AsignacionService);
  private readonly workspace = inject(TecnicoWorkspaceService);

  readonly tecnico = signal<TecnicoResponse | null>(null);
  readonly ofertas = signal<AsignacionOfertaResponse[]>([]);
  readonly trabajos = signal<AsignacionResponse[]>([]);
  readonly loading = signal(true);

  readonly profileProgress = computed(() => this.workspace.calcularProgresoPerfil(this.tecnico()));
  readonly tecnicoName = computed(() => this.tecnico()?.nombre ?? this.auth.currentUser()?.email ?? 'Tecnico ServiYa');
  readonly nombreSaludo = computed(() => {
    const nombre = this.tecnicoName();
    return nombre.includes('@') ? nombre : nombre.split(' ')[0];
  });
  readonly statusClass = computed(() => {
    if (!this.tecnico()) return 'pending';
    return this.tecnico()?.activo ? '' : 'off';
  });
  readonly statusText = computed(() => {
    if (!this.tecnico()) return 'Pendiente';
    return this.tecnico()?.activo ? 'Disponible' : 'No disponible';
  });
  readonly metrics = computed(() => {
    const trabajos = this.trabajos();
    return [
      { label: 'Valoracion', value: `${this.tecnico()?.ranking ?? '0.0'}`, detail: 'Promedio de clientes', tone: 'primary', icon: 'VA' },
      { label: 'Ofertas recibidas', value: `${this.ofertas().length}`, detail: 'Desde MS5', tone: 'accent', icon: 'OF' },
      {
        label: 'Trabajos activos',
        value: `${this.workspace.contarTrabajosPorEstado(trabajos, 'EN_CURSO')}`,
        detail: 'En atencion',
        tone: 'success',
        icon: 'GO',
      },
      {
        label: 'Completados',
        value: `${this.workspace.contarTrabajosPorEstado(trabajos, 'FINALIZADO')}`,
        detail: 'Historial reciente',
        tone: 'warning',
        icon: 'OK',
      },
    ];
  });

  readonly ofertasPendientes = computed(() => this.ofertas().filter((oferta) => oferta.estado !== 'ACEPTADA').length);
  readonly trabajosActivos = computed(() =>
    this.trabajos().filter((trabajo) => this.workspace.normalizarEstadoTrabajo(trabajo.estado) === 'EN_CURSO'),
  );
  readonly proximosTrabajos = computed(() => {
    return [...this.trabajos()]
      .filter((trabajo) => this.workspace.normalizarEstadoTrabajo(trabajo.estado) !== 'FINALIZADO')
      .sort((a, b) => new Date(a.fechaAsignacion ?? 0).getTime() - new Date(b.fechaAsignacion ?? 0).getTime())
      .slice(0, 3);
  });
  readonly ofertasRecientes = computed(() =>
    [...this.ofertas()]
      .sort((a, b) => new Date(b.enviadaAt ?? 0).getTime() - new Date(a.enviadaAt ?? 0).getTime())
      .slice(0, 3),
  );
  readonly necesitaPerfil = computed(() => this.profileProgress().percent < 100);
  readonly notificaciones = computed(() => {
    const items = [];
    if (this.ofertasPendientes() > 0) {
      items.push({
        tone: 'warning',
        title: `Tienes ${this.ofertasPendientes()} oferta(s) disponible(s)`,
        detail: 'Revisa y responde antes de que expiren.',
      });
    }
    if (this.necesitaPerfil()) {
      items.push({
        tone: 'info',
        title: `Tu perfil esta ${this.profileProgress().percent}% completo`,
        detail: 'Completa la informacion faltante para recibir mas ofertas.',
      });
    }
    if (items.length === 0) {
      items.push({
        tone: 'success',
        title: 'Tu panel esta al dia',
        detail: 'No tienes alertas pendientes por ahora.',
      });
    }
    return items;
  });

  ngOnInit(): void {
    this.tecnicoService.obtenerMiPerfil().subscribe({
      next: (t) => {
        this.loading.set(false);
        this.tecnico.set(t);
        this.cargarAsignaciones(t.id);
      },
      error: () => this.loading.set(false),
    });
  }

  private cargarAsignaciones(tecnicoId: number): void {
    this.asignacionService.listarOfertasPorTecnico(tecnicoId).subscribe({
      next: (ofertas) => this.ofertas.set(ofertas),
      error: () => this.ofertas.set([]),
    });

    this.asignacionService.listarTrabajosPorTecnico(tecnicoId).subscribe({
      next: (trabajos) => this.trabajos.set(trabajos),
      error: () => this.trabajos.set([]),
    });
  }

  estadoTrabajo(estado: string): string {
    const normalizado = this.workspace.normalizarEstadoTrabajo(estado);
    if (normalizado === 'EN_CURSO') return 'En curso';
    if (normalizado === 'FINALIZADO') return 'Finalizado';
    if (normalizado === 'CANCELADO') return 'Cancelado';
    return 'Pendiente';
  }

  claseTrabajo(estado: string): string {
    const normalizado = this.workspace.normalizarEstadoTrabajo(estado);
    if (normalizado === 'EN_CURSO') return 'status-progress';
    if (normalizado === 'FINALIZADO') return 'status-done';
    if (normalizado === 'CANCELADO') return 'status-cancelled';
    return 'status-pending';
  }
}
