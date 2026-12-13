import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, Role } from './auth.service';

/** Sends visitors to the login page and back here, and signed-in users without the role to /forbidden. */
export function requireRole(...roles: Role[]): CanActivateFn {
  return (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.isAuthenticated()) {
      auth.login(state.url);
      return false;
    }
    return auth.hasAnyRole(...roles) || router.parseUrl('/forbidden');
  };
}
