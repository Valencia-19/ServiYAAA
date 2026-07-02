import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Observable } from 'rxjs';
import { CandidatoDto, CandidatoPageResponse, TrabajoPublicoTecnico } from '../../../core/models/asignacion.models';
import { ServiceRequest } from '../../../core/models/service-request.models';
import { AsignacionService } from '../../../core/services/asignacion.service';
import { CustomerProfileService } from '../../../core/services/customer-profile.service';
import { CustomerRequestService } from '../../../core/services/customer-request.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';

@Component({
  selector: 'app-tecnico-search',
  standalone: true,
  imports: [ReactiveFormsModule, DecimalPipe],
  templateUrl: './tecnico-search.component.html',
})
export class TecnicoSearchComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly assignment = inject(AsignacionService);
  private readonly profile = inject(CustomerProfileService);
  private readonly requests = inject(CustomerRequestService);
  private readonly toast = inject(ToastService);

  readonly solicitudId = Number(this.route.snapshot.paramMap.get('id'));
  readonly solicitud = signal<ServiceRequest | null>(null);
  readonly page = signal<CandidatoPageResponse | null>(null);
  readonly loading = signal(true);
  readonly selectingId = signal<number | null>(null);
  readonly errorMessage = signal<string | null>(null);
  readonly favoriteIds = signal<Set<number>>(new Set());
  readonly compared = signal<CandidatoDto[]>([]);
  readonly histories = signal<Record<number, TrabajoPublicoTecnico[]>>({});
  readonly loadingHistoryId = signal<number | null>(null);

  readonly candidates = computed(() => {
    const favorites = this.favoriteIds();
    return [...(this.page()?.content ?? [])].sort((a, b) => {
      const favoriteOrder = Number(favorites.has(b.tecnicoId)) - Number(favorites.has(a.tecnicoId));
      return favoriteOrder || (a.distanciaKm ?? Number.MAX_VALUE) - (b.distanciaKm ?? Number.MAX_VALUE);
    });
  });

  readonly filters = this.fb.nonNullable.group({
    texto: [''],
    distanciaMaxKm: [15, [Validators.min(1), Validators.max(100)]],
    rankingMinimo: [0, [Validators.min(0), Validators.max(5)]],
  });

  ngOnInit(): void {
    this.requests.getRequest(this.solicitudId).subscribe({
      next: (request) => {
        this.solicitud.set(request);
        if (request.requiereCotizacion) {
          this.errorMessage.set('Esta solicitud requiere cotización y debe ser atendida por un trabajador.');
          this.loading.set(false);
          return;
        }
        this.load(0);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No se pudo cargar la solicitud.'));
      },
    });
    this.profile.listarTecnicosFavoritos().subscribe({
      next: (items) => this.favoriteIds.set(new Set(items.map((item) => item.tecnicoId))),
      error: () => this.favoriteIds.set(new Set()),
    });
  }

  search(): void {
    if (this.filters.invalid) {
      this.filters.markAllAsTouched();
      return;
    }
    this.load(0);
  }

  load(page: number): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    const filters = this.filters.getRawValue();
    this.assignment.buscarParaCliente(this.solicitudId, {
      page,
      size: 5,
      texto: filters.texto,
      distanciaMaxKm: filters.distanciaMaxKm,
      rankingMinimo: filters.rankingMinimo || null,
    }).subscribe({
      next: (response) => {
        this.page.set(response);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No se pudieron buscar técnicos.'));
      },
    });
  }

  select(candidate: CandidatoDto): void {
    if (!confirm(`¿Enviar la solicitud a ${candidate.nombre || 'este técnico'}?`)) return;
    this.selectingId.set(candidate.tecnicoId);
    this.assignment.seleccionarParaCliente(this.solicitudId, candidate.tecnicoId).subscribe({
      next: () => {
        this.selectingId.set(null);
        this.toast.success('Solicitud enviada. El técnico debe aceptar la oferta.');
        this.router.navigate(['/app/cliente/solicitudes', this.solicitudId]);
      },
      error: (err) => {
        this.selectingId.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo enviar la solicitud al técnico.'));
      },
    });
  }

  toggleFavorite(candidate: CandidatoDto): void {
    const isFavorite = this.favoriteIds().has(candidate.tecnicoId);
    const operation: Observable<unknown> = isFavorite
      ? this.profile.quitarTecnicoFavorito(candidate.tecnicoId)
      : this.profile.agregarTecnicoFavorito(candidate.tecnicoId);
    operation.subscribe({
      next: () => {
        this.favoriteIds.update((current) => {
          const next = new Set(current);
          isFavorite ? next.delete(candidate.tecnicoId) : next.add(candidate.tecnicoId);
          return next;
        });
        this.toast.success(isFavorite ? 'Técnico retirado de favoritos.' : 'Técnico guardado como favorito.');
      },
      error: (err) => this.toast.error(extractErrorMessage(err, 'No se pudo actualizar favoritos.')),
    });
  }

  canFavorite(tecnicoId: number): boolean {
    return this.candidates().some((item) => item.tecnicoId === tecnicoId);
  }

  toggleCompare(candidate: CandidatoDto): void {
    const exists = this.compared().some((item) => item.tecnicoId === candidate.tecnicoId);
    if (exists) {
      this.compared.update((items) => items.filter((item) => item.tecnicoId !== candidate.tecnicoId));
      return;
    }
    if (this.compared().length >= 3) {
      this.toast.info('Puedes comparar hasta tres técnicos.');
      return;
    }
    this.compared.update((items) => [...items, candidate]);
  }

  isCompared(tecnicoId: number): boolean {
    return this.compared().some((item) => item.tecnicoId === tecnicoId);
  }

  loadHistory(candidate: CandidatoDto): void {
    if (this.histories()[candidate.tecnicoId]) {
      this.histories.update((items) => {
        const next = { ...items };
        delete next[candidate.tecnicoId];
        return next;
      });
      return;
    }
    this.loadingHistoryId.set(candidate.tecnicoId);
    this.assignment.historialPublico(candidate.tecnicoId).subscribe({
      next: (history) => {
        this.loadingHistoryId.set(null);
        this.histories.update((items) => ({ ...items, [candidate.tecnicoId]: history }));
      },
      error: (err) => {
        this.loadingHistoryId.set(null);
        this.toast.error(extractErrorMessage(err, 'No se pudo cargar el historial.'));
      },
    });
  }
}
