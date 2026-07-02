import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { AsignacionResponse } from '../../../core/models/asignacion.models';
import { EstadoTrabajoTecnico } from '../../../core/models/tecnico-workspace.models';
import { AsignacionService } from '../../../core/services/asignacion.service';
import { TecnicoService } from '../../../core/services/tecnico.service';
import { TecnicoWorkspaceService } from '../../../core/services/tecnico-workspace.service';

type FiltroTrabajo = EstadoTrabajoTecnico | 'TODOS';

const TABS: { label: string; estado: FiltroTrabajo }[] = [
  { label: 'Todos', estado: 'TODOS' },
  { label: 'Pendientes', estado: 'PENDIENTE' },
  { label: 'En curso', estado: 'EN_CURSO' },
  { label: 'Finalizados', estado: 'FINALIZADO' },
  { label: 'Cancelados', estado: 'CANCELADO' },
];

@Component({
  selector: 'app-trabajos',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './trabajos.component.html',
  styleUrl: './trabajos.component.scss',
})
export class TrabajosComponent implements OnInit {
  private readonly tecnicoService = inject(TecnicoService);
  private readonly asignacionService = inject(AsignacionService);
  private readonly workspace = inject(TecnicoWorkspaceService);

  readonly tabs = TABS;
  readonly activeTab = signal<FiltroTrabajo>('TODOS');
  readonly trabajos = signal<AsignacionResponse[]>([]);
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly busqueda = signal('');

  readonly metricas = computed(() => {
    const trabajos = this.trabajos();
    return {
      pendientes: this.contarPorEstado(trabajos, 'PENDIENTE'),
      enCurso: this.contarPorEstado(trabajos, 'EN_CURSO'),
      finalizados: this.contarPorEstado(trabajos, 'FINALIZADO'),
      cancelados: this.contarPorEstado(trabajos, 'CANCELADO'),
      total: trabajos.length,
    };
  });

  readonly trabajosFiltrados = computed(() => {
    const tab = this.activeTab();
    const busqueda = this.busqueda().trim().toLowerCase();

    return this.trabajos().filter((trabajo) => {
      const estado = this.workspace.normalizarEstadoTrabajo(trabajo.estado);
      const cumpleTab = tab === 'TODOS' || estado === tab;
      const texto = `${trabajo.id} ${trabajo.solicitudId} ${trabajo.tecnicoId} ${trabajo.estado} ${trabajo.distanciaKm ?? ''}`.toLowerCase();
      return cumpleTab && (!busqueda || texto.includes(busqueda));
    });
  });

  readonly actividadReciente = computed(() => {
    return [...this.trabajos()]
      .sort((a, b) => new Date(b.fechaAsignacion ?? 0).getTime() - new Date(a.fechaAsignacion ?? 0).getTime())
      .slice(0, 4);
  });

  readonly resumenGrafico = computed(() => {
    const metricas = this.metricas();
    const total = metricas.total || 1;
    const finalizados = (metricas.finalizados / total) * 100;
    const enCurso = finalizados + (metricas.enCurso / total) * 100;
    const pendientes = enCurso + (metricas.pendientes / total) * 100;
    const cancelados = pendientes + (metricas.cancelados / total) * 100;

    return {
      finalizados: `${finalizados}%`,
      enCurso: `${enCurso}%`,
      pendientes: `${pendientes}%`,
      cancelados: `${cancelados}%`,
    };
  });

  ngOnInit(): void {
    this.tecnicoService.obtenerMiPerfil().subscribe({
      next: (tecnico) => this.cargarTrabajos(tecnico.id),
      error: () => {
        this.errorMessage.set('Aun no existe un perfil tecnico activo para cargar trabajos.');
        this.loading.set(false);
      },
    });
  }

  setTab(tab: FiltroTrabajo): void {
    this.activeTab.set(tab);
  }

  actualizarBusqueda(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.busqueda.set(input.value);
  }

  badgeEstado(estado: string): string {
    const normalizado = this.workspace.normalizarEstadoTrabajo(estado);
    if (normalizado === 'EN_CURSO') return 'badge-info';
    if (normalizado === 'FINALIZADO') return 'badge-success';
    if (normalizado === 'CANCELADO') return 'badge-danger';
    return 'badge-warning';
  }

  estadoVisual(estado: string): EstadoTrabajoTecnico {
    return this.workspace.normalizarEstadoTrabajo(estado);
  }

  estadoLegible(estado: string): string {
    const normalizado = this.estadoVisual(estado);
    if (normalizado === 'EN_CURSO') return 'En curso';
    if (normalizado === 'FINALIZADO') return 'Finalizado';
    if (normalizado === 'CANCELADO') return 'Cancelado';
    return 'Pendiente';
  }

  claseEstado(estado: string): string {
    const normalizado = this.estadoVisual(estado);
    if (normalizado === 'EN_CURSO') return 'status-progress';
    if (normalizado === 'FINALIZADO') return 'status-done';
    if (normalizado === 'CANCELADO') return 'status-cancelled';
    return 'status-pending';
  }

  iconoTrabajo(estado: string): string {
    const normalizado = this.estadoVisual(estado);
    if (normalizado === 'EN_CURSO') return 'GO';
    if (normalizado === 'FINALIZADO') return 'OK';
    if (normalizado === 'CANCELADO') return 'NO';
    return 'TR';
  }

  private cargarTrabajos(tecnicoId: number): void {
    this.asignacionService.listarTrabajosPorTecnico(tecnicoId).subscribe({
      next: (trabajos) => {
        this.trabajos.set(trabajos);
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set('No se pudieron cargar tus trabajos desde MS5.');
        this.loading.set(false);
      },
    });
  }

  private contarPorEstado(trabajos: AsignacionResponse[], estado: EstadoTrabajoTecnico): number {
    return trabajos.filter((trabajo) => this.workspace.normalizarEstadoTrabajo(trabajo.estado) === estado).length;
  }
}
