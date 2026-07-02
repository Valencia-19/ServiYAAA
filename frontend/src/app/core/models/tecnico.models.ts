/**
 * Modelos espejo de los DTOs reales de MS3 Technician.
 */

export type EstadoPostulacion = 'PENDIENTE' | 'APROBADA' | 'RECHAZADA' | 'OBSERVADA';

export interface PostularTecnicoRequest {
  nombrePublico: string;
  telefonoTrabajo?: string;
  nombreComercial?: string;
  experienciaAnios?: number;
  descripcionExperiencia?: string;
}

export interface SubirDocumentoRequest {
  tipoDocumento: string;
  archivoUrl: string;
  observacion?: string;
}

export interface RevisarPostulacionRequest {
  observacion?: string;
}

export interface PostulacionDocumentoResponse {
  id: number;
  postulacionId: number;
  tipoDocumento: string;
  archivoUrl: string;
  estado: string;
  observacion: string | null;
  createdAt: string;
}

export interface PostulacionResponse {
  id: number;
  authUserId: number;
  clienteId: number | null;
  nombrePublico: string;
  telefonoTrabajo: string | null;
  nombreComercial: string | null;
  experienciaAnios: number | null;
  descripcionExperiencia: string | null;
  estado: EstadoPostulacion;
  observacionAdmin: string | null;
  revisadoPorAuthUserId: number | null;
  fechaPostulacion: string;
  fechaRevision: string | null;
  documentos: PostulacionDocumentoResponse[];
}

export interface TecnicoResponse {
  id: number;
  authUserId: number | null;
  clienteId: number | null;
  postulacionId: number | null;
  nombre: string;
  email: string;
  telefono: string | null;
  descripcion: string | null;
  lat: number | null;
  lng: number | null;
  ranking: number;
  activo: boolean;
  estado: string;
  createdAt: string;
  updatedAt: string | null;
}

export interface TecnicoAdminResumenResponse {
  totalTecnicos: number;
  tecnicosActivos: number;
  tecnicosInactivos: number;
  postulacionesPendientes: number;
  postulacionesAprobadas: number;
  postulacionesRechazadas: number;
}

export interface ActualizarTecnicoRequest {
  nombre: string;
  telefono?: string;
  descripcion?: string;
  activo?: boolean;
}

export interface ActualizarUbicacionRequest {
  lat: number;
  lng: number;
}

export interface CrearEspecialidadRequest {
  categoriaCodigo: string;
  servicioCodigo?: string;
  experienciaAnios?: number;
  modalidadPrecio?: 'FIJO' | 'HORA' | 'UNIDAD' | 'METRO' | 'COTIZACION';
  precioDesde?: number | null;
  tarifaVisita?: number | null;
}

export interface EspecialidadResponse {
  id: number;
  tecnicoId: number;
  categoriaCodigo: string;
  servicioCodigo: string | null;
  experienciaAnios: number | null;
  modalidadPrecio: string;
  precioDesde: number | null;
  tarifaVisita: number | null;
  activo: boolean;
  createdAt: string;
}

export interface CrearDisponibilidadRequest {
  /** 1 = Lunes ... 7 = Domingo */
  diaSemana: number;
  /** Formato "HH:mm" o "HH:mm:ss" */
  horaInicio: string;
  horaFin: string;
}

export interface DisponibilidadResponse {
  id: number;
  tecnicoId: number;
  diaSemana: number;
  horaInicio: string;
  horaFin: string;
  activo: boolean;
  createdAt: string;
}

export const DIAS_SEMANA: { value: number; label: string }[] = [
  { value: 1, label: 'Lunes' },
  { value: 2, label: 'Martes' },
  { value: 3, label: 'Miércoles' },
  { value: 4, label: 'Jueves' },
  { value: 5, label: 'Viernes' },
  { value: 6, label: 'Sábado' },
  { value: 7, label: 'Domingo' },
];
