import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, catchError, of } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  SaveServiceCategoryPayload,
  SaveServiceOptionPayload,
  ServiceCategory,
  ServiceOption,
} from '../models/service-request.models';

@Injectable({ providedIn: 'root' })
export class ServiceCatalogService {
  private readonly baseUrl = environment.apiBaseUrl;

  constructor(private readonly http: HttpClient) {}

  listCategories(): Observable<ServiceCategory[]> {
    return this.http
      .get<ServiceCategory[]>(`${this.baseUrl}/categorias`)
      .pipe(catchError(() => of(this.mockCategories())));
  }

  listCategoriesForAdmin(): Observable<ServiceCategory[]> {
    return this.http.get<ServiceCategory[]>(`${this.baseUrl}/categorias/admin`);
  }

  createCategory(payload: SaveServiceCategoryPayload): Observable<ServiceCategory> {
    return this.http.post<ServiceCategory>(`${this.baseUrl}/categorias`, payload);
  }

  updateCategory(categoryId: number, payload: SaveServiceCategoryPayload): Observable<ServiceCategory> {
    return this.http.put<ServiceCategory>(`${this.baseUrl}/categorias/${categoryId}`, payload);
  }

  deactivateCategory(categoryId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/categorias/${categoryId}`);
  }

  listServicesForAdmin(categoryId: number): Observable<ServiceOption[]> {
    return this.http.get<ServiceOption[]>(`${this.baseUrl}/categorias/${categoryId}/servicios/admin`);
  }

  createService(categoryId: number, payload: SaveServiceOptionPayload): Observable<ServiceOption> {
    return this.http.post<ServiceOption>(`${this.baseUrl}/categorias/${categoryId}/servicios`, payload);
  }

  updateService(categoryId: number, serviceId: number, payload: SaveServiceOptionPayload): Observable<ServiceOption> {
    return this.http.put<ServiceOption>(`${this.baseUrl}/categorias/${categoryId}/servicios/${serviceId}`, payload);
  }

  deactivateService(categoryId: number, serviceId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/categorias/${categoryId}/servicios/${serviceId}`);
  }

  private mockCategories(): ServiceCategory[] {
    return [
      {
        id: 1,
        codigo: 'ELE',
        nombre: 'Electricidad',
        descripcion: 'Instalaciones, fallas y tableros electricos.',
        activo: true,
        servicios: [
          {
            id: 1,
            categoriaId: 1,
            codigo: 'ELE-TAB',
            nombre: 'Revision de tablero',
            descripcion: 'Evaluacion de interruptores, llaves y carga.',
            precioBaseReferencial: 80,
            requiereFoto: true,
            activo: true,
          },
          {
            id: 2,
            categoriaId: 1,
            codigo: 'ELE-TOM',
            nombre: 'Reparacion de tomacorriente',
            descripcion: 'Cambio o reparacion de punto electrico.',
            precioBaseReferencial: 45,
            requiereFoto: false,
            activo: true,
          },
        ],
      },
      {
        id: 2,
        codigo: 'GAS',
        nombre: 'Gasfiteria',
        descripcion: 'Fugas, griferias, drenajes y tuberias.',
        activo: true,
        servicios: [
          {
            id: 3,
            categoriaId: 2,
            codigo: 'GAS-FUG',
            nombre: 'Deteccion de fuga',
            descripcion: 'Diagnostico y sellado de fuga visible.',
            precioBaseReferencial: 65,
            requiereFoto: true,
            activo: true,
          },
          {
            id: 4,
            categoriaId: 2,
            codigo: 'GAS-GRI',
            nombre: 'Cambio de griferia',
            descripcion: 'Instalacion o recambio de accesorios.',
            precioBaseReferencial: 70,
            requiereFoto: false,
            activo: true,
          },
        ],
      },
      {
        id: 3,
        codigo: 'LIM',
        nombre: 'Limpieza',
        descripcion: 'Apoyo para limpieza puntual del hogar.',
        activo: true,
        servicios: [
          {
            id: 5,
            categoriaId: 3,
            codigo: 'LIM-DEP',
            nombre: 'Limpieza profunda',
            descripcion: 'Atencion completa para ambientes principales.',
            precioBaseReferencial: 120,
            requiereFoto: false,
            activo: true,
          },
        ],
      },
    ];
  }
}