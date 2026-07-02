import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { TokenStorageService } from './token-storage.service';
import {
  AppRole,
  AuthMeResponse,
  AuthResponse,
  CurrentUser,
  ForgotPasswordRequest,
  JwtClaims,
  LoginRequest,
  RegisterRequest,
  ResetPasswordRequest,
  TrabajadorCreadoResponse,
  TrabajadorAdminResponse,
  EmailChangeRequestResponse,
  UsuarioAdminResponse,
} from '../models/auth.models';

const ACTIVE_MODE_KEY = 'serviya.activeMode';
const APP_ROLES: AppRole[] = ['ADMIN', 'TRABAJADOR', 'TECNICO', 'CLIENTE'];

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly baseUrl = `${environment.apiBaseUrl}/auth`;

  /** Usuario actual derivado del JWT decodificado en el cliente (no se vuelve a pedir al backend). */
  readonly currentUser = signal<CurrentUser | null>(this.readUserFromStoredToken());

  /** Rol con el que el usuario está navegando ahora mismo (para personas con CLIENTE + TECNICO). */
  readonly activeMode = signal<AppRole | null>(this.readActiveMode());

  readonly isAuthenticated = computed(() => this.currentUser() !== null);
  readonly roles = computed<AppRole[]>(() => this.currentUser()?.roles ?? []);

  constructor() {
    const user = this.currentUser();
    if (user) {
      this.ensureActiveMode(user);
    }
  }

  hasRole(role: AppRole): boolean {
    return this.roles().includes(role);
  }

  setActiveMode(role: AppRole): void {
    if (!this.hasRole(role)) {
      return;
    }
    this.activeMode.set(role);
    this.storeActiveMode(role);
  }

  me(): Observable<AuthMeResponse> {
    return this.http.get<AuthMeResponse>(`${this.baseUrl}/me`).pipe(
      tap((response) => {
        const roles = normalizeRoles(response.roles, response.role);
        const current: CurrentUser = {
          uid: response.uid,
          email: response.sub,
          role: normalizeRole(response.role, roles),
          roles,
          mustChangePassword: response.mustChangePassword,
        };
        this.currentUser.set(current);
        this.ensureActiveMode(current);
      })
    );
  }

  register(payload: RegisterRequest): Observable<unknown> {
    return this.http.post(`${this.baseUrl}/register`, payload);
  }

  crearTrabajador(payload: RegisterRequest): Observable<TrabajadorCreadoResponse> {
    return this.http.post<TrabajadorCreadoResponse>(`${this.baseUrl}/admin/trabajadores`, payload);
  }

  listarTrabajadores(): Observable<TrabajadorAdminResponse[]> {
    return this.http.get<TrabajadorAdminResponse[]>(`${this.baseUrl}/admin/trabajadores`);
  }

  listarUsuariosAdmin(): Observable<UsuarioAdminResponse[]> {
    return this.http.get<UsuarioAdminResponse[]>(`${this.baseUrl}/admin/usuarios`);
  }

  cambiarEstadoUsuario(id: number, enabled: boolean): Observable<UsuarioAdminResponse> {
    return this.http.patch<UsuarioAdminResponse>(`${this.baseUrl}/admin/usuarios/${id}/estado`, { enabled });
  }

  cambiarEstadoTrabajador(id: number, enabled: boolean): Observable<TrabajadorAdminResponse> {
    return this.http.patch<TrabajadorAdminResponse>(`${this.baseUrl}/admin/trabajadores/${id}/estado`, { enabled });
  }

  restablecerPasswordTrabajador(id: number, temporaryPassword: string): Observable<TrabajadorAdminResponse> {
    return this.http.post<TrabajadorAdminResponse>(`${this.baseUrl}/admin/trabajadores/${id}/restablecer-password`, {
      temporaryPassword,
    });
  }

  cambiarPassword(currentPassword: string, newPassword: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${this.baseUrl}/change-password`, { currentPassword, newPassword });
  }

  solicitarCambioEmail(currentPassword: string, newEmail: string): Observable<EmailChangeRequestResponse> {
    return this.http.post<EmailChangeRequestResponse>(`${this.baseUrl}/email-change-requests`, {
      currentPassword,
      newEmail,
    });
  }

  listarCambiosEmail(): Observable<EmailChangeRequestResponse[]> {
    return this.http.get<EmailChangeRequestResponse[]>(`${this.baseUrl}/admin/email-change-requests`);
  }

  resolverCambioEmail(id: number, aprobar: boolean): Observable<EmailChangeRequestResponse> {
    return this.http.patch<EmailChangeRequestResponse>(
      `${this.baseUrl}/admin/email-change-requests/${id}/${aprobar ? 'aprobar' : 'rechazar'}`,
      {}
    );
  }

  listarPersonal(): Observable<any[]> { return this.http.get<any[]>(`${this.baseUrl}/admin/personal`); }
  configurarPersonal(id:number,payload:{monthlySalary:number;scheduleStart:string;scheduleEnd:string}):Observable<any>{return this.http.patch<any>(`${this.baseUrl}/admin/personal/${id}`,payload);}
  listarAsistenciasAdmin():Observable<any[]>{return this.http.get<any[]>(`${this.baseUrl}/admin/personal/asistencias`);}
  pagarQuincena(id:number,payload:{periodStart:string;periodEnd:string;referenceCode?:string}):Observable<any>{return this.http.post<any>(`${this.baseUrl}/admin/personal/${id}/pagos`,payload);}
  listarPagosPlanilla():Observable<any[]>{return this.http.get<any[]>(`${this.baseUrl}/admin/personal/pagos`);}
  marcarAsistencia():Observable<any>{return this.http.post<any>(`${this.baseUrl}/trabajador/asistencia/marcar`,{});}
  misAsistencias():Observable<any[]>{return this.http.get<any[]>(`${this.baseUrl}/trabajador/asistencia/me`);}

  login(payload: LoginRequest, remember = false): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/login`, payload).pipe(
      tap((res) => this.applySession(res, remember))
    );
  }

  refresh(): Observable<AuthResponse> {
    const refreshToken = this.tokenStorage.getRefreshToken();
    if (!refreshToken) {
      throw new Error('No hay refresh token disponible.');
    }
    return this.http.post<AuthResponse>(`${this.baseUrl}/refresh`, { refreshToken }).pipe(
      tap((res) => this.applySession(res, this.tokenStorage.isPersistentSession()))
    );
  }

  forgotPassword(payload: ForgotPasswordRequest): Observable<unknown> {
    return this.http.post(`${this.baseUrl}/forgot-password`, payload);
  }

  resetPassword(payload: ResetPasswordRequest): Observable<unknown> {
    return this.http.post(`${this.baseUrl}/reset-password`, payload);
  }

  logout(): void {
    const refreshToken = this.tokenStorage.getRefreshToken();
    // Best-effort: si la llamada falla igual limpiamos la sesion local.
    if (refreshToken) {
      this.http.post(`${this.baseUrl}/logout`, { refreshToken }).subscribe({
        next: () => undefined,
        error: () => undefined,
      });
    }
    this.clearSession();
  }

  clearSession(): void {
    this.tokenStorage.clear();
    localStorage.removeItem(ACTIVE_MODE_KEY);
    sessionStorage.removeItem(ACTIVE_MODE_KEY);
    this.currentUser.set(null);
    this.activeMode.set(null);
  }

  private applySession(res: AuthResponse, remember: boolean): void {
    const accessToken = res.accessToken || res.token;
    if (!accessToken) {
      throw new Error('El backend no devolvio un access token.');
    }
    this.tokenStorage.setTokens(accessToken, res.refreshToken, remember);
    const roles = normalizeRoles(res.roles, res.role);
    const user: CurrentUser = {
      uid: res.userId,
      email: res.email,
      role: normalizeRole(res.role, roles),
      roles,
      mustChangePassword: !!res.mustChangePassword,
    };
    this.currentUser.set(user);
    this.ensureActiveMode(user);
  }

  private readActiveMode(): AppRole | null {
    const stored = localStorage.getItem(ACTIVE_MODE_KEY) ?? sessionStorage.getItem(ACTIVE_MODE_KEY);
    return isAppRole(stored) ? stored : null;
  }

  private storeActiveMode(role: AppRole): void {
    if (this.tokenStorage.isPersistentSession()) {
      sessionStorage.removeItem(ACTIVE_MODE_KEY);
      localStorage.setItem(ACTIVE_MODE_KEY, role);
      return;
    }
    localStorage.removeItem(ACTIVE_MODE_KEY);
    sessionStorage.setItem(ACTIVE_MODE_KEY, role);
  }

  private readUserFromStoredToken(): CurrentUser | null {
    const token = this.tokenStorage.getAccessToken();
    if (!token) {
      return null;
    }
    const claims = decodeJwt(token);
    if (!claims || isExpired(claims)) {
      return null;
    }
    const roles = normalizeRoles(claims.roles, claims.role);
    return {
      uid: claims.uid,
      email: claims.sub,
      role: normalizeRole(claims.role, roles),
      roles,
      mustChangePassword: !!claims.mustChangePassword,
    };
  }

  private ensureActiveMode(user: CurrentUser): void {
    const stored = this.readActiveMode();
    this.setActiveMode(stored && user.roles.includes(stored) ? stored : user.role);
  }
}

