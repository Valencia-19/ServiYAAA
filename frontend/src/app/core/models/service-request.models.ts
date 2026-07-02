export interface ServiceOption {
  id: number;
  categoriaId: number;
  codigo: string;
  nombre: string;
  descripcion: string;
  precioBaseReferencial?: number | null;
  requiereFoto: boolean;
  activo: boolean;
}

export interface ServiceCategory {
  id: number;
  codigo: string;
  nombre: string;
  descripcion: string;
  activo: boolean;
  servicios: ServiceOption[];
}

export interface ServiceRequestAttachment {
  id?: number;
  solicitudId?: number;
  nombre: string;
  tipo: string;
  archivoUrl: string;
  tamanoBytes: number;
  descripcion?: string | null;
  uploadedByAuthUserId?: number | null;
  createdAt?: string;
}

export interface ServiceRequestStatusHistory {
  id: number;
  solicitudId: number;
  estadoAnterior?: string | null;
  estadoNuevo: string;
  actorTipo: string;
  actorId?: number | null;
  motivo?: string | null;
  createdAt: string;
}

export interface ServiceRequestCancellation {
  id: number;
  solicitudId: number;
  motivo: string;
  canceladoPorTipo: string;
  canceladoPorId: number;
  penalidad?: number | null;
  createdAt: string;
}

export interface ServiceRequest {
  id: number;
  codigo: string;
  clienteId: number;
  clienteAuthUserId?: number | null;
  categoriaId: number;
  categoriaNombre: string;
  servicioId: number;
  servicioNombre: string;
  descripcion: string;
  direccionTexto: string;
  referencia?: string | null;
  lat: number;
  lng: number;
  estado: string;
  prioridad: string;
  tecnicoAsignadoId?: number | null;
  asignacionId?: number | null;
  precioEstimado?: number | null;
  requiereCotizacion: boolean;
  presupuestoCliente?: number | null;
  fechaProgramada?: string | null;
  fechaFinalizacion?: string | null;
  motivoCancelacion?: string | null;
  createdAt?: string | null;
  updatedAt?: string | null;
  archivos: ServiceRequestAttachment[];
  historial: ServiceRequestStatusHistory[];
  cancelacion?: ServiceRequestCancellation | null;
  source?: 'api' | 'mock';
}

export interface CreateServiceRequestPayload {
  clienteId?: number;
  categoriaId: number;
  servicioId: number;
  descripcion: string;
  direccionTexto: string;
  referencia?: string | null;
  lat: number;
  lng: number;
  prioridad: string;
  fechaProgramada?: string | null;
  requiereCotizacion: boolean;
  presupuestoCliente?: number | null;
  archivos: ServiceRequestAttachment[];
}

export interface SaveServiceCategoryPayload {
  codigo: string;
  nombre: string;
  descripcion?: string | null;
  activo?: boolean;
}

export interface SaveServiceOptionPayload {
  codigo: string;
  nombre: string;
  descripcion?: string | null;
  precioBaseReferencial?: number | null;
  requiereFoto?: boolean;
  activo?: boolean;
}
