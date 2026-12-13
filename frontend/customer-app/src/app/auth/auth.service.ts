import { computed, inject, Injectable, signal } from '@angular/core';
import { OidcSecurityService } from 'angular-auth-oidc-client';
import {
  catchError,
  distinctUntilChanged,
  firstValueFrom,
  map,
  Observable,
  of,
  switchMap,
} from 'rxjs';

export type Role = 'CUSTOMER' | 'ORGANIZER' | 'ADMIN';

interface User {
  name: string;
  roles: Role[];
}

const RETURN_URL_KEY = 'ticketforge.returnUrl';

/** The only class that knows the OIDC library. Everything else uses these signals and methods. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly oidc = inject(OidcSecurityService);

  private readonly user = signal<User | null>(null);
  readonly isAuthenticated = computed(() => this.user() !== null);
  readonly username = computed(() => this.user()?.name ?? '');
  readonly loginFailed = signal(false);

  constructor() {
    this.oidc.isAuthenticated$
      .pipe(
        map(({ isAuthenticated }) => isAuthenticated),
        distinctUntilChanged(),
        switchMap((isAuthenticated) =>
          isAuthenticated ? this.oidc.getPayloadFromAccessToken() : of(null),
        ),
      )
      .subscribe((token) =>
        this.user.set(token ? { name: token.sub, roles: token.roles ?? [] } : null),
      );
  }

  /** Runs before the first route: restores the session, or finishes a login when the URL is /callback. */
  async init(): Promise<void> {
    // Browsing events must still work when the Auth Server is down
    await firstValueFrom(this.oidc.checkAuth().pipe(catchError(() => of(null))));
  }

  /** Decides what the UI shows. The services enforce the real rules. */
  hasAnyRole(...roles: Role[]): boolean {
    return this.user()?.roles.some((role) => roles.includes(role)) ?? false;
  }

  accessToken(): Observable<string> {
    return this.oidc.getAccessToken();
  }

  /** Leaves the app for the Auth Server's login page. `returnUrl` is where the user lands afterwards. */
  login(returnUrl: string): void {
    this.loginFailed.set(false);
    sessionStorage.setItem(RETURN_URL_KEY, returnUrl);
    this.oidc.preloadAuthWellKnownDocument().subscribe({
      next: () => this.oidc.authorize(),
      error: () => this.loginFailed.set(true),
    });
  }

  takeReturnUrl(): string {
    const url = sessionStorage.getItem(RETURN_URL_KEY) ?? '/';
    sessionStorage.removeItem(RETURN_URL_KEY);
    return url;
  }

  /** Ends the session on the Auth Server too, not just in this tab. */
  logout(): void {
    this.oidc.logoff().subscribe();
  }

  /** Drops a token the API no longer accepts, for example after an Auth Server restart. */
  forgetSession(): void {
    this.oidc.logoffLocal();
  }
}