function isAppRole(value: unknown): value is AppRole {
  return typeof value === 'string' && APP_ROLES.includes(value as AppRole);
}

function normalizeRoles(roles: unknown, primaryRole: unknown): AppRole[] {
  const normalized = Array.isArray(roles) ? roles.filter(isAppRole) : [];
  if (isAppRole(primaryRole) && !normalized.includes(primaryRole)) {
    normalized.push(primaryRole);
  }
  return normalized.length > 0 ? normalized : ['CLIENTE'];
}

function normalizeRole(role: unknown, roles: AppRole[]): AppRole {
  return isAppRole(role) && roles.includes(role) ? role : roles[0];
}

/** Decodifica el payload de un JWT (base64url) sin validar la firma: solo para leer claims en el cliente. */
function decodeJwt(token: string): JwtClaims | null {
  try {
    const payload = token.split('.')[1];
    const normalized = payload.replace(/-/g, '+').replace(/_/g, '/');
    const padded = normalized.padEnd(normalized.length + ((4 - (normalized.length % 4)) % 4), '=');
    const json = decodeURIComponent(
      atob(padded)
        .split('')
        .map((c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0'))
        .join('')
    );
    return JSON.parse(json) as JwtClaims;
  } catch {
    return null;
  }
}

function isExpired(claims: JwtClaims): boolean {
  const nowSeconds = Math.floor(Date.now() / 1000);
  return claims.exp <= nowSeconds;
}
