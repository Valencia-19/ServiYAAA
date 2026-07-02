import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { AppRole } from '../models/auth.models';
import { defaultRouteForRole } from '../util/role-routing.util';

/**
 * Crea un guard que exige que el usuario tenga AL MENOS UNO de los roles indicados.
 * Si no lo tiene, lo manda a su propio dashboard por defecto (no a un error generico),
 * para que la experiencia se sienta cuidada en vez de un simple "403".
 */
export function roleGuard(allowedRoles: AppRole[]): CanActivateFn {
  return () => {
    const authService = inject(AuthService);
    const router = inject(Router);

    const user = authService.currentUser();
    if (!user) {
      return router.createUrlTree(['/login']);
    }

    const hasAccess = allowedRoles.some((role) => user.roles.includes(role));
    if (hasAccess) {
      return true;
    }

    const fallbackRole = authService.activeMode() && user.roles.includes(authService.activeMode()!)
      ? authService.activeMode()!
      : user.role;
    return router.createUrlTree([defaultRouteForRole(fallbackRole)]);
  };
}
