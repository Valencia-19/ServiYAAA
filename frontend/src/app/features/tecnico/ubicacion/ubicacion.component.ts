import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TecnicoService } from '../../../core/services/tecnico.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/util/http-error.util';
import { TecnicoResponse } from '../../../core/models/tecnico.models';

interface MapTile {
  key: string;
  url: string;
  col: string;
  row: string;
}

@Component({
  selector: 'app-ubicacion',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './ubicacion.component.html',
  styleUrl: './ubicacion.component.scss',
})
export class UbicacionComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly tecnicoService = inject(TecnicoService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly locating = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly tecnico = signal<TecnicoResponse | null>(null);
  readonly latPreview = signal(-12.0464);
  readonly lngPreview = signal(-77.0428);
  readonly radioPreview = signal(8);
  readonly direccionPreview = signal('Av. Principal 123');
  readonly zoom = signal(14);
  readonly mapLayer = signal<'mapnik' | 'hot'>('mapnik');

  readonly ubicacionActiva = computed(() => this.tecnico()?.lat != null && this.tecnico()?.lng != null);
  readonly estadoUbicacion = computed(() => (this.ubicacionActiva() ? 'Activa' : 'Pendiente'));
  readonly ciudadReferencia = computed(() => this.direccionPreview().trim() || 'Direccion pendiente');
  readonly radioSize = computed(() => Math.min(72, Math.max(34, this.radioPreview() * 3)));
  readonly mapLayerLabel = computed(() => (this.mapLayer() === 'mapnik' ? 'Estandar' : 'Humanitaria'));
  readonly mapTiles = computed<MapTile[]>(() => {
    const zoom = this.zoom();
    const centerX = this.lonToTileX(this.lngPreview(), zoom);
    const centerY = this.latToTileY(this.latPreview(), zoom);
    const maxTile = Math.pow(2, zoom) - 1;
    const baseUrl =
      this.mapLayer() === 'mapnik'
        ? 'https://tile.openstreetmap.org'
        : 'https://a.tile.openstreetmap.fr/hot';
    const tiles: MapTile[] = [];

    for (let yOffset = -1; yOffset <= 1; yOffset += 1) {
      for (let xOffset = -1; xOffset <= 1; xOffset += 1) {
        const x = this.normalizeTileX(centerX + xOffset, zoom);
        const y = Math.min(maxTile, Math.max(0, centerY + yOffset));
        tiles.push({
          key: `${this.mapLayer()}-${zoom}-${x}-${y}`,
          url: `${baseUrl}/${zoom}/${x}/${y}.png`,
          col: `${xOffset + 2}`,
          row: `${yOffset + 2}`,
        });
      }
    }

    return tiles;
  });

  readonly form = this.fb.nonNullable.group({
    direccion: ['Av. Principal 123', [Validators.maxLength(180)]],
    lat: [0, [Validators.required, Validators.min(-90), Validators.max(90)]],
    lng: [0, [Validators.required, Validators.min(-180), Validators.max(180)]],
    radioKm: [8, [Validators.min(1), Validators.max(50)]],
  });

  ngOnInit(): void {
    this.tecnicoService.obtenerMiPerfil().subscribe({
      next: (t) => {
        this.loading.set(false);
        this.tecnico.set(t);
        this.form.patchValue({ lat: t.lat ?? -12.0464, lng: t.lng ?? -77.0428 });
        this.syncPreview();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'No existe un perfil tecnico para el usuario autenticado'));
      },
    });

    this.form.valueChanges.subscribe(() => this.syncPreview());
  }

  usarMiUbicacion(): void {
    if (!('geolocation' in navigator)) {
      this.toast.error('Tu navegador no soporta geolocalizacion.');
      return;
    }
    this.locating.set(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        this.locating.set(false);
        this.form.patchValue({
          lat: Number(pos.coords.latitude.toFixed(6)),
          lng: Number(pos.coords.longitude.toFixed(6)),
        });
        this.buscarDireccion(pos.coords.latitude, pos.coords.longitude);
        this.toast.success('Coordenadas detectadas. Guarda para publicarlas.');
      },
      () => {
        this.locating.set(false);
        this.toast.error('No se pudo obtener tu ubicacion. Ingresala manualmente.');
      }
    );
  }

  acercarMapa(): void {
    this.zoom.set(Math.min(18, this.zoom() + 1));
  }

  alejarMapa(): void {
    this.zoom.set(Math.max(11, this.zoom() - 1));
  }

  cambiarCapa(): void {
    this.mapLayer.update((layer) => (layer === 'mapnik' ? 'hot' : 'mapnik'));
  }

  cambiarRadioDesdeMapa(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.form.patchValue({ radioKm: value });
  }

  usarReferenciaLima(): void {
    this.form.patchValue({
      direccion: 'Lima Centro, Lima',
      lat: -12.0464,
      lng: -77.0428,
      radioKm: 8,
    });
  }

  guardar(): void {
    if (this.form.invalid || !this.tecnico()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    const { lat, lng } = this.form.getRawValue();
    this.tecnicoService.actualizarUbicacion(this.tecnico()!.id, { lat, lng }).subscribe({
      next: (t) => {
        this.saving.set(false);
        this.tecnico.set(t);
        this.syncPreview();
        this.toast.success('Ubicacion actualizada.');
      },
      error: (err) => {
        this.saving.set(false);
        this.toast.error(extractErrorMessage(err, 'No se pudo guardar la ubicacion.'));
      },
    });
  }

  private syncPreview(): void {
    const { direccion, lat, lng, radioKm } = this.form.getRawValue();
    this.direccionPreview.set(direccion || 'Direccion pendiente');
    this.latPreview.set(Number(lat) || -12.0464);
    this.lngPreview.set(Number(lng) || -77.0428);
    this.radioPreview.set(Number(radioKm) || 8);
  }

  private buscarDireccion(lat: number, lng: number): void {
    const url = `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${encodeURIComponent(
      lat
    )}&lon=${encodeURIComponent(lng)}&accept-language=es`;

    fetch(url)
      .then((response) => (response.ok ? response.json() : null))
      .then((data) => {
        const direccion = data?.display_name as string | undefined;
        if (direccion) {
          this.form.patchValue({ direccion: direccion.slice(0, 180) });
        } else {
          this.form.patchValue({ direccion: 'Ubicacion GPS detectada' });
        }
      })
      .catch(() => {
        this.form.patchValue({ direccion: 'Ubicacion GPS detectada' });
      });
  }

  private lonToTileX(lon: number, zoom: number): number {
    return Math.floor(((lon + 180) / 360) * Math.pow(2, zoom));
  }

  private latToTileY(lat: number, zoom: number): number {
    const rad = (lat * Math.PI) / 180;
    return Math.floor(((1 - Math.log(Math.tan(rad) + 1 / Math.cos(rad)) / Math.PI) / 2) * Math.pow(2, zoom));
  }

  private normalizeTileX(x: number, zoom: number): number {
    const max = Math.pow(2, zoom);
    return ((x % max) + max) % max;
  }
}
