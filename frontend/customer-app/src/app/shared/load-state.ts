import { HttpErrorResponse } from '@angular/common/http';
import { catchError, map, Observable, of, OperatorFunction, startWith } from 'rxjs';

export interface LoadError {
  /** HTTP status, or 0 when the gateway can't be reached. */
  status: number;
  /** The correlation ID: search for it in the service logs. */
  reference: string | null;
}

export type LoadState<T> =
  { status: 'loading' } | { status: 'loaded'; value: T } | { status: 'error'; error: LoadError };

/** Turns a request into the three states every page has to show. */
export function toLoadState<T>(): OperatorFunction<T, LoadState<T>> {
  return (source: Observable<T>) =>
    source.pipe(
      map((value): LoadState<T> => ({ status: 'loaded', value })),
      startWith<LoadState<T>>({ status: 'loading' }),
      catchError((error: unknown) => {
        const response = error instanceof HttpErrorResponse ? error : null;
        return of<LoadState<T>>({
          status: 'error',
          error: {
            status: response?.status ?? 0,
            reference: response?.headers.get('X-Correlation-Id') ?? null,
          },
        });
      }),
    );
}
