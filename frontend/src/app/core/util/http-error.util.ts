import { HttpErrorResponse } from '@angular/common/http';
import { ApiErrorBody } from '../models/api-error.model';

/**
 * Todos los microservicios devuelven errores con la forma de GlobalExceptionHandler
 * ({ timestamp, status, error, message }). Esta funcion centraliza la extraccion
 * del mensaje para mostrarlo al usuario de forma consistente.
 */
export function extractErrorMessage(err: unknown, fallback = 'Ocurrió un error inesperado. Intenta nuevamente.'): string {
  if (err instanceof HttpErrorResponse) {
    const body = err.error as ApiErrorBody | string | undefined;
    if (body && typeof body === 'object' && 'message' in body && body.message) {
      return body.message;
    }
    if (err.status === 0) {
      return 'No se pudo conectar con el servidor. Verifica tu conexión.';
    }
  }
  return fallback;
}
