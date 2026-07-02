import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  ActualizarTecnicoRequest,
  ActualizarUbicacionRequest,
  CrearDisponibilidadRequest,
  CrearEspecialidadRequest,
  DisponibilidadResponse,
  EspecialidadResponse,
  TecnicoAdminResumenResponse,
  TecnicoResponse,
} from '../models/tecnico.models';

@Injectable({ providedIn: 'root' })
export class TecnicoService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/tecnicos`;

  /** Resuelve el perfil tecnico del usuario autenticado (backend lo deriva del JWT). */
  obtenerMiPerfil(): Observable<TecnicoResponse> {
    return this.http.get<TecnicoResponse>(`${this.baseUrl}/me`);
  }

  listarTecnicos(params: { estado?: string; activo?: boolean } = {}): Observable<TecnicoResponse[]> {
    const query = new URLSearchParams();
    if (params.estado) query.set('estado', params.estado);
    if (params.activo !== undefined) query.set('activo', String(params.activo));
    const qs = query.toString();
    return this.http.get<TecnicoResponse[]>(qs ? `${this.baseUrl}?${qs}` : this.baseUrl);
  }

  resumenAdmin(): Observable<TecnicoAdminResumenResponse> {
    return this.http.get<TecnicoAdminResumenResponse>(`${this.baseUrl}/resumen-admin`);
  }

  obtenerPorId(tecnicoId: number): Observable<TecnicoResponse> {
    return this.http.get<TecnicoResponse>(`${this.baseUrl}/${tecnicoId}`);
  }

  actualizarPerfil(tecnicoId: number, payload: ActualizarTecnicoRequest): Observable<TecnicoResponse> {
    return this.http.put<TecnicoResponse>(`${this.baseUrl}/${tecnicoId}`, payload);
  }

  deshabilitarTecnico(tecnicoId: number): Observable<TecnicoResponse> {
    return this.http.put<TecnicoResponse>(`${this.baseUrl}/${tecnicoId}/deshabilitar`, {});
  }

  habilitarTecnico(tecnicoId: number): Observable<TecnicoResponse> {
    return this.http.put<TecnicoResponse>(`${this.baseUrl}/${tecnicoId}/habilitar`, {});
  }
  actualizarUbicacion(tecnicoId: number, payload: ActualizarUbicacionRequest): Observable<TecnicoResponse> {
    return this.http.put<TecnicoResponse>(`${this.baseUrl}/${tecnicoId}/ubicacion`, payload);
  }

  listarEspecialidades(tecnicoId: number): Observable<EspecialidadResponse[]> {
    return this.http.get<EspecialidadResponse[]>(`${this.baseUrl}/${tecnicoId}/especialidades`);
  }

  agregarEspecialidad(tecnicoId: number, payload: CrearEspecialidadRequest): Observable<EspecialidadResponse> {
    return this.http.post<EspecialidadResponse>(`${this.baseUrl}/${tecnicoId}/especialidades`, payload);
  }

  eliminarEspecialidad(tecnicoId: number, especialidadId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${tecnicoId}/especialidades/${especialidadId}`);
  }

  listarDisponibilidad(tecnicoId: number): Observable<DisponibilidadResponse[]> {
    return this.http.get<DisponibilidadResponse[]>(`${this.baseUrl}/${tecnicoId}/disponibilidad`);
  }

  agregarDisponibilidad(tecnicoId: number, payload: CrearDisponibilidadRequest): Observable<DisponibilidadResponse> {
    return this.http.post<DisponibilidadResponse>(`${this.baseUrl}/${tecnicoId}/disponibilidad`, payload);
  }

  eliminarDisponibilidad(tecnicoId: number, disponibilidadId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${tecnicoId}/disponibilidad/${disponibilidadId}`);
  }
}
