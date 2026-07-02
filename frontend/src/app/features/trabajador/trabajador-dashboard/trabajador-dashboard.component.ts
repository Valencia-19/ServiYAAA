import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AsignacionService } from '../../../core/services/asignacion.service';
import { FinancialService } from '../../../core/services/financial.service';
import { ToastService } from '../../../core/services/toast.service';
import { WorkerService } from '../../../core/services/worker.service';
import { CandidatoDto, CotizacionEvaluacionResponse, TecnicoReporteResponse } from '../../../core/models/asignacion.models';
import { ModalidadPrecio } from '../../../core/models/financial.models';
import { ServiceRequest } from '../../../core/models/service-request.models';

@Component({
  selector: 'app-trabajador-dashboard',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <section class="stack gap-5">
      <header class="worker-hero">
        <div>
          <span class="worker-kicker">Operaciones ServiYa</span>
          <h1>Panel del trabajador</h1>
          <p>Revisa solicitudes, registra cotizaciones y asigna técnicos después de la aceptación del cliente.</p>
        </div>
        <button class="btn btn-outline" type="button" (click)="cargar()" [disabled]="loading()">Actualizar</button>
      </header>

      <div class="worker-metrics">
        <article class="card"><span>Total</span><strong>{{ solicitudes().length }}</strong></article>
        <article class="card"><span>En revisión</span><strong>{{ contar('EN_REVISION') }}</strong></article>
        <article class="card"><span>Pendientes de cotización</span><strong>{{ contar('PENDIENTE_COTIZACION') }}</strong></article>
        <article class="card"><span>Listas para asignar</span><strong>{{ contar('COTIZACION_ACEPTADA') }}</strong></article>
      </div>

      @if (reportes().length) {
        <section class="card">
          <h2>Reportes abiertos sobre tecnicos</h2>
          <div class="stack gap-3">
            @for (reporte of reportes(); track reporte.id) {
              <div class="info-box">
                <strong>Solicitud #{{ reporte.solicitudId }} · Tecnico #{{ reporte.tecnicoId }}</strong>
                <p>{{ reporte.motivo }}</p>
                <span class="badge badge-warning">{{ reporte.estado }}</span>
              </div>
            }
          </div>
        </section>
      }

      @if (loading()) {
        <div class="card">Cargando solicitudes...</div>
      } @else if (solicitudes().length === 0) {
        <div class="alert alert-info">No hay solicitudes registradas.</div>
      } @else {
        <div class="worker-layout">
          <div class="request-list">
            @for (item of solicitudes(); track item.id) {
              <button type="button" class="request-card" [class.active]="seleccionada()?.id === item.id" (click)="seleccionar(item)">
                <div class="row-between">
                  <strong>{{ item.codigo || ('Solicitud #' + item.id) }}</strong>
                  <span class="badge" [class]="tono(item.estado)">{{ etiqueta(item.estado) }}</span>
                </div>
                <h3>{{ item.servicioNombre }}</h3>
                <p>{{ item.descripcion }}</p>
                <small>{{ item.direccionTexto }}</small>
              </button>
            }
          </div>

          @if (seleccionada(); as solicitud) {
            <div class="stack gap-4">
              <article class="card">
                <div class="row-between">
                  <div><span class="muted">{{ solicitud.codigo }}</span><h2>{{ solicitud.servicioNombre }}</h2></div>
                  <span class="badge" [class]="tono(solicitud.estado)">{{ etiqueta(solicitud.estado) }}</span>
                </div>
                <p>{{ solicitud.descripcion }}</p>
                  <div class="detail-grid">
                  <div><span>Cliente</span><strong>#{{ solicitud.clienteId }}</strong></div>
                  <div><span>Ubicación</span><strong>{{ solicitud.direccionTexto }}</strong></div>
                  <div><span>Prioridad</span><strong>{{ solicitud.prioridad }}</strong></div>
                  <div><span>Técnico</span><strong>{{ solicitud.tecnicoAsignadoId || 'Sin asignar' }}</strong></div>
                </div>
                <div class="action-row">
                  <button class="btn btn-outline btn-sm" type="button" (click)="cambiarEstado('EN_REVISION')">Iniciar revisión</button>
                  <button class="btn btn-outline btn-sm" type="button" (click)="cambiarEstado('VISITA_REQUERIDA')">Requerir visita</button>
                </div>
              </article>

              @if (['EN_REVISION', 'VISITA_REQUERIDA', 'PENDIENTE_COTIZACION'].includes(solicitud.estado)) {
                <article class="card">
                  <div class="row-between">
                    <div><h2>Técnico evaluador</h2><p>Selecciona quién realizará la evaluación virtual o presencial antes de cotizar.</p></div>
                    <button class="btn btn-outline" type="button" (click)="buscarCotizadores()" [disabled]="buscandoCotizador()">Buscar técnicos</button>
                  </div>
                  <section class="evidence-panel">
                    <h3>Evidencias del cliente</h3>
                    @if (solicitud.archivos.length) {
                      <div class="evidence-list">@for (archivo of solicitud.archivos; track archivo.id) {
                        <button class="btn btn-outline btn-sm" type="button" (click)="abrirEvidencia(archivo.archivoUrl)">{{ archivo.nombre }}</button>
                      }</div>
                    } @else { <p class="muted">El cliente no adjuntó evidencias.</p> }
                  </section>
                  @for (evaluacion of evaluaciones(); track evaluacion.id) {
                    <div class="alert alert-info">Evaluación {{ evaluacion.tipo }} · {{ evaluacion.estado }} · Técnico #{{ evaluacion.tecnicoId }}</div>
                  }
                  @if (cotizadores().length) {
                    <div class="candidate-list">
                      @for (candidato of cotizadores(); track candidato.tecnicoId) {
                        <div class="candidate">
                          <div><strong>{{ candidato.nombre }}</strong><small>{{ candidato.ranking }} estrellas · {{ candidato.distanciaKm | number:'1.1-2' }} km</small></div>
                          <div class="row gap-2">
                            <button class="btn btn-secondary btn-sm" type="button" (click)="enviarEvaluacion(candidato.tecnicoId, 'VIRTUAL')">Virtual</button>
                            <button class="btn btn-primary btn-sm" type="button" (click)="enviarEvaluacion(candidato.tecnicoId, 'PRESENCIAL')">Presencial</button>
                          </div>
                        </div>
                      }
                    </div>
                  }
                </article>
              }

              <article class="card">
                <h2>Nueva cotización</h2>
                @if (!solicitud.clienteAuthUserId) {
                  <div class="alert alert-warning">Esta solicitud heredada no tiene clienteAuthUserId; no se puede cotizar de forma segura.</div>
                } @else {
                  <form [formGroup]="cotizacionForm" (ngSubmit)="crearCotizacion()">
                    <div class="grid grid-2">
                      <div class="field"><label>Modalidad</label><select class="select" formControlName="modalidadPrecio"><option value="FIJO">Fijo</option><option value="UNIDAD">Por unidad</option><option value="METRO">Por metro</option><option value="COTIZACION">Cotización técnica</option></select></div>
                      <div class="field"><label>Vigente hasta</label><input class="input" type="datetime-local" formControlName="vigenteHasta" /></div>
                    </div>
                    <div class="field"><label>Descripción y alcance</label><textarea class="textarea" formControlName="descripcion"></textarea></div>
                    <div class="grid grid-2">
                      @if (requiereCantidad()) {
                        <div class="field"><label>Cantidad</label><input class="input" type="number" min="0.001" step="0.001" formControlName="cantidad" /></div>
                        <div class="field"><label>Unidad</label><input class="input" formControlName="unidad" placeholder="UNIDAD o METRO" /></div>
                      }
                      @if (cotizacionForm.controls.modalidadPrecio.value !== 'COTIZACION') {
                        <div class="field"><label>{{ cotizacionForm.controls.modalidadPrecio.value === 'FIJO' ? 'Precio fijo' : 'Precio unitario' }}</label><input class="input" type="number" min="0" step="0.01" formControlName="precioUnitario" /></div>
                      }
                      <div class="field"><label>Mano de obra</label><input class="input" type="number" min="0" step="0.01" formControlName="manoObra" /></div>
                      <div class="field"><label>Materiales</label><input class="input" type="number" min="0" step="0.01" formControlName="materiales" /></div>
                      <div class="field"><label>Descuento</label><input class="input" type="number" min="0" step="0.01" formControlName="descuento" /></div>
                    </div>
                    <label class="visit-check"><input type="checkbox" formControlName="requiereVisita" /> Requiere visita técnica pagada</label>
                    @if (cotizacionForm.controls.requiereVisita.value) {
                      <div class="field"><label>Tarifa visible de visita</label><input class="input" type="number" min="0.01" step="0.01" formControlName="tarifaVisita" /></div>
                    }
                    <button class="btn btn-primary" type="submit" [disabled]="saving() || cotizacionForm.invalid">{{ saving() ? 'Enviando...' : 'Enviar cotización' }}</button>
                  </form>
                }
              </article>

              @if (solicitud.estado === 'COTIZACION_ACEPTADA') {
                <article class="card">
                  <div class="row-between"><div><h2>Asignar técnico</h2><p>La cotización ya fue aceptada y el precio está congelado.</p></div><button class="btn btn-outline" type="button" (click)="buscarCandidatos()" [disabled]="buscando()">Buscar candidatos</button></div>
                  @if (candidatos().length) {
                    <div class="candidate-list">
                      @for (candidato of candidatos(); track candidato.tecnicoId) {
                        <div class="candidate"><div><strong>Técnico #{{ candidato.tecnicoId }}</strong><small>Puntaje {{ candidato.scoreTotal | number:'1.1-2' }} · {{ candidato.distanciaKm | number:'1.1-2' }} km</small></div><button class="btn btn-primary btn-sm" type="button" (click)="asignar(candidato.tecnicoId)" [disabled]="assigning()">Enviar oferta</button></div>
                      }
                    </div>
                  }
                </article>
              }
            </div>
          }
        </div>
      }
    </section>
  `,
  styles: [`
    .worker-hero{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:32px;border-radius:24px;background:linear-gradient(135deg,#071f36,#12538f);color:#fff}.worker-hero h1{color:#fff;font-size:clamp(2rem,4vw,3rem)}.worker-hero p{color:#d8e8fb;max-width:720px}.worker-hero .btn{color:#fff;border-color:#ffffff80}.worker-kicker{color:#ffb05d;font-weight:800;text-transform:uppercase;letter-spacing:.08em;font-size:.78rem}.worker-metrics{display:grid;grid-template-columns:repeat(4,1fr);gap:16px}.worker-metrics span{color:var(--c-text-muted);font-size:.8rem;text-transform:uppercase;font-weight:800}.worker-metrics strong{display:block;font-size:2rem;color:var(--c-primary-900)}.worker-layout{display:grid;grid-template-columns:minmax(280px,.7fr) minmax(0,1.3fr);gap:24px;align-items:start}.request-list{display:grid;gap:12px;max-height:75vh;overflow:auto}.request-card{text-align:left;border:1px solid var(--c-border);background:#fff;border-radius:18px;padding:18px;cursor:pointer}.request-card.active{border-color:var(--c-primary-500);box-shadow:0 0 0 3px var(--c-primary-100)}.request-card h3{margin-top:12px}.request-card p{display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}.detail-grid{display:grid;grid-template-columns:repeat(2,1fr);gap:12px;margin:20px 0}.detail-grid div{padding:14px;border-radius:12px;background:var(--c-surface-sunken)}.detail-grid span,.candidate small{display:block;color:var(--c-text-muted);font-size:.8rem}.action-row,.candidate-list{display:flex;flex-wrap:wrap;gap:10px}.visit-check{display:flex;gap:10px;align-items:center;margin:8px 0 20px}.candidate-list{flex-direction:column;margin-top:18px}.candidate{display:flex;justify-content:space-between;align-items:center;gap:16px;padding:14px;border:1px solid var(--c-border);border-radius:14px}@media(max-width:980px){.worker-metrics{grid-template-columns:repeat(2,1fr)}.worker-layout{grid-template-columns:1fr}.request-list{max-height:none}}@media(max-width:620px){.worker-hero{align-items:flex-start;flex-direction:column}.worker-metrics,.detail-grid{grid-template-columns:1fr}}
  `],
})
export class TrabajadorDashboardComponent {
  private readonly fb = inject(FormBuilder);
  private readonly worker = inject(WorkerService);
  private readonly financial = inject(FinancialService);
  private readonly asignaciones = inject(AsignacionService);
  private readonly toast = inject(ToastService);

  readonly solicitudes = signal<ServiceRequest[]>([]);
  readonly seleccionada = signal<ServiceRequest | null>(null);
  readonly candidatos = signal<CandidatoDto[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly buscando = signal(false);
  readonly assigning = signal(false);
  readonly reportes = signal<TecnicoReporteResponse[]>([]);
  readonly cotizadores = signal<CandidatoDto[]>([]);
  readonly evaluaciones = signal<CotizacionEvaluacionResponse[]>([]);
  readonly buscandoCotizador = signal(false);

  readonly cotizacionForm = this.fb.nonNullable.group({
    modalidadPrecio: ['FIJO' as ModalidadPrecio, Validators.required],
    descripcion: ['', [Validators.required, Validators.maxLength(1000)]],
    cantidad: [1, [Validators.min(0.001)]],
    unidad: ['UNIDAD'],
    precioUnitario: [0, [Validators.min(0)]],
    manoObra: [0, [Validators.min(0)]],
    materiales: [0, [Validators.min(0)]],
    descuento: [0, [Validators.min(0)]],
    requiereVisita: [false],
    tarifaVisita: [0, [Validators.min(0)]],
    vigenteHasta: [localDateTimeTomorrow(), Validators.required],
  });

  constructor() {
    this.cargar();
  }

  requiereCantidad(): boolean {
    return ['UNIDAD', 'METRO'].includes(this.cotizacionForm.controls.modalidadPrecio.value);
  }

  cargar(): void {
    this.loading.set(true);
    this.worker.listarSolicitudes().subscribe({
      next: (items) => {
        this.solicitudes.set(items);
        const currentId = this.seleccionada()?.id;
        const seleccionada = items.find((item) => item.id === currentId) ?? items[0] ?? null;
        this.seleccionada.set(seleccionada);
        if (seleccionada) {
          this.cargarEvaluaciones(seleccionada.id);
        } else {
          this.evaluaciones.set([]);
        }
        this.loading.set(false);
      },
      error: () => { this.loading.set(false); this.toast.error('No se pudieron cargar las solicitudes.'); },
    });
    this.worker.listarReportesTecnicos().subscribe({
      next: (items) => this.reportes.set(items),
      error: () => this.reportes.set([]),
    });
  }

  seleccionar(item: ServiceRequest): void {
    this.seleccionada.set(item);
    this.candidatos.set([]);
    this.cotizadores.set([]);
    this.cargarEvaluaciones(item.id);
  }
  contar(estado: string): number { return this.solicitudes().filter((item) => item.estado === estado).length; }
  etiqueta(value: string): string { return value.replace(/_/g, ' '); }
  tono(estado: string): string { return estado === 'FINALIZADA' ? 'badge-success' : estado === 'CANCELADA' ? 'badge-danger' : estado === 'COTIZACION_ACEPTADA' || estado === 'ASIGNADA' ? 'badge-info' : 'badge-warning'; }

    cambiarEstado(estado: string): void {
    const solicitud = this.seleccionada();
    if (!solicitud) return;
    this.worker.actualizarEstado(solicitud.id, estado, 'Actualizado desde el panel del trabajador').subscribe({
      next: () => { this.toast.success(`Solicitud actualizada a ${this.etiqueta(estado)}.`); this.cargar(); },
      error: () => this.toast.error('No se pudo actualizar el estado.'),
    });
    }

    abrirEvidencia(archivoUrl: string): void {
      const viewer = window.open('', '_blank');
      this.worker.descargarEvidencia(archivoUrl).subscribe({
        next: (blob) => { const url = URL.createObjectURL(blob); if (viewer) viewer.location.href = url; setTimeout(() => URL.revokeObjectURL(url), 60000); },
        error: () => { viewer?.close(); this.toast.error('No se pudo abrir la evidencia.'); },
      });
    }

  crearCotizacion(): void {
    const solicitud = this.seleccionada();
    if (!solicitud?.clienteAuthUserId || this.cotizacionForm.invalid) { this.cotizacionForm.markAllAsTouched(); return; }
    const value = this.cotizacionForm.getRawValue();
    this.saving.set(true);
    this.financial.crearCotizacion({
      solicitudId: solicitud.id,
      clienteId: solicitud.clienteId,
      clienteAuthUserId: solicitud.clienteAuthUserId,
      tecnicoId: solicitud.tecnicoAsignadoId,
      modalidadPrecio: value.modalidadPrecio,
      descripcion: value.descripcion,
      cantidad: ['UNIDAD', 'METRO'].includes(value.modalidadPrecio) ? value.cantidad : null,
      unidad: ['UNIDAD', 'METRO'].includes(value.modalidadPrecio) ? value.unidad : null,
      precioUnitario: value.modalidadPrecio === 'COTIZACION' ? null : value.precioUnitario,
      manoObra: value.manoObra,
      materiales: value.materiales,
      tarifaVisita: value.requiereVisita ? value.tarifaVisita : 0,
      descuento: value.descuento,
      requiereVisita: value.requiereVisita,
      moneda: 'PEN',
      vigenteHasta: new Date(value.vigenteHasta).toISOString(),
    }).subscribe({
      next: () => { this.saving.set(false); this.toast.success('Cotización enviada y versionada.'); this.cargar(); },
      error: () => { this.saving.set(false); this.toast.error('No se pudo registrar la cotización.'); },
    });
  }

  buscarCandidatos(): void {
    const solicitud = this.seleccionada();
    if (!solicitud) return;
    this.buscando.set(true);
    this.asignaciones.obtenerCandidatos(solicitud.id).subscribe({
      next: (items) => { this.candidatos.set(items); this.buscando.set(false); if (!items.length) this.toast.info('No hay técnicos compatibles disponibles.'); },
      error: () => { this.buscando.set(false); this.toast.error('No se pudieron obtener candidatos.'); },
    });
  }

  asignar(tecnicoId: number): void {
    const solicitud = this.seleccionada();
    if (!solicitud) return;
    this.assigning.set(true);
    this.asignaciones.asignarManualmente(solicitud.id, tecnicoId).subscribe({
      next: () => { this.assigning.set(false); this.candidatos.set([]); this.toast.success('Oferta enviada al técnico.'); },
      error: () => { this.assigning.set(false); this.toast.error('No se pudo enviar la oferta.'); },
    });
  }

  buscarCotizadores(): void {
    const solicitud = this.seleccionada();
    if (!solicitud) return;
    this.buscandoCotizador.set(true);
    this.asignaciones.obtenerCotizadores(solicitud.id).subscribe({
      next: (items) => {
        this.cotizadores.set(items);
        this.buscandoCotizador.set(false);
        if (!items.length) this.toast.info('No hay técnicos evaluadores compatibles.');
      },
      error: () => {
        this.buscandoCotizador.set(false);
        this.toast.error('No se pudieron buscar técnicos evaluadores.');
      },
    });
  }

  enviarEvaluacion(tecnicoId: number, tipo: 'VIRTUAL' | 'PRESENCIAL'): void {
    const solicitud = this.seleccionada();
    if (!solicitud) return;
    this.asignaciones.enviarEvaluacion(solicitud.id, tecnicoId, tipo).subscribe({
      next: () => {
        this.cotizadores.set([]);
        this.cargarEvaluaciones(solicitud.id);
        this.toast.success('Oferta de evaluación enviada al técnico.');
      },
      error: () => this.toast.error('No se pudo enviar la oferta de evaluación.'),
    });
  }

  private cargarEvaluaciones(solicitudId: number): void {
    this.asignaciones.listarEvaluacionesSolicitud(solicitudId).subscribe({
      next: (items) => this.evaluaciones.set(items),
      error: () => this.evaluaciones.set([]),
    });
  }
}

function localDateTimeTomorrow(): string {
  const date = new Date(Date.now() + 24 * 60 * 60 * 1000);
  const offset = date.getTimezoneOffset() * 60_000;
  return new Date(date.getTime() - offset).toISOString().slice(0, 16);
}
