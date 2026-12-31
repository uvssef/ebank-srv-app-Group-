import { HttpErrorResponse } from '@angular/common/http';

// credit-service met le message destine a l'utilisateur dans "detail"
export function errorMessageOf(error: unknown, defaultMessage: string): string {
  if (error instanceof HttpErrorResponse && typeof error.error?.detail === 'string') {
    return error.error.detail;
  }
  return defaultMessage;
}
