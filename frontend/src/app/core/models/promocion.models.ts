export interface Promocion {
  id: number; tecnicoId: number; tecnicoNombre: string; titulo: string; descripcion: string;
  precioPromocional: number; condiciones?: string; validoDesde: string; validoHasta: string;
  estado: 'PENDIENTE' | 'APROBADA' | 'RECHAZADA' | 'VENCIDA'; observacionAdmin?: string; createdAt: string;
}
export interface CrearPromocion {
  titulo: string; descripcion: string; precioPromocional: number; condiciones?: string; validoDesde: string; validoHasta: string;
}
