export interface Notificacion {
  id: number;
  authUserId: number;
  destinatario: string;
  canal: string;
  tipo?: string | null;
  titulo: string;
  mensaje: string;
  estado: string;
  prioridad?: 'ALTA' | 'NORMAL';
  accionUrl?: string | null;
  createdAt: string;
  sentAt?: string | null;
  readAt?: string | null;
}
