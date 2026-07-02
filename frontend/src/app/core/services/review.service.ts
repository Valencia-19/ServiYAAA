import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface ReviewResponse { id:number; solicitudId:number; clienteId:number; tecnicoId:number; puntuacion:number; comentario?:string|null; createdAt:string; }

@Injectable({ providedIn: 'root' })
export class ReviewService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiBaseUrl}/reviews`;
  crear(payload: { solicitudId:number; clienteId:number; tecnicoId:number; puntuacion:number; comentario:string }): Observable<ReviewResponse> {
    return this.http.post<ReviewResponse>(this.url, payload);
  }
  listarTecnico(tecnicoId:number): Observable<ReviewResponse[]> {
    return this.http.get<ReviewResponse[]>(`${this.url}/tecnico/${tecnicoId}`);
  }
}
