export interface CandidatoDto {
  tecnicoId: number;
  distanciaKm: number;
  scoreTotal: number;
  estado: string;
  nombre?: string;
  descripcion?: string | null;
  ranking?: number | null;
  especialidades: string[];
  contratadoPorMi?: boolean;
  precioDesde?: number | null;
  tarifaVisita?: number | null;
}

export interface CandidatoPageResponse {
  content: CandidatoDto[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TrabajoPublicoTecnico {
  solicitudId: number;
  servicioNombre: string;
  categoriaNombre: string;
  estado: 'FINALIZADA';
  fechaAsignacion: string;
  fechaProgramada?: string | null;
}

export interface TecnicoReporteResponse {
  id: number;
  solicitudId: number;
  tecnicoId: number;
  clienteAuthUserId: number;
  motivo: string;
  estado: string;
  createdAt: string;
}

export interface CotizacionEvaluacionResponse {
  id: number;
  solicitudId: number;
  tecnicoId: number;
  tipo: 'VIRTUAL' | 'PRESENCIAL';
  estado: 'ENVIADA' | 'ACEPTADA' | 'RECHAZADA';
  enviadaAt: string;
  respondidaAt?: string | null;
}

export interface AsignacionResponse {
  id: number;
  solicitudId: number;
  tecnicoId: number;
  estado: string;
  rankingTecnico: number | null;
  distanciaKm: number | null;
  fechaAsignacion: string | null;
}

export interface AsignacionOfertaResponse {
  id: number;
  solicitudId: number;
  tecnicoId: number;
  estado: string;
  enviadaAt: string | null;
  respondidaAt: string | null;
}

export interface OfertaArchivo {
  id: number;
  nombre: string;
  tipo: string;
  archivoUrl: string;
  tamanoBytes?: number | null;
  descripcion?: string | null;
}

export interface OfertaDetalleResponse {
  ofertaId: number;
  solicitudId: number;
  tecnicoId: number;
  estadoOferta: string;
  categoriaNombre?: string | null;
  servicioNombre?: string | null;
  descripcionProblema?: string | null;
  prioridad?: string | null;
  presupuestoCliente?: number | null;
  fechaProgramada?: string | null;
  distanciaKm?: number | null;
  direccionTexto?: string | null;
  referencia?: string | null;
  lat?: number | null;
  lng?: number | null;
  ubicacionExactaDisponible: boolean;
  archivos: OfertaArchivo[];
  enviadaAt?: string | null;
  vistaAt?: string | null;
  expiraAt?: string | null;
  cotizacionId?: number | null;
  cotizacionVersion?: number | null;
  modalidadPrecio?: string | null;
  alcanceCotizacion?: string | null;
  totalCotizacion?: number | null;
  monedaCotizacion?: string | null;
}
