import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, finalize, shareReplay, switchMap, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { TokenStorageService } from '../services/token-storage.service';

let refreshInFlight$: Observable<unknown> | null = null;

export const refreshOn401Interceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const tokenStorage = inject(TokenStorageService);
  const router = inject(Router);

  const isRefreshCall = req.url.includes('/auth/refresh');
  const isPublicAuthCall = [
    '/auth/login',
    '/auth/register',
    '/auth/forgot-password',
    '/auth/reset-password',
  ].some((path) => req.url.includes(path));
  const isCredentialValidationCall = [
    '/auth/change-password',
    '/auth/email-change-requests',
  ].some((path) => req.url.includes(path));

  return next(req).pipe(
    catchError((err: unknown) => {
      const isHttpError = err instanceof HttpErrorResponse;
      if (!isHttpError || err.status !== 401 || isRefreshCall || isPublicAuthCall || isCredentialValidationCall) {
        return throwError(() => err);
      }

      if (!tokenStorage.getRefreshToken()) {
        authService.clearSession();
        router.navigate(['/login']);
        return throwError(() => err);
      }

      if (!refreshInFlight$) {
        refreshInFlight$ = authService.refresh().pipe(
          finalize(() => (refreshInFlight$ = null)),
          shareReplay({ bufferSize: 1, refCount: false })
        );
      }

      return refreshInFlight$.pipe(
        switchMap(() => {
          const newToken = tokenStorage.getAccessToken();
          const retried = newToken
            ? req.clone({ setHeaders: { Authorization: `Bearer ${newToken}` } })
            : req;
          return next(retried);
        }),
        catchError((refreshErr) => {
          authService.clearSession();
          router.navigate(['/login']);
          return throwError(() => refreshErr);
        })
      );
    })
  );
};
