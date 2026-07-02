import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AsignacionOfertaResponse, AsignacionResponse, CandidatoDto, CandidatoPageResponse, CotizacionEvaluacionResponse, OfertaDetalleResponse, TecnicoReporteResponse, TrabajoPublicoTecnico } from '../models/asignacion.models';

@Injectable({
  providedIn: 'root'
})
export class AsignacionService {
  private readonly http = inject(HttpClient);
  // URL to gateway or direct MS5 port. Gateway DEV is usually http://localhost:7091 or the app config env.
  private readonly baseUrl = `${environment.apiBaseUrl || 'http://localhost:7091/api/v1'}/asignaciones`;

  descargarEvidencia(archivoUrl: string): Observable<Blob> {
    const url = archivoUrl.startsWith('http') ? archivoUrl
      : `${environment.apiBaseUrl.replace(/\/api\/v1\/?$/, '')}${archivoUrl}`;
    return this.http.get(url, { responseType: 'blob' });
  }

  obtenerCandidatos(solicitudId: number): Observable<CandidatoDto[]> {
    return this.http.get<CandidatoDto[]>(`${this.baseUrl}/candidatos/${solicitudId}`);
  }

  asignarManualmente(solicitudId: number, tecnicoId: number): Observable<AsignacionOfertaResponse> {
    return this.http.post<AsignacionOfertaResponse>(`${this.baseUrl}/manual/${solicitudId}/tecnico/${tecnicoId}`, {});
  }

  buscarParaCliente(solicitudId: number, params: {
    page: number; size: number; distanciaMaxKm?: number | null; rankingMinimo?: number | null; texto?: string;
  }): Observable<CandidatoPageResponse> {
    const query = new URLSearchParams({ page: String(params.page), size: String(params.size) });
    if (params.distanciaMaxKm != null) query.set('distanciaMaxKm', String(params.distanciaMaxKm));
    if (params.rankingMinimo != null) query.set('rankingMinimo', String(params.rankingMinimo));
    if (params.texto?.trim()) query.set('texto', params.texto.trim());
    return this.http.get<CandidatoPageResponse>(`${this.baseUrl}/cliente/${solicitudId}/candidatos?${query}`);
  }

  seleccionarParaCliente(solicitudId: number, tecnicoId: number): Observable<AsignacionOfertaResponse> {
    return this.http.post<AsignacionOfertaResponse>(`${this.baseUrl}/cliente/${solicitudId}/tecnico/${tecnicoId}`, {});
  }

  historialPublico(tecnicoId: number): Observable<TrabajoPublicoTecnico[]> {
    return this.http.get<TrabajoPublicoTecnico[]>(`${this.baseUrl}/tecnicos/${tecnicoId}/historial-publico`);
  }

  reportarTecnico(solicitudId: number, tecnicoId: number, motivo: string): Observable<TecnicoReporteResponse> {
    return this.http.post<TecnicoReporteResponse>(`${this.baseUrl}/reportes`, { solicitudId, tecnicoId, motivo });
  }

  obtenerCotizadores(solicitudId: number): Observable<CandidatoDto[]> {
    return this.http.get<CandidatoDto[]>(`${this.baseUrl}/evaluaciones/candidatos/${solicitudId}`);
  }

  enviarEvaluacion(solicitudId: number, tecnicoId: number, tipo: 'VIRTUAL' | 'PRESENCIAL'): Observable<CotizacionEvaluacionResponse> {
    return this.http.post<CotizacionEvaluacionResponse>(
      `${this.baseUrl}/evaluaciones/solicitud/${solicitudId}/tecnico/${tecnicoId}?tipo=${tipo}`, {}
    );
  }

  listarEvaluacionesSolicitud(solicitudId: number): Observable<CotizacionEvaluacionResponse[]> {
    return this.http.get<CotizacionEvaluacionResponse[]>(`${this.baseUrl}/evaluaciones/solicitud/${solicitudId}`);
  }

  listarEvaluacionesTecnico(tecnicoId: number): Observable<CotizacionEvaluacionResponse[]> {
    return this.http.get<CotizacionEvaluacionResponse[]>(`${this.baseUrl}/evaluaciones/tecnico/${tecnicoId}`);
  }

  responderEvaluacion(id: number, aceptar: boolean): Observable<CotizacionEvaluacionResponse> {
    return this.http.post<CotizacionEvaluacionResponse>(
      `${this.baseUrl}/evaluaciones/${id}/${aceptar ? 'aceptar' : 'rechazar'}`, {}
    );
  }

  listarOfertasPorTecnico(tecnicoId: number): Observable<AsignacionOfertaResponse[]> {
    return this.http.get<AsignacionOfertaResponse[]>(`${this.baseUrl}/ofertas/tecnico/${tecnicoId}`);
  }

  obtenerDetalleOferta(ofertaId: number): Observable<OfertaDetalleResponse> {
    return this.http.get<OfertaDetalleResponse>(`${this.baseUrl}/ofertas/${ofertaId}/detalle`);
  }

  listarTrabajosPorTecnico(tecnicoId: number): Observable<AsignacionResponse[]> {
    return this.http.get<AsignacionResponse[]>(`${this.baseUrl}/tecnico/${tecnicoId}`);
  }

  aceptarOferta(ofertaId: number): Observable<AsignacionResponse> {
    return this.http.post<AsignacionResponse>(`${this.baseUrl}/ofertas/${ofertaId}/aceptar`, {});
  }

  rechazarOferta(ofertaId: number): Observable<AsignacionOfertaResponse> {
    return this.http.post<AsignacionOfertaResponse>(`${this.baseUrl}/ofertas/${ofertaId}/rechazar`, {});
  }
}
