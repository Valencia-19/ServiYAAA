import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ServiceRequest } from '../models/service-request.models';
import { TecnicoReporteResponse } from '../models/asignacion.models';

@Injectable({ providedIn: 'root' })
export class WorkerService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiBaseUrl;

  listarSolicitudes(): Observable<ServiceRequest[]> {
    return this.http.get<ServiceRequest[]>(`${this.baseUrl}/solicitudes?requiereCotizacion=true`);
  }

  actualizarEstado(solicitudId: number, estado: string, motivo?: string): Observable<void> {
    return this.http.put<void>(`${this.baseUrl}/solicitudes/${solicitudId}/estado`, { estado, motivo });
  }

  listarReportesTecnicos(): Observable<TecnicoReporteResponse[]> {
    return this.http.get<TecnicoReporteResponse[]>(`${this.baseUrl}/asignaciones/reportes`);
  }

  descargarEvidencia(archivoUrl: string): Observable<Blob> {
    const url = archivoUrl.startsWith('http') ? archivoUrl
      : `${this.baseUrl.replace(/\/api\/v1\/?$/, '')}${archivoUrl}`;
    return this.http.get(url, { responseType: 'blob' });
  }
}
