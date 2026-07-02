/** Forma exacta del cuerpo de error que arma GlobalExceptionHandler en cada microservicio. */
export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
}
