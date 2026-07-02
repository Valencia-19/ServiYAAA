export interface CustomerAddress {
  id?: number | null;
  clienteId?: number | null;
  alias?: string | null;
  direccionLinea: string;
  referencia?: string | null;
  distrito?: string | null;
  provincia?: string | null;
  departamento?: string | null;
  lat?: number | null;
  lng?: number | null;
  esPrincipal: boolean;
  activo: boolean;
}

export interface CustomerPreference {
  id?: number | null;
  clienteId?: number | null;
  idioma: string;
  aceptaTerminos: boolean;
  notificacionesPush: boolean;
}

export interface CustomerProfile {
  id: number;
  authUserId?: number | null;
  nombre: string;
  nombres?: string | null;
  apellidos?: string | null;
  dni?: string | null;
  email: string;
  emailContacto?: string | null;
  telefono?: string | null;
  direccion?: string | null;
  fotoPerfilUrl?: string | null;
  estadoPerfil?: string | null;
  direcciones: CustomerAddress[];
  preferencia?: CustomerPreference | null;
  createdAt?: string | null;
  updatedAt?: string | null;
  source?: 'api' | 'mock';
}

export interface CustomerProfilePayload {
  nombre: string;
  nombres?: string | null;
  apellidos?: string | null;
  dni?: string | null;
  email: string;
  emailContacto?: string | null;
  telefono?: string | null;
  direccion?: string | null;
  fotoPerfilUrl?: string | null;
  estadoPerfil?: string | null;
  direcciones: CustomerAddress[];
  preferencia?: CustomerPreference | null;
}
export interface TecnicoFavorito {
  id: number;
  tecnicoId: number;
  createdAt: string;
}
