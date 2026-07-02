import { AppRole } from '../models/auth.models';

export function defaultRouteForRole(role: AppRole): string {
  switch (role) {
    case 'ADMIN':
      return '/app/admin/dashboard';
    case 'TRABAJADOR':
      return '/app/trabajador/dashboard';
    case 'TECNICO':
      return '/app/tecnico/dashboard';
    case 'CLIENTE':
    default:
      return '/app/cliente/dashboard';
  }
}
