import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { AsignacionOfertaResponse, CotizacionEvaluacionResponse, OfertaDetalleResponse } from '../../../core/models/asignacion.models';
import { AsignacionService } from '../../../core/services/asignacion.service';
import { TecnicoService } from '../../../core/services/tecnico.service';

type OfertaFiltro = 'TODAS' | 'NUEVAS' | 'RESPONDIDAS' | 'ASIGNADAS' | 'RECHAZADAS';

@Component({
  selector: 'app-ofertas',
  standalone: true,
  imports: [DatePipe, DecimalPipe],
  templateUrl: './ofertas.component.html',
  styleUrl: './ofertas.component.scss',
})
export class OfertasComponent implements OnInit {
  private readonly tecnicoService = inject(TecnicoService);
  private readonly asignacionService = inject(AsignacionService);

  readonly ofertas = signal<AsignacionOfertaResponse[]>([]);
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly processingOfertaId = signal<number | null>(null);
  readonly filtroActivo = signal<OfertaFiltro>('TODAS');
  readonly busqueda = signal('');
  readonly evaluaciones = signal<CotizacionEvaluacionResponse[]>([]);
  readonly detalle = signal<OfertaDetalleResponse | null>(null);
  readonly cargandoDetalle = signal(false);

  readonly estadisticas = computed(() => {
    const ofertas = this.ofertas();
    const nuevas = ofertas.filter((oferta) => oferta.estado === 'ENVIADA').length;
    const aceptadas = ofertas.filter((oferta) => oferta.estado === 'ACEPTADA').length;
    const rechazadas = ofertas.filter((oferta) => oferta.estado === 'RECHAZADA').length;

    return {
      nuevas,
      porRevisar: nuevas,
      respondidas: aceptadas + rechazadas,
      asignadas: aceptadas,
    };
  });

  readonly ofertasFiltradas = computed(() => {
    const filtro = this.filtroActivo();
    const busqueda = this.busqueda().trim().toLowerCase();

    return this.ofertas().filter((oferta) => {
      const cumpleFiltro =
        filtro === 'TODAS' ||
        (filtro === 'NUEVAS' && oferta.estado === 'ENVIADA') ||
        (filtro === 'RESPONDIDAS' && ['ACEPTADA', 'RECHAZADA'].includes(oferta.estado)) ||
        (filtro === 'ASIGNADAS' && oferta.estado === 'ACEPTADA') ||
        (filtro === 'RECHAZADAS' && oferta.estado === 'RECHAZADA');

      const texto = `${oferta.id} ${oferta.solicitudId} ${oferta.tecnicoId} ${oferta.estado}`.toLowerCase();
      return cumpleFiltro && (!busqueda || texto.includes(busqueda));
    });
  });

  ngOnInit(): void {
    this.tecnicoService.obtenerMiPerfil().subscribe({
      next: (tecnico) => this.cargarOfertas(tecnico.id),
      error: () => {
        this.errorMessage.set('Aun no existe un perfil tecnico activo para cargar ofertas.');
        this.loading.set(false);
      },
    });
  }

  aceptar(oferta: AsignacionOfertaResponse): void {
    this.processingOfertaId.set(oferta.id);
    this.asignacionService.aceptarOferta(oferta.id).subscribe({
      next: () => this.actualizarEstadoLocal(oferta.id, 'ACEPTADA'),
      error: () => {
        this.errorMessage.set('No se pudo aceptar la oferta. Revisa que siga en estado ENVIADA.');
        this.processingOfertaId.set(null);
      },
    });
  }

  rechazar(oferta: AsignacionOfertaResponse): void {
    this.processingOfertaId.set(oferta.id);
    this.asignacionService.rechazarOferta(oferta.id).subscribe({
      next: (actualizada) => {
        this.ofertas.update((ofertas) => ofertas.map((item) => (item.id === actualizada.id ? actualizada : item)));
        this.processingOfertaId.set(null);
      },
      error: () => {
        this.errorMessage.set('No se pudo rechazar la oferta. Revisa que siga en estado ENVIADA.');
        this.processingOfertaId.set(null);
      },
    });
  }

  responderEvaluacion(evaluacion: CotizacionEvaluacionResponse, aceptar: boolean): void {
    this.processingOfertaId.set(evaluacion.id);
    this.asignacionService.responderEvaluacion(evaluacion.id, aceptar).subscribe({
      next: (actualizada) => {
        this.evaluaciones.update((items) => items.map((item) => item.id === actualizada.id ? actualizada : item));
        this.processingOfertaId.set(null);
      },
      error: () => {
        this.errorMessage.set('No se pudo responder la oferta de evaluación.');
        this.processingOfertaId.set(null);
      },
    });
  }

  setFiltro(filtro: OfertaFiltro): void {
    this.filtroActivo.set(filtro);
  }

  actualizarBusqueda(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.busqueda.set(input.value);
  }

  verDetalles(oferta: AsignacionOfertaResponse): void {
    this.cargandoDetalle.set(true);
    this.errorMessage.set(null);
    this.asignacionService.obtenerDetalleOferta(oferta.id).subscribe({
      next: (detalle) => {
        this.detalle.set(detalle);
        this.cargandoDetalle.set(false);
      },
      error: () => {
        this.cargandoDetalle.set(false);
        this.errorMessage.set('No se pudieron cargar los detalles de esta oferta.');
      },
    });
  }

  cerrarDetalle(): void { this.detalle.set(null); }

  esEnlaceDisponible(url?: string | null): boolean {
    return !!url && !url.startsWith('local://');
  }

  abrirEvidencia(url: string): void {
    const viewer = window.open('', '_blank');
    this.asignacionService.descargarEvidencia(url).subscribe({
      next: (blob) => { const objectUrl = URL.createObjectURL(blob); if (viewer) viewer.location.href = objectUrl; setTimeout(() => URL.revokeObjectURL(objectUrl), 60000); },
      error: () => viewer?.close(),
    });
  }

  estadoLegible(estado: string): string {
    if (estado === 'ENVIADA') return 'Nueva';
    if (estado === 'ACEPTADA') return 'Asignada';
    if (estado === 'RECHAZADA') return 'Rechazada';
    return estado;
  }

  claseEstado(estado: string): string {
    if (estado === 'ENVIADA') return 'status-new';
    if (estado === 'ACEPTADA') return 'status-assigned';
    if (estado === 'RECHAZADA') return 'status-rejected';
    return 'status-review';
  }

  prioridadOferta(oferta: AsignacionOfertaResponse): string {
    return oferta.estado === 'ENVIADA' ? 'Alta prioridad' : 'En seguimiento';
  }

  private cargarOfertas(tecnicoId: number): void {
    this.asignacionService.listarEvaluacionesTecnico(tecnicoId).subscribe({
      next: (items) => this.evaluaciones.set(items),
      error: () => this.evaluaciones.set([]),
    });
    this.asignacionService.listarOfertasPorTecnico(tecnicoId).subscribe({
      next: (ofertas) => {
        this.ofertas.set(ofertas);
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set('No se pudieron cargar las ofertas desde MS5.');
        this.loading.set(false);
      },
    });
  }

  private actualizarEstadoLocal(ofertaId: number, estado: string): void {
    this.ofertas.update((ofertas) => ofertas.map((oferta) => (oferta.id === ofertaId ? { ...oferta, estado } : oferta)));
    this.processingOfertaId.set(null);
  }
}
