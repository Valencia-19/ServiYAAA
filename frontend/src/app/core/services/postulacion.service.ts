import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  PostulacionDocumentoResponse,
  PostulacionResponse,
  PostularTecnicoRequest,
  RevisarPostulacionRequest,
  SubirDocumentoRequest,
} from '../models/tecnico.models';

@Injectable({ providedIn: 'root' })
export class PostulacionService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/tecnicos/postulaciones`;

  postular(payload: PostularTecnicoRequest): Observable<PostulacionResponse> {
    return this.http.post<PostulacionResponse>(this.baseUrl, payload);
  }

  subirDocumento(postulacionId: number, payload: SubirDocumentoRequest): Observable<PostulacionDocumentoResponse> {
    return this.http.post<PostulacionDocumentoResponse>(`${this.baseUrl}/${postulacionId}/documentos`, payload);
  }

  subirDocumentoArchivo(
    postulacionId: number,
    tipoDocumento: string,
    archivo: File,
    observacion?: string,
  ): Observable<PostulacionDocumentoResponse> {
    const formData = new FormData();
    formData.append('tipoDocumento', tipoDocumento);
    formData.append('archivo', archivo);
    if (observacion) {
      formData.append('observacion', observacion);
    }
    return this.http.post<PostulacionDocumentoResponse>(`${this.baseUrl}/${postulacionId}/documentos/archivo`, formData);
  }

  descargarDocumentoArchivo(archivoUrl: string): Observable<Blob> {
    const url = archivoUrl.startsWith('http://') || archivoUrl.startsWith('https://')
      ? archivoUrl
      : `${environment.apiBaseUrl.replace(/\/api\/v1\/?$/, '')}${archivoUrl}`;

    return this.http.get(url, { responseType: 'blob' });
  }

  eliminarDocumento(postulacionId: number, documentoId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${postulacionId}/documentos/${documentoId}`);
  }

  misPostulaciones(): Observable<PostulacionResponse[]> {
    return this.http.get<PostulacionResponse[]>(`${this.baseUrl}/mias`);
  }

  obtener(postulacionId: number): Observable<PostulacionResponse> {
    return this.http.get<PostulacionResponse>(`${this.baseUrl}/${postulacionId}`);
  }

  /** Solo ADMIN. Si no se indica estado, el backend filtra por PENDIENTE. */
  listar(estado?: string): Observable<PostulacionResponse[]> {
    const url = estado ? `${this.baseUrl}?estado=${estado}` : this.baseUrl;
    return this.http.get<PostulacionResponse[]>(url);
  }

  aprobar(postulacionId: number, payload: RevisarPostulacionRequest): Observable<PostulacionResponse> {
    return this.http.put<PostulacionResponse>(`${this.baseUrl}/${postulacionId}/aprobar`, payload);
  }

  rechazar(postulacionId: number, payload: RevisarPostulacionRequest): Observable<PostulacionResponse> {
    return this.http.put<PostulacionResponse>(`${this.baseUrl}/${postulacionId}/rechazar`, payload);
  }
}
