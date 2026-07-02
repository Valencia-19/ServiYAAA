export type TecnicoStatus = 'DISPONIBLE' | 'NO_DISPONIBLE' | 'PENDIENTE';
export type UrgenciaOferta = 'BAJA' | 'MEDIA' | 'ALTA';
export type EstadoTrabajoTecnico = 'PENDIENTE' | 'EN_CURSO' | 'FINALIZADO' | 'CANCELADO';

export interface TecnicoDashboardMetric {
  label: string;
  value: string;
  detail: string;
  tone: 'primary' | 'accent' | 'success' | 'warning';
}

export interface TecnicoOferta {
  id: number;
  cliente: string;
  servicio: string;
  categoria: string;
  distrito: string;
  fecha: string;
  urgencia: UrgenciaOferta;
  pagoEstimado?: number;
  descripcion: string;
}

export interface TecnicoTrabajo {
  id: number;
  cliente: string;
  servicio: string;
  direccion: string;
  fecha: string;
  estado: EstadoTrabajoTecnico;
}

export interface TecnicoProfileProgress {
  percent: number;
  missing: string[];
}
