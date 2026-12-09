import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';

import { ApiError, ApiErrorBody } from '../models/api-error.model';

function isApiErrorBody(value: unknown): value is ApiErrorBody {
  return typeof value === 'object' && value !== null && 'message' in value && 'status' in value;
}

/**
 * The single place an `HttpErrorResponse` is ever unwrapped in this app. Every service/component
 * downstream sees a plain {@link ApiError}, never Angular's HTTP error type - so "what does a
 * failed request look like" has exactly one answer across the whole app, including the
 * network-failure case (`error.status === 0`, e.g. offline/CORS/timeout), which has no
 * `ErrorResponse` body to read from.
 */
export const apiErrorInterceptor: HttpInterceptorFn = (req, next) =>
  next(req).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse)) {
        return throwError(() => error);
      }
      const body: unknown = error.error;
      const apiError: ApiError = isApiErrorBody(body)
        ? {
            status: body.status,
            message: body.message,
            fieldErrors: body.fieldErrors,
            isConflict: body.status === 409
          }
        : {
            status: error.status,
            message: error.status === 0 ? 'Could not reach the server. Check your connection.' : error.message,
            fieldErrors: [],
            isConflict: error.status === 409
          };
      return throwError(() => apiError);
    })
  );
