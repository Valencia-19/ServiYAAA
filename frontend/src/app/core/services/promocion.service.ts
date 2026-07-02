import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CrearPromocion, Promocion } from '../models/promocion.models';
@Injectable({ providedIn: 'root' })
export class PromocionService {
  private readonly http = inject(HttpClient); private readonly url = `${environment.apiBaseUrl}/tecnicos/promociones`;
  publicadas(): Observable<Promocion[]> { return this.http.get<Promocion[]>(this.url); }
  mias(): Observable<Promocion[]> { return this.http.get<Promocion[]>(`${this.url}/mias`); }
  crear(payload: CrearPromocion): Observable<Promocion> { return this.http.post<Promocion>(this.url, payload); }
  administrar(estado?: string): Observable<Promocion[]> { return this.http.get<Promocion[]>(`${this.url}/admin${estado ? `?estado=${estado}` : ''}`); }
  revisar(id: number, aprobar: boolean, observacion?: string): Observable<Promocion> { return this.http.patch<Promocion>(`${this.url}/${id}/${aprobar ? 'aprobar' : 'rechazar'}`, { observacion }); }
}
