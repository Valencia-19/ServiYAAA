import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, map, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CustomerProfile, CustomerProfilePayload, TecnicoFavorito } from '../models/customer-profile.models';

@Injectable({ providedIn: 'root' })
export class CustomerProfileService {
  private readonly storageKey = 'serviya.customer-profile';
  private readonly baseUrl = environment.apiBaseUrl;

  constructor(private readonly http: HttpClient) {}

  loadProfile(customerId: number): Observable<CustomerProfile> {
    return this.http.get<CustomerProfile>(`${this.baseUrl}/usuarios/${customerId}/perfil`).pipe(
      map((profile) => ({ ...profile, source: 'api' as const })),
      tap((profile) => this.saveLocal(profile))
    );
  }

  loadMyProfile(): Observable<CustomerProfile> {
    return this.http.get<CustomerProfile>(`${this.baseUrl}/clientes/me`).pipe(
      map((profile) => ({ ...profile, source: 'api' as const })),
      tap((profile) => this.saveLocal(profile))
    );
  }

  saveProfile(customerId: number, payload: CustomerProfilePayload): Observable<CustomerProfile> {
    return this.http.put<CustomerProfile>(`${this.baseUrl}/usuarios/${customerId}/perfil`, payload).pipe(
      map((profile) => ({ ...profile, source: 'api' as const })),
      tap((profile) => this.saveLocal(profile))
    );
  }

  saveMyProfile(payload: CustomerProfilePayload): Observable<CustomerProfile> {
    return this.http.put<CustomerProfile>(`${this.baseUrl}/usuarios/me/perfil`, payload).pipe(
      map((profile) => ({ ...profile, source: 'api' as const })),
      tap((profile) => this.saveLocal(profile))
    );
  }

  listarTecnicosFavoritos(): Observable<TecnicoFavorito[]> {
    return this.http.get<TecnicoFavorito[]>(`${this.baseUrl}/clientes/me/favoritos`);
  }

  agregarTecnicoFavorito(tecnicoId: number): Observable<TecnicoFavorito> {
    return this.http.post<TecnicoFavorito>(`${this.baseUrl}/clientes/me/favoritos/${tecnicoId}`, {});
  }

  quitarTecnicoFavorito(tecnicoId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/clientes/me/favoritos/${tecnicoId}`);
  }

  private saveLocal(profile: CustomerProfile): void {
    localStorage.setItem(this.storageKey, JSON.stringify(profile));
  }
}
