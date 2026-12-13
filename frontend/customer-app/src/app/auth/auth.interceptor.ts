import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, take, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

/** Adds the access token to gateway calls, and to nothing else: a token sent to another host is a leaked token. */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(`${environment.apiUrl}/`)) {
    return next(request);
  }
  const auth = inject(AuthService);

  return auth.accessToken().pipe(
    take(1),
    switchMap((token) => {
      if (!token) {
        return next(request);
      }
      return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })).pipe(
        catchError((error: HttpErrorResponse) => {
          if (error.status !== 401) {
            return throwError(() => error);
          }
          // The gateway rejects a bad token even on public paths, so drop it and read again as a visitor
          auth.forgetSession();
          return request.method === 'GET' ? next(request) : throwError(() => error);
        }),
      );
    }),
  );
};
