import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, map, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CreateServiceRequestPayload, ServiceRequest } from '../models/service-request.models';

@Injectable({ providedIn: 'root' })
export class CustomerRequestService {
  private readonly baseUrl = environment.apiBaseUrl;
  private readonly storageKey = 'serviya.customer-requests';

  constructor(private readonly http: HttpClient) {}

  createRequest(payload: CreateServiceRequestPayload): Observable<ServiceRequest> {
    return this.http.post<ServiceRequest>(`${this.baseUrl}/solicitudes`, payload).pipe(
      map((request) => ({ ...request, source: 'api' as const })),
      tap((request) => this.saveRequest(request))
    );
  }

  listRequestsByClient(customerId: number): Observable<ServiceRequest[]> {
    return this.http.get<ServiceRequest[]>(`${this.baseUrl}/solicitudes?clienteId=${customerId}`).pipe(
      map((requests) => requests.map((request) => ({ ...request, source: 'api' as const }))),
      tap((requests) => localStorage.setItem(this.storageKey, JSON.stringify(requests)))
    );
  }

  getRequest(requestId: number): Observable<ServiceRequest> {
    return this.http.get<ServiceRequest>(`${this.baseUrl}/solicitudes/${requestId}`).pipe(
      map((request) => ({ ...request, source: 'api' as const }))
    );
  }

  cancelRequest(requestId: number, motivo: string, customerId: number): Observable<ServiceRequest> {
    return this.http
      .post<ServiceRequest>(`${this.baseUrl}/solicitudes/${requestId}/cancelar`, {
        motivo,
        canceladoPorTipo: 'CLIENTE',
        canceladoPorId: customerId,
      })
      .pipe(
        map((request) => ({ ...request, source: 'api' as const })),
        tap((request) => this.saveRequest(request))
      );
  }

  uploadAttachment(requestId: number, file: File): Observable<unknown> {
    const form = new FormData();
    form.append('archivo', file);
    form.append('descripcion', `Evidencia enviada por el cliente: ${file.name}`);
    return this.http.post(`${this.baseUrl}/solicitudes/${requestId}/archivos/archivo`, form);
  }

  downloadAttachment(archivoUrl: string): Observable<Blob> {
    const url = archivoUrl.startsWith('http') ? archivoUrl
      : `${environment.apiBaseUrl.replace(/\/api\/v1\/?$/, '')}${archivoUrl}`;
    return this.http.get(url, { responseType: 'blob' });
  }

  private saveRequest(request: ServiceRequest): void {
    const requests = this.loadLocalRequests();
    const next = [request, ...requests.filter((item) => item.id !== request.id)];
    localStorage.setItem(this.storageKey, JSON.stringify(next));
  }

  private loadLocalRequests(): ServiceRequest[] {
    const raw = localStorage.getItem(this.storageKey);
    return raw ? (JSON.parse(raw) as ServiceRequest[]) : [];
  }

}
