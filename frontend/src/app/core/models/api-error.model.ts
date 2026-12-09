/** Mirrors the backend's `ErrorResponse` - the body of every non-2xx JSON response. */
export interface ApiFieldError {
  readonly field: string;
  readonly message: string;
}

export interface ApiErrorBody {
  readonly timestamp: string;
  readonly status: number;
  readonly error: string;
  readonly message: string;
  readonly path: string;
  readonly fieldErrors: readonly ApiFieldError[];
}

/**
 * Normalized shape the rest of the app deals with, regardless of whether the server returned a
 * well-formed `ErrorResponse` body or the request failed before reaching it (network error, CORS,
 * timeout) - see `apiErrorInterceptor`, the only place an `HttpErrorResponse` is unwrapped.
 */
export interface ApiError {
  /** 0 when the request never reached the server (offline, DNS failure, CORS). */
  readonly status: number;
  readonly message: string;
  readonly fieldErrors: readonly ApiFieldError[];
  /** True when `status` is 409 - the one HTTP status this app treats as "retryable user action", not a hard failure. */
  readonly isConflict: boolean;
}
