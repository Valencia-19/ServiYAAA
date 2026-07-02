import { Injectable } from '@angular/core';

const ACCESS_KEY = 'serviya.accessToken';
const REFRESH_KEY = 'serviya.refreshToken';

/**
 * Encapsula el acceso al storage del navegador. Si el dia de manana se quiere migrar a
 * cookies httpOnly (mas seguro contra XSS), solo se toca este archivo.
 */
@Injectable({ providedIn: 'root' })
export class TokenStorageService {
  getAccessToken(): string | null {
    return localStorage.getItem(ACCESS_KEY) ?? sessionStorage.getItem(ACCESS_KEY);
  }

  getRefreshToken(): string | null {
    return localStorage.getItem(REFRESH_KEY) ?? sessionStorage.getItem(REFRESH_KEY);
  }

  isPersistentSession(): boolean {
    return localStorage.getItem(ACCESS_KEY) !== null;
  }

  setTokens(accessToken: string, refreshToken?: string | null, persistent = true): void {
    this.clear();
    const storage = persistent ? localStorage : sessionStorage;
    storage.setItem(ACCESS_KEY, accessToken);
    if (refreshToken) {
      storage.setItem(REFRESH_KEY, refreshToken);
    }
  }

  clear(): void {
    localStorage.removeItem(ACCESS_KEY);
    localStorage.removeItem(REFRESH_KEY);
    sessionStorage.removeItem(ACCESS_KEY);
    sessionStorage.removeItem(REFRESH_KEY);
  }
}
