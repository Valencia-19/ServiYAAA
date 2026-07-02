import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ServiceRequest } from '../models/service-request.models';
import { ComprobantePago, ComprobanteDesembolso, Cotizacion, CrearCotizacionRequest, CrearPagoRequest, IdentidadDni, Pago, CuentaDesembolso, CuentaDesembolsoRequest } from '../models/financial.models';

@Injectable({ providedIn: 'root' })
export class FinancialService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiBaseUrl;

  crearCotizacion(payload: CrearCotizacionRequest): Observable<Cotizacion> {
    return this.http.post<Cotizacion>(`${this.baseUrl}/cotizaciones`, payload);
  }

  listarCotizaciones(solicitudId?: number): Observable<Cotizacion[]> {
    const params = solicitudId == null ? undefined : new HttpParams().set('solicitudId', solicitudId);
    return this.http.get<Cotizacion[]>(`${this.baseUrl}/cotizaciones`, { params });
  }

  aceptarCotizacion(id: number): Observable<Cotizacion> {
    return this.http.patch<Cotizacion>(`${this.baseUrl}/cotizaciones/${id}/aceptar`, {});
  }

  rechazarCotizacion(id: number): Observable<Cotizacion> {
    return this.http.patch<Cotizacion>(`${this.baseUrl}/cotizaciones/${id}/rechazar`, {});
  }

  crearPago(payload: CrearPagoRequest): Observable<Pago> {
    return this.http.post<Pago>(`${this.baseUrl}/pagos`, payload);
  }

  listarPagos(): Observable<Pago[]> {
    return this.http.get<Pago[]>(`${this.baseUrl}/pagos`);
  }

  confirmarServicio(pagoId: number): Observable<Pago> {
    return this.http.post<Pago>(`${this.baseUrl}/pagos/${pagoId}/confirmar-servicio`, {});
  }

  listarPagosTecnico(): Observable<Pago[]> {
    return this.http.get<Pago[]>(`${this.baseUrl}/pagos/tecnico/me`);
  }

  obtenerCuentaDesembolso(): Observable<CuentaDesembolso> {
    return this.http.get<CuentaDesembolso>(`${this.baseUrl}/cuentas-desembolso/me`);
  }

  guardarCuentaDesembolso(payload: CuentaDesembolsoRequest): Observable<CuentaDesembolso> {
    return this.http.put<CuentaDesembolso>(`${this.baseUrl}/cuentas-desembolso/me`, payload);
  }

  listarDesembolsos(): Observable<Pago[]> {
    return this.http.get<Pago[]>(`${this.baseUrl}/pagos/desembolsos`);
  }

  asignarDesembolso(pagoId: number): Observable<Pago> {
    return this.http.post<Pago>(`${this.baseUrl}/pagos/${pagoId}/asignar-desembolso`, {});
  }

  registrarDesembolso(pagoId: number, numeroOperacion: string, observacion: string): Observable<Pago> {
    return this.http.post<Pago>(`${this.baseUrl}/pagos/${pagoId}/registrar-desembolso`, { numeroOperacion, observacion });
  }

  obtenerComprobanteDesembolso(pagoId: number): Observable<ComprobanteDesembolso> {
    return this.http.get<ComprobanteDesembolso>(`${this.baseUrl}/pagos/${pagoId}/comprobante-desembolso`);
  }

  obtenerComprobante(pagoId: number): Observable<ComprobantePago> {
    return this.http.get<ComprobantePago>(`${this.baseUrl}/pagos/${pagoId}/comprobante`);
  }

  consultarDni(dni: string): Observable<IdentidadDni> {
    return this.http.get<IdentidadDni>(`${this.baseUrl}/pagos/identidad/dni/${encodeURIComponent(dni)}`);
  }

  obtenerSolicitud(id: number): Observable<ServiceRequest> {
    return this.http.get<ServiceRequest>(`${this.baseUrl}/solicitudes/${id}`);
  }
}
