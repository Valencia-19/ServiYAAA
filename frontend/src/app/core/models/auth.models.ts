/**
 * Modelos espejo de los DTOs reales de MS1 Auth.
 * No agregar campos que no existan en el backend.
 */

export interface RegisterRequest {
  email: string;
  password: string;
  nombre: string;
}

export interface TrabajadorCreadoResponse {
  id: number;
  email: string;
  nombre: string;
  role: 'TRABAJADOR';
  roles: ['TRABAJADOR'];
  enabled: boolean;
  mustChangePassword: boolean;
}

export interface TrabajadorAdminResponse {
  id: number;
  email: string;
  nombre: string;
  enabled: boolean;
  mustChangePassword: boolean;
  createdAt: string;
  updatedAt: string | null;
}

export interface UsuarioAdminResponse {
  id: number;
  email: string;
  nombre: string;
  roles: AppRole[];
  enabled: boolean;
  mustChangePassword: boolean;
  createdAt: string;
  updatedAt: string | null;
}

export interface EmailChangeRequestResponse {
  id: number;
  authUserId: number;
  nombre: string;
  currentEmail: string;
  requestedEmail: string;
  status: 'PENDIENTE' | 'APROBADA' | 'RECHAZADA';
  requestedAt: string;
  resolvedAt: string | null;
}

export interface LoginRequest {
  email?: string;
  username?: string;
  password: string;
}

export interface RefreshRequest {
  refreshToken: string;
}

export interface ForgotPasswordRequest {
  email: string;
}

export interface ResetPasswordRequest {
  token: string;
  newPassword: string;
}

export interface AuthResponse {
  accessToken: string;
  token: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  userId: number;
  username: string;
  email: string;
  role: string;
  roles: string[];
  expiresAt: string;
  mustChangePassword: boolean;
}

export interface AuthMeResponse {
  sub: string;
  uid: number;
  role: AppRole;
  roles: AppRole[];
  issuer: string;
  mustChangePassword: boolean;
}

export type AppRole = 'ADMIN' | 'TRABAJADOR' | 'TECNICO' | 'CLIENTE';

/** Forma de los claims que MS1 emite en el JWT (ver AuthService.emitirTokens). */
export interface JwtClaims {
  sub: string;
  uid: number;
  role: AppRole;
  roles: AppRole[];
  iss: string;
  iat: number;
  exp: number;
  mustChangePassword?: boolean;
}

/** Sesión activa derivada del JWT decodificado en el cliente. */
export interface CurrentUser {
  uid: number;
  email: string;
  role: AppRole;
  roles: AppRole[];
  mustChangePassword: boolean;
}
